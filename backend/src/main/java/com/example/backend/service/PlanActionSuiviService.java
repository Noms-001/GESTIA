package com.example.backend.service;

import com.example.backend.dto.MettreAJourAvancementRequest;
import com.example.backend.dto.PlanActionSuiviResponse;
import com.example.backend.exception.ConflitException;
import com.example.backend.exception.DonneesInvalidesException;
import com.example.backend.exception.RessourceIntrouvableException;
import com.example.backend.model.ServiceDepartement;
import com.example.backend.model.Statut;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.PlanActionRepository;
import com.example.backend.repository.StatutRepository;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PlanActionSuiviService {

	private static final String NON_COMMENCEE = "NON_COMMENCEE";
	private static final String EN_COURS = "EN_COURS";
	private static final String TERMINEE = "TERMINEE";
	private static final BigDecimal ZERO = BigDecimal.ZERO;
	private static final BigDecimal CENT = BigDecimal.valueOf(100);

	private final PlanActionRepository planActionRepository;
	private final StatutRepository statutRepository;
	private final PerimetreService perimetreService;

	@Transactional(readOnly = true)
	public PlanActionSuiviResponse lister(String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		List<Integer> services = perimetreService.servicesAutorises(utilisateur).stream()
				.map(ServiceDepartement::getId)
				.toList();
		return new PlanActionSuiviResponse(
				planActionRepository.listerPourSuivi(services, utilisateur.getId()));
	}

	@Transactional
	public void mettreAJour(Integer idPlanAction, MettreAJourAvancementRequest requete, String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		List<Integer> services = perimetreService.servicesAutorises(utilisateur).stream()
				.map(ServiceDepartement::getId)
				.toList();
		List<Integer> idsPourAcces = services.isEmpty() ? List.of(-1) : services;
		planActionRepository.consulterAccessible(idPlanAction, idsPourAcces, utilisateur.getId())
				.orElseThrow(() -> new RessourceIntrouvableException("Ce plan d'action n'est pas disponible."));
		planActionRepository.verrouillerPourAvancement(idPlanAction);
		BigDecimal actuel = planActionRepository.avancement(idPlanAction).valeurPourcentage();
		if (actuel.compareTo(CENT) == 0) {
			throw new ConflitException("Un plan d'action terminé ne peut plus être mis à jour.");
		}
		if (!planActionRepository.estAffecte(idPlanAction, utilisateur.getId())) {
			throw new ConflitException("Seules les personnes affectées au plan peuvent mettre à jour son avancement.");
		}
		if (requete.valeurPourcentage() == null
				|| requete.valeurPourcentage().compareTo(ZERO) < 0
				|| requete.valeurPourcentage().compareTo(CENT) > 0) {
			throw new DonneesInvalidesException("L'avancement doit être compris entre 0 et 100 %.");
		}
		String commentaire = requete.commentaire() == null ? null : requete.commentaire().trim();
		if (commentaire == null || commentaire.isBlank()) {
			throw new DonneesInvalidesException("Le commentaire est obligatoire pour mettre à jour l'avancement.");
		}

		BigDecimal pourcentage = requete.valeurPourcentage();
		if (pourcentage.compareTo(actuel) < 0) {
			throw new ConflitException("L'avancement d'un plan d'action ne peut pas diminuer.");
		}
		String codeStatut = pourcentage.compareTo(CENT) == 0
				? TERMINEE
				: pourcentage.signum() > 0 ? EN_COURS : NON_COMMENCEE;
		Statut statut = statutRepository.findByCode(codeStatut)
				.orElseThrow(() -> new IllegalStateException("Statut absent de la base : " + codeStatut));
		planActionRepository.enregistrerAvancement(idPlanAction, utilisateur.getId(), statut.getId(),
				pourcentage, commentaire);
		if (pourcentage.compareTo(CENT) == 0) {
			planActionRepository.desaffecter(idPlanAction);
		}
	}
}
