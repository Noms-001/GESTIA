package com.example.backend.service;

import com.example.backend.dto.ActiviteRequest;
import com.example.backend.dto.ActiviteResponse;
import com.example.backend.dto.ActiviteResumeResponse;
import com.example.backend.dto.ActiviteSuiviResponse;
import com.example.backend.dto.FiltreActivites;
import com.example.backend.dto.IndicateurResponse;
import com.example.backend.dto.ListeActivitesResponse.NombreParStatut;
import com.example.backend.dto.ListeActivitesResponse;
import com.example.backend.dto.NumeroResponse;
import com.example.backend.dto.ObjectifResponse;
import com.example.backend.dto.PrioriteResponse;
import com.example.backend.dto.ReferentielsActiviteResponse;
import com.example.backend.dto.ReferentielsResponse.Option;
import com.example.backend.dto.ValidationResponse;
import com.example.backend.exception.ConflitException;
import com.example.backend.exception.DonneesInvalidesException;
import com.example.backend.exception.RessourceIntrouvableException;
import com.example.backend.model.Activite;
import com.example.backend.model.AvancementActivite;
import com.example.backend.model.HistoriqueActivite;
import com.example.backend.model.Indicateur;
import com.example.backend.model.ObjectifSpecifique;
import com.example.backend.model.Priorite;
import com.example.backend.model.ResultatIntermediaire;
import com.example.backend.model.ServiceDepartement;
import com.example.backend.model.Site;
import com.example.backend.model.Statut;
import com.example.backend.model.TypeActivite;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.ActiviteRepository.NombreStatut;
import com.example.backend.repository.ActiviteRepository;
import com.example.backend.repository.AvancementActiviteRepository;
import com.example.backend.repository.IndicateurRepository;
import com.example.backend.repository.ObjectifSpecifiqueRepository;
import com.example.backend.repository.PrioriteRepository;
import com.example.backend.repository.SiteRepository;
import com.example.backend.repository.StatutRepository;
import com.example.backend.repository.TypeActiviteRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Activités de l'utilisateur connecté. Tant qu'une activité n'est pas validée, seuls la voient
 * son créateur et les personnes de son circuit ; ensuite, elle est suivie par tout son périmètre.
 */
@Service
@RequiredArgsConstructor
public class ActiviteService {

	/** Statuts non validés affichés dans les brouillons du créateur. */
	private static final Set<String> STATUTS_NON_VALIDES = Set.of(CircuitService.BROUILLON,
			CircuitService.EN_ATTENTE, CircuitService.REJETEE);

	/** Statuts d'une activité validée, dans l'ordre des compteurs de la liste. */
	private static final List<String> STATUTS_SUIVIS = List.of(CircuitService.VALIDEE, "NON_COMMENCEE",
			"EN_COURS", "TERMINEE", "ANNULEE", "SUSPENDUE", "REPORTEE");

	private static final int TAILLE_PAGE = 10;

	private static final String NON_COMMENCEE = "NON_COMMENCEE";

	private static final String EN_COURS = "EN_COURS";

	private static final String TERMINEE = "TERMINEE";

	private static final BigDecimal CENT = BigDecimal.valueOf(100);

	private final ActiviteRepository activiteRepository;

	private final AvancementActiviteRepository avancementRepository;

	private final ObjectifSpecifiqueRepository objectifRepository;

	private final TypeActiviteRepository typeActiviteRepository;

	private final SiteRepository siteRepository;

	private final IndicateurRepository indicateurRepository;

	private final PrioriteRepository prioriteRepository;

	private final StatutRepository statutRepository;

	private final PerimetreService perimetreService;

	private final CircuitService circuitService;

	private final NumerotationService numerotationService;

	@Transactional(readOnly = true)
	public ReferentielsActiviteResponse listerReferentiels(String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		return new ReferentielsActiviteResponse(
				typeActiviteRepository.findByActifTrueOrderByDesignation().stream().map(this::option).toList(),
				siteRepository.findByActifTrueOrderByNom().stream().map(this::option).toList(),
				perimetreService.servicesAutorises(utilisateur).stream().map(this::option).toList(),
				prioriteRepository.findByActifTrueOrderByOrdre().stream().map(PrioriteResponse::depuis).toList(),
				utilisateur.getService() == null ? null : utilisateur.getService().getId(),
				perimetreService.anneesAutorisees());
	}

	/** Code et référence proposés pour une nouvelle activité, sans les réserver. */
	@Transactional(readOnly = true)
	public NumeroResponse prochainNumero(Integer idService, int annee, Integer idObjectif, String matricule) {
		ServiceDepartement service = perimetreService.serviceAutorise(perimetreService.utilisateur(matricule),
				idService);
		ObjectifSpecifique objectif = idObjectif == null ? null : trouverObjectif(idObjectif, service, annee);
		return numerotationService.prevoirActivite(service, annee, objectif);
	}

	/** Activités créées par l'utilisateur et pas encore validées, avec leur position dans le circuit. */
	@Transactional(readOnly = true)
	public List<ActiviteResumeResponse> listerBrouillons(String matricule) {
		return activiteRepository.findParCreateurEtStatuts(matricule, STATUTS_NON_VALIDES)
			.stream()
			.map(activite -> ActiviteResumeResponse.depuis(activite, peutModifier(activite, matricule),
					peutSupprimer(activite, matricule),
					estCreateur(activite, matricule) && circuitService.estSoumissible(activite)
							|| circuitService.estDemandeurDuRejet(activite, matricule),
					estCreateur(activite, matricule) && circuitService.estValidationDirecte(activite),
					circuitService.motif(activite), circuitService.position(activite),
					circuitService.droits(activite, matricule)))
			.toList();
	}

	/** Activités validées du périmètre de l'utilisateur, avec leur nombre par statut. */
	@Transactional(readOnly = true)
	public ListeActivitesResponse lister(FiltreActivites filtre, int page, String matricule) {
		List<Integer> services = idsServicesAutorises(matricule);
		List<String> statuts = filtre.statut().isEmpty() ? STATUTS_SUIVIS
				: STATUTS_SUIVIS.stream().filter(filtre.statut()::equals).toList();
		Page<ActiviteSuiviResponse> resultats = activiteRepository.findSuivi(filtre, services, statuts,
				PageRequest.of(Math.max(page, 0), TAILLE_PAGE));

		Map<String, Long> nombres = activiteRepository.compterParStatut(filtre, services, STATUTS_SUIVIS)
			.stream()
			.collect(Collectors.toMap(NombreStatut::getCode, NombreStatut::getNombre));
		List<NombreParStatut> compteurs = statutRepository.findByCodeIn(STATUTS_SUIVIS)
			.stream()
			.sorted(Comparator.comparingInt(statut -> STATUTS_SUIVIS.indexOf(statut.getCode())))
			.map(statut -> new NombreParStatut(statut.getCode(), statut.getLibelle(),
					nombres.getOrDefault(statut.getCode(), 0L)))
			.toList();
		return new ListeActivitesResponse(resultats.getContent(), resultats.getNumber(), resultats.getTotalPages(),
				resultats.getTotalElements(), compteurs,
				activiteRepository.findAnnees(filtre.pta(), services).stream().map(Integer::valueOf).toList(),
				activiteRepository.findObjectifs(filtre.pta(), services)
					.stream()
					.map(ObjectifResponse::depuis)
					.toList());
	}

	@Transactional
	public void changerPriorite(Integer id, Integer idPriorite, String matricule) {
		Activite activite = activiteRepository.findByIdPourModification(id)
			.filter(trouvee -> estVisible(trouvee, matricule))
			.orElseThrow(this::introuvable);
		if (estNonValidee(activite) && !peutModifier(activite, matricule)) {
			throw new ConflitException("Cette activité n'est pas à votre étape : vous ne pouvez pas la modifier.");
		}
		activite.setPriorite(trouverPriorite(idPriorite));
	}

	@Transactional(readOnly = true)
	public ActiviteResponse consulter(Integer id, String matricule) {
		return activiteRepository.findById(id)
			.filter(activite -> estVisible(activite, matricule))
			.map(activite -> reponse(activite, matricule))
			.orElseThrow(this::introuvable);
	}

	@Transactional
	public ActiviteResponse creer(ActiviteRequest requete, String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		ServiceDepartement service = utilisateur.getService() != null ? utilisateur.getService()
				: perimetreService.serviceAutorise(utilisateur, requete.idService());
		perimetreService.verifierAnnee(requete.annee());

		Activite activite = new Activite();
		renseigner(activite, requete, service);
		activite.changerStatut(statutRepository.findByCode(CircuitService.BROUILLON)
			.orElseThrow(() -> new IllegalStateException("Statut absent de la base : " + CircuitService.BROUILLON)),
				utilisateur, null);
		// L'identifiant de l'activité sert à numéroter ses sous-activités.
		activiteRepository.saveAndFlush(activite);
		renseignerListes(activite, requete);
		activiteRepository.flush();
		return reponse(activite, matricule);
	}

	@Transactional
	public ActiviteResponse modifier(Integer id, ActiviteRequest requete, String matricule) {
		Activite activite = trouverModifiable(id, matricule);
		ServiceDepartement service = activite.getService();
		if (requete.idService() != null && !requete.idService().equals(service.getId())) {
			if (circuitService.demandeEnCours(activite) != null) {
				throw new ConflitException("Le service ne peut pas être modifié pendant la validation.");
			}
			if (!activite.getSousActivites().isEmpty()) {
				throw new ConflitException(
						"Le service ne peut pas être modifié tant que l'activité a des sous-activités.");
			}
			service = perimetreService.serviceAutorise(perimetreService.utilisateur(matricule), requete.idService());
		}
		if (requete.annee() != numerotationService.annee(activite)) {
			perimetreService.verifierAnnee(requete.annee());
		}

		renseigner(activite, requete, service);
		renseignerListes(activite, requete);
		activiteRepository.flush();
		return reponse(activite, matricule);
	}

	@Transactional
	public void supprimer(Integer id, String matricule) {
		Activite activite = trouverNonValidee(id, matricule);
		if (!peutSupprimer(activite, matricule)) {
			throw new ConflitException("Seul le créateur ou le demandeur de l'étape rejetée peut supprimer cette activité.");
		}
		activiteRepository.delete(activite);
		numerotationService.oublierSousActivites(activite);
	}

	private Activite trouverModifiable(Integer id, String matricule) {
		Activite activite = trouverNonValidee(id, matricule);
		if (!peutModifier(activite, matricule)) {
			throw new ConflitException("Cette activité n'est pas à votre étape : vous ne pouvez pas la modifier.");
		}
		return activite;
	}

	private Activite trouverNonValidee(Integer id, String matricule) {
		Activite activite = activiteRepository.findByIdPourModification(id)
			.filter(trouvee -> estVisible(trouvee, matricule))
			.orElseThrow(this::introuvable);
		if (!estNonValidee(activite)) {
			throw new ConflitException("Cette activité est validée : elle ne peut plus être modifiée ni supprimée.");
		}
		return activite;
	}

	private boolean estCreateur(Activite activite, String matricule) {
		return activite.createur().getMatricule().equals(matricule);
	}

	/** Créateur d'un brouillon, décideur courant ou demandeur d'une activité rejetée. */
	private boolean peutModifier(Activite activite, String matricule) {
		if (circuitService.estRejetee(activite)) {
			return circuitService.estDemandeurDuRejet(activite, matricule);
		}
		if (circuitService.estSoumissible(activite)) {
			return estCreateur(activite, matricule);
		}
		return estModifiable(activite) && circuitService.demandePour(activite, matricule) != null;
	}

	private boolean peutSupprimer(Activite activite, String matricule) {
		if (circuitService.estRejetee(activite)) {
			return circuitService.estDemandeurDuRejet(activite, matricule);
		}
		return estCreateur(activite, matricule)
				&& CircuitService.BROUILLON.equals(activite.statutActuel().getCode());
	}

	private boolean estVisible(Activite activite, String matricule) {
		return activite.estPrincipale() && (estCreateur(activite, matricule)
				|| circuitService.aParticipe(activite, matricule)
				|| circuitService.demandePour(activite, matricule) != null || estSuivie(activite, matricule));
	}

	private boolean estSuivie(Activite activite, String matricule) {
		return STATUTS_SUIVIS.contains(activite.statutActuel().getCode())
				&& idsServicesAutorises(matricule).contains(activite.getService().getId());
	}

	private List<Integer> idsServicesAutorises(String matricule) {
		return perimetreService.servicesAutorises(perimetreService.utilisateur(matricule))
			.stream()
			.map(ServiceDepartement::getId)
			.toList();
	}

	private Priorite trouverPriorite(Integer id) {
		return prioriteRepository.findById(id)
			.filter(Priorite::isActif)
			.orElseThrow(() -> new DonneesInvalidesException("La priorité sélectionnée n'est pas disponible."));
	}

	private boolean estModifiable(Activite activite) {
		return estNonValidee(activite) && !circuitService.estRejetee(activite);
	}

	private boolean estNonValidee(Activite activite) {
		return STATUTS_NON_VALIDES.contains(activite.statutActuel().getCode());
	}

	private RessourceIntrouvableException introuvable() {
		return new RessourceIntrouvableException("Cette activité n'existe pas.");
	}

	/** Informations générales. Le code change seulement si l'un des éléments dont il dépend change. */
	private void renseigner(Activite activite, ActiviteRequest requete, ServiceDepartement service) {
		if (requete.pta() && requete.idObjectif() == null) {
			throw new DonneesInvalidesException("L'objectif spécifique est obligatoire pour une activité du PTA.");
		}
		ObjectifSpecifique objectif = requete.pta() ? trouverObjectif(requete.idObjectif(), service, requete.annee())
				: null;

		boolean numeroInchange = activite.getCode() != null && activite.isPta() == requete.pta()
				&& numerotationService.annee(activite) == requete.annee()
				&& activite.getService().getId().equals(service.getId())
				&& Objects.equals(idObjectif(activite.getObjectif()), idObjectif(objectif));
		if (!numeroInchange) {
			NumeroResponse numero = numerotationService.attribuerActivite(service, requete.annee(), objectif);
			activite.setCode(numero.code());
			activite.setReference(numero.reference());
			activite.getSousActivites()
				.forEach(sousActivite -> sousActivite
					.setCode(numerotationService.renommerSousActivite(sousActivite, numero.code())));
		}

		activite.setPta(requete.pta());
		activite.setService(service);
		activite.setObjectif(objectif);
		activite.setDesignation(requete.designation().trim());
		if (activite.getType() == null || !activite.getType().getId().equals(requete.idType())) {
			activite.setType(typeActiviteRepository.findById(requete.idType())
				.filter(TypeActivite::isActif)
				.orElseThrow(() -> new DonneesInvalidesException("Le type d'activité n'est pas disponible.")));
		}
		if (activite.getPriorite() == null || !activite.getPriorite().getId().equals(requete.idPriorite())) {
			activite.setPriorite(trouverPriorite(requete.idPriorite()));
		}
		if (requete.idSite() == null) {
			activite.setSite(null);
		}
		else if (activite.getSite() == null || !activite.getSite().getId().equals(requete.idSite())) {
			activite.setSite(siteRepository.findById(requete.idSite())
				.filter(Site::isActif)
				.orElseThrow(() -> new DonneesInvalidesException("Le site sélectionné n'est pas disponible.")));
		}
	}

	private Integer idObjectif(ObjectifSpecifique objectif) {
		return objectif == null ? null : objectif.getId();
	}

	private ObjectifSpecifique trouverObjectif(Integer id, ServiceDepartement service, int annee) {
		return objectifRepository.findById(id)
			.filter(objectif -> objectif.getAnnee() == annee)
			.filter(objectif -> objectif.getDepartement().getId().equals(service.getDepartement().getId()))
			.orElseThrow(() -> new DonneesInvalidesException(
					"L'objectif spécifique n'est pas disponible pour ce département et cette année."));
	}

	private void renseignerListes(Activite activite, ActiviteRequest requete) {
		renseignerSousActivites(activite, requete.sousActivites());
		renseignerResultats(activite, requete.resultats());
		renseignerIndicateurs(activite, requete.idsIndicateurs());
	}

	private void renseignerSousActivites(Activite activite, List<ActiviteRequest.SousActivite> demandees) {
		List<Activite> existantes = activite.getSousActivites();
		Set<Integer> conservees = demandees.stream()
			.map(ActiviteRequest.SousActivite::id)
			.filter(Objects::nonNull)
			.collect(Collectors.toSet());
		existantes.removeIf(existante -> !conservees.contains(existante.getId()));

		for (ActiviteRequest.SousActivite demandee : demandees) {
			if (demandee.dateFinPrevue().isBefore(demandee.dateDebutPrevue())) {
				throw new DonneesInvalidesException(
						"La date de fin d'une sous-activité ne peut pas précéder sa date de début.");
			}
			Activite sousActivite;
			if (demandee.id() == null) {
				sousActivite = new Activite();
				sousActivite.setParent(activite);
				sousActivite.setCode(numerotationService.attribuerSousActivite(activite));
				existantes.add(sousActivite);
			}
			else {
				sousActivite = existantes.stream()
					.filter(existante -> demandee.id().equals(existante.getId()))
					.findFirst()
					.orElseThrow(() -> new ConflitException(
							"Une sous-activité a été supprimée entre-temps. Rechargez la page."));
			}
			sousActivite.setService(activite.getService());
			sousActivite.setPta(activite.isPta());
			sousActivite.setDesignation(demandee.designation().trim());
			sousActivite.setDateDebutPrevue(demandee.dateDebutPrevue());
			sousActivite.setDateFinPrevue(demandee.dateFinPrevue());
		}

		activite.setDateDebutPrevue(existantes.stream()
			.map(Activite::getDateDebutPrevue)
			.min(Comparator.<LocalDate>naturalOrder())
			.orElse(null));
		activite.setDateFinPrevue(existantes.stream()
			.map(Activite::getDateFinPrevue)
			.max(Comparator.<LocalDate>naturalOrder())
			.orElse(null));
	}

	private void renseignerResultats(Activite activite, List<ActiviteRequest.Resultat> demandes) {
		List<ResultatIntermediaire> existants = activite.getResultats();
		Set<Integer> conserves = demandes.stream()
			.map(ActiviteRequest.Resultat::id)
			.filter(Objects::nonNull)
			.collect(Collectors.toSet());
		existants.removeIf(existant -> !conserves.contains(existant.getId()));

		for (ActiviteRequest.Resultat demande : demandes) {
			ResultatIntermediaire resultat;
			if (demande.id() == null) {
				resultat = new ResultatIntermediaire();
				resultat.setActivite(activite);
				existants.add(resultat);
			}
			else {
				resultat = existants.stream()
					.filter(existant -> demande.id().equals(existant.getId()))
					.findFirst()
					.orElseThrow(() -> new ConflitException(
							"Un résultat intermédiaire a été supprimé entre-temps. Rechargez la page."));
			}
			resultat.setDesignation(demande.designation().trim());
		}
	}

	private void renseignerIndicateurs(Activite activite, List<Integer> ids) {
		Set<Integer> demandes = new HashSet<>(ids);
		List<Indicateur> actuels = activite.getIndicateurs();
		actuels.removeIf(actuel -> !demandes.contains(actuel.getId()));
		actuels.forEach(actuel -> demandes.remove(actuel.getId()));

		List<Indicateur> nouveaux = indicateurRepository.findAllById(demandes)
			.stream()
			.filter(Indicateur::isActif)
			.toList();
		if (nouveaux.size() != demandes.size()) {
			throw new DonneesInvalidesException("Un indicateur sélectionné n'est pas disponible.");
		}
		actuels.addAll(nouveaux);
	}

	private ActiviteResponse reponse(Activite activite, String matricule) {
		HistoriqueActivite creation = activite.getHistoriques().getFirst();
		Statut statut = activite.statutActuel();
		boolean createur = estCreateur(activite, matricule);
		List<Integer> idsSousActivites = activite.getSousActivites().stream().map(Activite::getId).toList();
		Map<Integer, AvancementActivite> derniersAvancements = idsSousActivites.isEmpty()
				? Map.of()
				: avancementRepository.findDerniersParActivites(idsSousActivites)
						.stream()
						.collect(Collectors.toMap(
								avancement -> avancement.getActivite().getId(), avancement -> avancement));
		Map<String, Statut> statutsSousActivites = idsSousActivites.isEmpty()
				? Map.of()
				: statutRepository.findByCodeIn(List.of(NON_COMMENCEE, EN_COURS, TERMINEE))
						.stream()
						.collect(Collectors.toMap(Statut::getCode, statutSousActivite -> statutSousActivite));
		return new ActiviteResponse(activite.getId(), activite.getCode(), activite.getReference(),
				activite.getDesignation(), activite.isPta(), numerotationService.annee(activite),
				new ActiviteResponse.StatutActuel(statut.getCode(), statut.getLibelle()), peutModifier(activite, matricule),
				peutSupprimer(activite, matricule),
				createur && circuitService.estSoumissible(activite)
						|| circuitService.estDemandeurDuRejet(activite, matricule),
				createur && circuitService.estValidationDirecte(activite),
				option(activite.getService()),
				activite.getObjectif() == null ? null : ObjectifResponse.depuis(activite.getObjectif()),
				activite.getType() == null ? null : option(activite.getType()),
				activite.getSite() == null ? null : option(activite.getSite()),
				activite.getPriorite() == null ? null : PrioriteResponse.depuis(activite.getPriorite()),
				activite.getDateDebutPrevue(),
				activite.getDateFinPrevue(),
				creation.getUtilisateur().nomComplet(),
				creation.getDateChangement(),
				activite.getSousActivites()
					.stream()
					.map(sousActivite -> {
						AvancementActivite avancement = derniersAvancements.get(sousActivite.getId());
						BigDecimal pourcentage = avancement == null ? BigDecimal.ZERO : avancement.getValeurPourcentage();
						String codeStatut = pourcentage.compareTo(CENT) == 0
								? TERMINEE
								: pourcentage.signum() > 0 ? EN_COURS : NON_COMMENCEE;
						Statut statutSousActivite = statutsSousActivites.get(codeStatut);
						return new ActiviteResponse.SousActivite(sousActivite.getId(),
								sousActivite.getCode(), sousActivite.getDesignation(), codeStatut,
								statutSousActivite.getLibelle(), sousActivite.getDateDebutPrevue(),
								sousActivite.getDateFinPrevue(), sousActivite.getDateDebutReelle(),
								sousActivite.getDateFinReelle());
					})
					.toList(),
				activite.getResultats()
					.stream()
					.map(resultat -> new ActiviteResponse.Resultat(resultat.getId(), resultat.getDesignation()))
					.toList(),
				activite.getIndicateurs().stream().map(IndicateurResponse::depuis).toList(),
				circuitService.position(activite),
				activite.getValidations().stream().map(ValidationResponse::depuis).toList(),
				circuitService.droits(activite, matricule));
	}

	private Option option(TypeActivite type) {
		return new Option(type.getId(), type.getDesignation());
	}

	private Option option(Site site) {
		return new Option(site.getId(), site.getNom());
	}

	private Option option(ServiceDepartement service) {
		return new Option(service.getId(), service.getNom());
	}

}
