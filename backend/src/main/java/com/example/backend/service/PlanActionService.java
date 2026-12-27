package com.example.backend.service;

import com.example.backend.dto.PlanActionRequest;
import com.example.backend.dto.PlanActionResponse;
import com.example.backend.dto.PlanActionDetailResponse;
import com.example.backend.dto.PlanActionListeResponse;
import com.example.backend.dto.PlanActionOption;
import com.example.backend.dto.SignalementResponse;
import com.example.backend.exception.ConflitException;
import com.example.backend.exception.DonneesInvalidesException;
import com.example.backend.exception.RessourceIntrouvableException;
import com.example.backend.model.ServiceDepartement;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.OrigineRepository;
import com.example.backend.repository.PlanActionRepository;
import java.time.Year;
import java.util.HashSet;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PlanActionService {

	private static final int TAILLE_RECHERCHE_MAX = 100;
	private static final int TAILLE_PAGE = 20;

	private final PlanActionRepository planActionRepository;

	private final OrigineRepository origineRepository;

	private final PerimetreService perimetreService;

	@Transactional(readOnly = true)
	public String prochainCode() {
		return planActionRepository.prochainCode(Year.now().getValue());
	}

	@Transactional(readOnly = true)
	public PlanActionListeResponse lister(String recherche, String statut, int pageDemandee, String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		List<Integer> services = idsServicesAutorises(utilisateur);
		String terme = nettoyerRecherche(recherche);
		List<String> statuts = List.of("NON_COMMENCEE", "EN_COURS", "TERMINEE");
		String statutFiltre = statuts.contains(statut) ? statut : null;
		long total = planActionRepository.compter(services, utilisateur.getId(), terme, statutFiltre);
		int pages = (int) ((total + TAILLE_PAGE - 1) / TAILLE_PAGE);
		int page = pages == 0 ? 0 : Math.min(Math.max(pageDemandee, 0), pages - 1);
		List<PlanActionOption> plansAction = planActionRepository.lister(services, utilisateur.getId(),
				terme, statutFiltre, TAILLE_PAGE, (long) page * TAILLE_PAGE);
		long totalGeneral = statutFiltre == null ? total
				: planActionRepository.compter(services, utilisateur.getId(), terme, null);
		return new PlanActionListeResponse(plansAction, page, pages, total, totalGeneral,
				planActionRepository.compterParStatut(services, utilisateur.getId(), terme));
	}

	@Transactional(readOnly = true)
	public PlanActionDetailResponse consulter(Integer id, String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		List<Integer> services = idsServicesAutorises(utilisateur);
		PlanActionRepository.PlanActionLigne plan = planActionRepository.consulterAccessible(
				id, services, utilisateur.getId())
				.orElseThrow(() -> new RessourceIntrouvableException("Ce plan d'action n'est pas disponible."));
		return new PlanActionDetailResponse(plan.id(), plan.code(), plan.designation(),
				plan.dateDebutPrevue(), plan.dateFinPrevue(),
				planActionRepository.originesAccessibles(id, services, utilisateur.getId()),
				planActionRepository.avancement(id), planActionRepository.historique(id));
	}

	@Transactional(readOnly = true)
	public SignalementResponse.ListeSignalements rechercherOrigines(String recherche, String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		List<Integer> services = idsServicesAutorises(utilisateur);
		String terme = nettoyerRecherche(recherche);
		return new SignalementResponse.ListeSignalements(
				origineRepository.rechercherPourPlanAction(services, utilisateur.getId(), terme));
	}

	@Transactional
	public PlanActionResponse creer(PlanActionRequest requete, String matricule) {
		if (requete.dateFinPrevue().isBefore(requete.dateDebutPrevue())) {
			throw new DonneesInvalidesException("La date de fin prévue doit suivre la date de début prévue.");
		}
		if (new HashSet<>(requete.idsOrigines()).size() != requete.idsOrigines().size()) {
			throw new DonneesInvalidesException("Une même origine ne peut être ajoutée qu'une fois.");
		}

		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		List<Integer> services = idsServicesAutorises(utilisateur);
		for (Integer idOrigine : requete.idsOrigines()) {
			if (idOrigine == null || !origineRepository.estAccessible(
					idOrigine, services, utilisateur.getId())
					|| origineRepository.estDejaDansUnPlanAction(idOrigine)) {
				throw new RessourceIntrouvableException("Une des origines sélectionnées n'est pas disponible.");
			}
		}

		int annee = Year.now().getValue();
		planActionRepository.verrouillerSequence(annee);
		String code = planActionRepository.prochainCode(annee);
		Integer idPlanAction = planActionRepository.creer(code, requete.designation().trim(),
				requete.dateDebutPrevue(), requete.dateFinPrevue(), requete.idsOrigines());
		if (idPlanAction == null) {
			throw new ConflitException("Ce code de plan d'action est déjà utilisé.");
		}
		return new PlanActionResponse(idPlanAction, code, requete.designation().trim(),
				requete.dateDebutPrevue(), requete.dateFinPrevue(), List.copyOf(requete.idsOrigines()));
	}

	private List<Integer> idsServicesAutorises(Utilisateur utilisateur) {
		List<Integer> services = perimetreService.servicesAutorises(utilisateur).stream()
				.map(ServiceDepartement::getId)
				.toList();
		return services.isEmpty() ? List.of(-1) : services;
	}

	private String nettoyerRecherche(String recherche) {
		String terme = recherche == null ? "" : recherche.trim();
		return terme.length() > TAILLE_RECHERCHE_MAX ? terme.substring(0, TAILLE_RECHERCHE_MAX) : terme;
	}
}
