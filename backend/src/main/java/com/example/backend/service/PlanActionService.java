package com.example.backend.service;

import com.example.backend.dto.PlanActionRequest;
import com.example.backend.dto.PlanActionResponse;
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

	private final PlanActionRepository planActionRepository;

	private final OrigineRepository origineRepository;

	private final PerimetreService perimetreService;

	@Transactional(readOnly = true)
	public String prochainCode() {
		return planActionRepository.prochainCode(Year.now().getValue());
	}

	@Transactional(readOnly = true)
	public SignalementResponse.ListeSignalements rechercherOrigines(String recherche, String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		List<Integer> services = perimetreService.servicesAutorises(utilisateur).stream()
				.map(ServiceDepartement::getId)
				.toList();
		String terme = recherche == null ? "" : recherche.trim();
		if (terme.length() > TAILLE_RECHERCHE_MAX) {
			terme = terme.substring(0, TAILLE_RECHERCHE_MAX);
		}
		return new SignalementResponse.ListeSignalements(
				origineRepository.rechercherPourPlanAction(services.isEmpty() ? List.of(-1) : services,
						utilisateur.getId(), terme));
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
		List<Integer> services = perimetreService.servicesAutorises(utilisateur).stream()
				.map(ServiceDepartement::getId)
				.toList();
		List<Integer> servicesAutorises = services.isEmpty() ? List.of(-1) : services;
		for (Integer idOrigine : requete.idsOrigines()) {
			if (idOrigine == null || !origineRepository.estAccessible(
					idOrigine, servicesAutorises, utilisateur.getId())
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
}
