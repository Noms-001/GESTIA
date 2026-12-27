package com.example.backend.service;

import com.example.backend.dto.MettreAJourAvancementRequest;
import com.example.backend.dto.SuiviResponse;
import com.example.backend.dto.SuiviResponse.ActiviteSuivi;
import com.example.backend.dto.SuiviResponse.SousActiviteSuivi;
import com.example.backend.exception.ConflitException;
import com.example.backend.exception.DonneesInvalidesException;
import com.example.backend.exception.RessourceIntrouvableException;
import com.example.backend.model.Activite;
import com.example.backend.model.AvancementActivite;
import com.example.backend.model.ServiceDepartement;
import com.example.backend.model.Statut;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.AffectationRepository;
import com.example.backend.repository.AffectationRepository.AffectationLigne;
import com.example.backend.repository.ActiviteRepository;
import com.example.backend.repository.AvancementActiviteRepository;
import com.example.backend.repository.StatutRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Suivi de l'avancement des sous-activités par leurs participants affectés. */
@Service
@RequiredArgsConstructor
public class SuiviService {

	private static final String NON_COMMENCEE = "NON_COMMENCEE";

	private static final String EN_COURS = "EN_COURS";

	private static final String TERMINEE = "TERMINEE";

	private static final String PARTICIPANT = "PARTICIPANT";

	private static final List<String> STATUTS_SUIVIS = List.of(NON_COMMENCEE, EN_COURS, TERMINEE);

	private static final BigDecimal ZERO = BigDecimal.ZERO;

	private static final BigDecimal CENT = BigDecimal.valueOf(100);

	private final ActiviteRepository activiteRepository;

	private final AvancementActiviteRepository avancementRepository;

	private final AffectationRepository affectationRepository;

	private final StatutRepository statutRepository;

	private final PerimetreService perimetreService;

	@Transactional(readOnly = true)
	public SuiviResponse lister(String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		List<Integer> idsServices = perimetreService.servicesAutorises(utilisateur)
				.stream()
				.map(ServiceDepartement::getId)
				.toList();
		if (idsServices.isEmpty()) {
			return new SuiviResponse(List.of());
		}

		List<Activite> activites = activiteRepository.findPourSuivi(idsServices, STATUTS_SUIVIS);
		List<Integer> idsRessources = activites.stream()
				.flatMap(activite -> java.util.stream.Stream.concat(
						java.util.stream.Stream.of(activite), activite.getSousActivites().stream()))
				.map(Activite::getId)
				.toList();
		if (idsRessources.isEmpty()) {
			return new SuiviResponse(List.of());
		}

		Map<Integer, List<AffectationLigne>> affectations = affectationRepository.lignesAffectation(idsRessources)
				.stream()
				.collect(Collectors.groupingBy(AffectationLigne::idActivite));
		List<Integer> idsSousActivites = activites.stream()
				.flatMap(activite -> activite.getSousActivites().stream())
				.map(Activite::getId)
				.toList();
		Map<Integer, AvancementActivite> derniersAvancements = idsSousActivites.isEmpty()
				? Map.of()
				: avancementRepository.findDerniersParActivites(idsSousActivites)
						.stream()
						.collect(Collectors.toMap(avancement -> avancement.getActivite().getId(), avancement -> avancement));
		Map<String, Statut> statuts = statutRepository.findByCodeIn(List.of(NON_COMMENCEE, EN_COURS, TERMINEE))
				.stream()
				.collect(Collectors.toMap(Statut::getCode, statut -> statut));

		List<ActiviteSuivi> activitesSuivies = activites.stream()
				.filter(activite -> activite.getSousActivites().stream()
						.anyMatch(sousActivite -> aRole(affectations, sousActivite.getId(),
								utilisateur.getId(), PARTICIPANT)))
				.sorted(Comparator
						.comparing((Activite activite) -> activite.getPriorite() == null
								? Integer.MAX_VALUE
								: activite.getPriorite().getOrdre())
						.thenComparing(Activite::getDateDebutPrevue,
								Comparator.nullsLast(Comparator.naturalOrder()))
						.thenComparing(Activite::getId))
				.map(activite -> reponse(activite, affectations, derniersAvancements, statuts,
						utilisateur.getId()))
				.toList();
		return new SuiviResponse(activitesSuivies);
	}

	@Transactional
	public void mettreAJour(Integer idActivite, Integer idSousActivite,
			MettreAJourAvancementRequest requete, String matricule) {
		Activite activite = trouverPrincipale(idActivite);
		String statutActuel = activite.statutActuel().getCode();
		if (!NON_COMMENCEE.equals(statutActuel) && !EN_COURS.equals(statutActuel)) {
			throw new ConflitException("Seules les activités non commencées ou en cours peuvent être suivies.");
		}
		Activite sousActivite = activite.getSousActivites()
				.stream()
				.filter(element -> element.getId().equals(idSousActivite))
				.findFirst()
				.orElseThrow(this::introuvable);
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		perimetreService.serviceAutorise(utilisateur, activite.getService().getId());
		if (!affectationRepository.estParticipant(sousActivite.getId(), utilisateur.getId())) {
			throw new ConflitException("Seul un participant affecté à cette sous-activité peut mettre à jour son avancement.");
		}
		if (requete.valeurPourcentage() == null
				|| requete.valeurPourcentage().compareTo(ZERO) < 0
				|| requete.valeurPourcentage().compareTo(CENT) > 0) {
			throw new DonneesInvalidesException("L'avancement doit être compris entre 0 et 100 %.");
		}
		if (requete.commentaire() == null || requete.commentaire().isBlank()) {
			throw new DonneesInvalidesException("Le commentaire est obligatoire pour mettre à jour l'avancement.");
		}

		BigDecimal pourcentage = requete.valeurPourcentage();
		AvancementActivite dernierAvancement = avancementRepository
				.findDerniersParActivites(List.of(sousActivite.getId()))
				.stream()
				.findFirst()
				.orElse(null);
		if (dernierAvancement != null) {
			BigDecimal avancementActuel = dernierAvancement.getValeurPourcentage();
			if (avancementActuel.compareTo(CENT) == 0) {
				throw new ConflitException("Une sous-activité terminée ne peut plus être modifiée.");
			}
			if (pourcentage.compareTo(avancementActuel) < 0) {
				throw new ConflitException("L'avancement d'une sous-activité ne peut pas diminuer.");
			}
		}
		String codeStatutSousActivite = pourcentage.compareTo(CENT) == 0
				? TERMINEE
				: pourcentage.signum() > 0 ? EN_COURS : NON_COMMENCEE;
		Statut statutSousActivite = statutRepository.findByCode(codeStatutSousActivite)
				.orElseThrow(() -> new IllegalStateException("Statut absent de la base : " + codeStatutSousActivite));
		LocalDate aujourdHui = LocalDate.now();
		if (pourcentage.signum() > 0 && sousActivite.getDateDebutReelle() == null) {
			sousActivite.setDateDebutReelle(aujourdHui);
		}
		if (pourcentage.compareTo(CENT) == 0) {
			sousActivite.setDateFinReelle(aujourdHui);
		} else {
			sousActivite.setDateFinReelle(null);
		}
		if (pourcentage.signum() > 0
				&& (activite.getDateDebutReelle() == null
						|| sousActivite.getDateDebutReelle().isBefore(activite.getDateDebutReelle()))) {
			activite.setDateDebutReelle(sousActivite.getDateDebutReelle());
		}

		AvancementActivite avancement = new AvancementActivite();
		avancement.setActivite(sousActivite);
		avancement.setUtilisateur(utilisateur);
		avancement.setStatut(statutSousActivite);
		avancement.setValeurPourcentage(pourcentage);
		avancement.setCommentaire(requete.commentaire().trim());
		avancementRepository.save(avancement);

		String commentaire = requete.commentaire().trim();
		Map<Integer, AvancementActivite> derniersAvancements = avancementRepository
				.findDerniersParActivites(activite.getSousActivites().stream().map(Activite::getId).toList())
				.stream()
				.collect(Collectors.toMap(dernier -> dernier.getActivite().getId(), dernier -> dernier));
		boolean toutesTerminees = activite.getSousActivites().stream().allMatch(element -> {
			AvancementActivite dernier = derniersAvancements.get(element.getId());
			return dernier != null && dernier.getValeurPourcentage().compareTo(CENT) == 0;
		});
		boolean unAvancementCommence = derniersAvancements.values().stream()
				.anyMatch(dernier -> dernier.getValeurPourcentage().signum() > 0);
		if (toutesTerminees) {
			LocalDate dateFinReelle = activite.getSousActivites().stream()
					.map(Activite::getDateFinReelle)
					.filter(date -> date != null)
					.max(Comparator.naturalOrder())
					.orElse(aujourdHui);
			activite.setDateFinReelle(dateFinReelle);
			if (!TERMINEE.equals(statutActuel)) {
				activite.changerStatut(statut(TERMINEE), utilisateur, commentaire);
			}
		} else {
			activite.setDateFinReelle(null);
			String prochainStatut = unAvancementCommence ? EN_COURS : NON_COMMENCEE;
			if (!prochainStatut.equals(statutActuel)) {
				activite.changerStatut(statut(prochainStatut), utilisateur, commentaire);
			}
		}
	}

	private SuiviResponse.ActiviteSuivi reponse(Activite activite,
			Map<Integer, List<AffectationLigne>> affectations,
			Map<Integer, AvancementActivite> derniersAvancements, Map<String, Statut> statuts,
			Integer idUtilisateur) {
		List<Activite> sousActivitesAffectees = activite.getSousActivites()
				.stream()
				.filter(sousActivite -> aRole(affectations, sousActivite.getId(), idUtilisateur, PARTICIPANT))
				.toList();
		int terminees = (int) activite.getSousActivites().stream()
				.filter(sousActivite -> {
					AvancementActivite avancement = derniersAvancements.get(sousActivite.getId());
					return avancement != null && avancement.getValeurPourcentage().compareTo(CENT) == 0;
				})
				.count();
		return new ActiviteSuivi(activite.getId(), activite.getCode(), activite.getDesignation(),
				activite.statutActuel().getCode(), activite.statutActuel().getLibelle(),
				activite.getPriorite() == null ? null : activite.getPriorite().getLibelle(),
				activite.getDateDebutPrevue(), terminees, activite.getSousActivites().size(),
				sousActivitesAffectees.stream()
						.map(sousActivite -> reponse(sousActivite, derniersAvancements, statuts))
						.toList());
	}

	private SousActiviteSuivi reponse(Activite sousActivite,
			Map<Integer, AvancementActivite> derniersAvancements, Map<String, Statut> statuts) {
		AvancementActivite dernier = derniersAvancements.get(sousActivite.getId());
		BigDecimal pourcentage = dernier == null ? ZERO : dernier.getValeurPourcentage();
		String codeStatut = pourcentage.compareTo(CENT) == 0
				? TERMINEE
				: pourcentage.signum() > 0 ? EN_COURS : NON_COMMENCEE;
		Statut statut = statuts.get(codeStatut);
		return new SousActiviteSuivi(sousActivite.getId(), sousActivite.getCode(),
				sousActivite.getDesignation(), sousActivite.getDateDebutPrevue(), sousActivite.getDateFinPrevue(),
				sousActivite.getDateDebutReelle(), sousActivite.getDateFinReelle(), pourcentage,
				codeStatut, statut.getLibelle(),
				dernier == null ? null : dernier.getCommentaire(),
				dernier == null ? null : dernier.getDateChangement(),
				dernier == null ? null : dernier.getUtilisateur().nomComplet());
	}

	private boolean aRole(Map<Integer, List<AffectationLigne>> affectations, Integer idActivite,
			Integer idUtilisateur, String role) {
		return affectations.getOrDefault(idActivite, List.of())
				.stream()
				.anyMatch(ligne -> idUtilisateur.equals(ligne.idUtilisateur()) && role.equals(ligne.codeRole()));
	}

	private Activite trouverPrincipale(Integer idActivite) {
		return activiteRepository.findByIdPourModification(idActivite)
				.filter(Activite::estPrincipale)
				.orElseThrow(this::introuvable);
	}

	private Statut statut(String code) {
		return statutRepository.findByCode(code)
				.orElseThrow(() -> new IllegalStateException("Statut absent de la base : " + code));
	}

	private RessourceIntrouvableException introuvable() {
		return new RessourceIntrouvableException("Cette activité n'existe pas.");
	}

}
