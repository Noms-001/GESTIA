package com.example.backend.service;

import com.example.backend.dto.ActiviteRequest;
import com.example.backend.dto.ActiviteResponse;
import com.example.backend.dto.ActiviteResumeResponse;
import com.example.backend.dto.ActiviteSuiviResponse;
import com.example.backend.dto.FiltreActivites;
import com.example.backend.dto.IndicateurResponse;
import com.example.backend.dto.ListeActivitesResponse;
import com.example.backend.dto.ListeActivitesResponse.NombreParStatut;
import com.example.backend.dto.NumeroResponse;
import com.example.backend.dto.ObjectifResponse;
import com.example.backend.dto.PrioriteResponse;
import com.example.backend.dto.ReferentielsActiviteResponse;
import com.example.backend.dto.ReferentielsResponse.Option;
import com.example.backend.exception.ConflitException;
import com.example.backend.exception.DonneesInvalidesException;
import com.example.backend.exception.RessourceIntrouvableException;
import com.example.backend.model.Activite;
import com.example.backend.model.HistoriqueActivite;
import com.example.backend.model.Indicateur;
import com.example.backend.model.ObjectifSpecifique;
import com.example.backend.model.Priorite;
import com.example.backend.model.ResultatIntermediaire;
import com.example.backend.model.ServiceDepartement;
import com.example.backend.model.Site;
import com.example.backend.model.TypeActivite;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.ActiviteRepository;
import com.example.backend.repository.ActiviteRepository.NombreStatut;
import com.example.backend.repository.IndicateurRepository;
import com.example.backend.repository.ObjectifSpecifiqueRepository;
import com.example.backend.repository.PrioriteRepository;
import com.example.backend.repository.SiteRepository;
import com.example.backend.repository.StatutRepository;
import com.example.backend.repository.TypeActiviteRepository;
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
 * Activités de l'utilisateur connecté. Il est seul à voir et modifier celles qu'il a créées
 * tant qu'elles ne sont pas validées ; ensuite, elles sont suivies par tout son périmètre.
 */
@Service
@RequiredArgsConstructor
public class ActiviteService {

	private static final String BROUILLON = "BROUILLON";

	/** Tant qu'elle n'est pas validée, une activité peut être modifiée ou supprimée. */
	private static final Set<String> STATUTS_MODIFIABLES = Set.of(BROUILLON, "EN_ATTENTE_VALIDATION", "REJETEE");

	/** Statuts d'une activité validée, dans l'ordre des compteurs de la liste. */
	private static final List<String> STATUTS_SUIVIS = List.of("NON_COMMENCEE", "EN_COURS", "TERMINEE", "ANNULEE",
			"SUSPENDUE", "REPORTEE");

	private static final int TAILLE_PAGE = 10;

	private final ActiviteRepository activiteRepository;

	private final ObjectifSpecifiqueRepository objectifRepository;

	private final TypeActiviteRepository typeActiviteRepository;

	private final SiteRepository siteRepository;

	private final IndicateurRepository indicateurRepository;

	private final PrioriteRepository prioriteRepository;

	private final StatutRepository statutRepository;

	private final PerimetreService perimetreService;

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

	@Transactional(readOnly = true)
	public List<ActiviteResumeResponse> listerBrouillons(String matricule) {
		return activiteRepository.findParCreateurEtStatut(matricule, BROUILLON)
			.stream()
			.map(ActiviteResumeResponse::depuis)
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
		activite.setPriorite(trouverPriorite(idPriorite));
	}

	@Transactional(readOnly = true)
	public ActiviteResponse consulter(Integer id, String matricule) {
		return activiteRepository.findById(id)
			.filter(activite -> estVisible(activite, matricule))
			.map(this::reponse)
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
		ajouterStatut(activite, utilisateur, BROUILLON);
		// L'identifiant de l'activité sert à numéroter ses sous-activités.
		activiteRepository.saveAndFlush(activite);
		renseignerListes(activite, requete);
		activiteRepository.flush();
		return reponse(activite);
	}

	@Transactional
	public ActiviteResponse modifier(Integer id, ActiviteRequest requete, String matricule) {
		Activite activite = trouverModifiable(id, matricule);
		ServiceDepartement service = activite.getService();
		if (requete.idService() != null && !requete.idService().equals(service.getId())) {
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
		return reponse(activite);
	}

	@Transactional
	public void supprimer(Integer id, String matricule) {
		Activite activite = trouverModifiable(id, matricule);
		activiteRepository.delete(activite);
		numerotationService.oublierSousActivites(activite);
	}

	private Activite trouverModifiable(Integer id, String matricule) {
		Activite activite = activiteRepository.findByIdPourModification(id)
			.filter(trouvee -> estCreateur(trouvee, matricule))
			.orElseThrow(this::introuvable);
		if (!estModifiable(activite)) {
			throw new ConflitException("Cette activité est validée : elle ne peut plus être modifiée ni supprimée.");
		}
		return activite;
	}

	/** Une sous-activité n'a pas d'historique de création : elle se consulte via son activité. */
	private boolean estCreateur(Activite activite, String matricule) {
		return activite.getParent() == null && !activite.getHistoriques().isEmpty()
				&& activite.getHistoriques().getFirst().getUtilisateur().getMatricule().equals(matricule);
	}

	private boolean estVisible(Activite activite, String matricule) {
		return estCreateur(activite, matricule) || activite.getParent() == null && !activite.getHistoriques().isEmpty()
				&& STATUTS_SUIVIS.contains(activite.getHistoriques().getLast().getStatut().getCode())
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
		return STATUTS_MODIFIABLES.contains(activite.getHistoriques().getLast().getStatut().getCode());
	}

	private RessourceIntrouvableException introuvable() {
		return new RessourceIntrouvableException("Cette activité n'existe pas.");
	}

	private void ajouterStatut(Activite activite, Utilisateur utilisateur, String code) {
		HistoriqueActivite historique = new HistoriqueActivite();
		historique.setActivite(activite);
		historique.setUtilisateur(utilisateur);
		historique.setStatut(statutRepository.findByCode(code)
			.orElseThrow(() -> new IllegalStateException("Statut absent de la base : " + code)));
		activite.getHistoriques().add(historique);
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

	private ActiviteResponse reponse(Activite activite) {
		HistoriqueActivite creation = activite.getHistoriques().getFirst();
		var statut = activite.getHistoriques().getLast().getStatut();
		return new ActiviteResponse(activite.getId(), activite.getCode(), activite.getReference(),
				activite.getDesignation(), activite.isPta(), numerotationService.annee(activite),
				new ActiviteResponse.StatutActuel(statut.getCode(), statut.getLibelle()), estModifiable(activite),
				option(activite.getService()),
				activite.getObjectif() == null ? null : ObjectifResponse.depuis(activite.getObjectif()),
				activite.getType() == null ? null : option(activite.getType()),
				activite.getSite() == null ? null : option(activite.getSite()),
				activite.getPriorite() == null ? null : PrioriteResponse.depuis(activite.getPriorite()),
				activite.getDateDebutPrevue(),
				activite.getDateFinPrevue(),
				creation.getUtilisateur().getPrenom() + " " + creation.getUtilisateur().getNom(),
				creation.getDateChangement(),
				activite.getSousActivites()
					.stream()
					.map(sousActivite -> new ActiviteResponse.SousActivite(sousActivite.getId(),
							sousActivite.getCode(), sousActivite.getDesignation(), sousActivite.getDateDebutPrevue(),
							sousActivite.getDateFinPrevue()))
					.toList(),
				activite.getResultats()
					.stream()
					.map(resultat -> new ActiviteResponse.Resultat(resultat.getId(), resultat.getDesignation()))
					.toList(),
				activite.getIndicateurs().stream().map(IndicateurResponse::depuis).toList());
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
