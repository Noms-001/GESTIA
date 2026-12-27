package com.example.backend.service;

import com.example.backend.dto.PlanActionAffectationRequest;
import com.example.backend.dto.PlanActionAffectationResponse;
import com.example.backend.dto.PlanActionAffectationResponse.Affectation;
import com.example.backend.dto.ReferentielsResponse.Option;
import com.example.backend.exception.ConflitException;
import com.example.backend.exception.DonneesInvalidesException;
import com.example.backend.exception.RessourceIntrouvableException;
import com.example.backend.model.ServiceDepartement;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.AffectationRepository;
import com.example.backend.repository.PlanActionRepository;
import com.example.backend.repository.PlanActionRepository.AffectationPlanAction;
import com.example.backend.repository.ServiceDepartementRepository;
import com.example.backend.repository.UtilisateurRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PlanActionAffectationService {

	private static final String RESPONSABLE = "RESPONSABLE";
	private static final String SUPPLEANT = "SUPPLEANT";
	private static final String PARTICIPANT = "PARTICIPANT";
	private static final String TERMINEE = "TERMINEE";

	private final PlanActionRepository planActionRepository;
	private final AffectationRepository affectationRepository;
	private final UtilisateurRepository utilisateurRepository;
	private final PerimetreService perimetreService;

	@Transactional(readOnly = true)
	public PlanActionAffectationResponse consulter(Integer idPlanAction, String matricule) {
		Contexte contexte = contexte(idPlanAction, matricule);
		List<Option> utilisateurs = contexte.utilisateurs().values().stream().toList();
		List<Affectation> affectations = planActionRepository.affectations(idPlanAction).stream()
				.map(ligne -> new Affectation(ligne.codeRole(), ligne.idUtilisateur(), ligne.nomComplet()))
				.toList();
		boolean peutGerer = !TERMINEE.equals(contexte.codeStatut())
				&& contexte.utilisateurs().containsKey(contexte.utilisateur().getId());
		return new PlanActionAffectationResponse(utilisateurs, affectations, peutGerer);
	}

	@Transactional
	public void enregistrer(Integer idPlanAction, PlanActionAffectationRequest requete, String matricule) {
		Contexte contexte = contexte(idPlanAction, matricule);
		if (!contexte.utilisateurs().containsKey(contexte.utilisateur().getId())) {
			throw new ConflitException("Seuls les membres des services liés au plan peuvent gérer ses affectations.");
		}
		if (requete.idResponsable() == null && requete.idSuppleant() == null) {
			throw new DonneesInvalidesException("Un responsable ou un suppléant est obligatoire.");
		}
		if (new HashSet<>(requete.idsParticipants()).size() != requete.idsParticipants().size()) {
			throw new DonneesInvalidesException("Un participant est sélectionné plusieurs fois.");
		}

		List<AffectationPlanAction> affectations = new ArrayList<>();
		Set<Integer> personnes = new HashSet<>();
		ajouter(requete.idResponsable(), RESPONSABLE, contexte.utilisateurs(), personnes, affectations);
		ajouter(requete.idSuppleant(), SUPPLEANT, contexte.utilisateurs(), personnes, affectations);
		requete.idsParticipants().forEach(id -> ajouter(id, PARTICIPANT, contexte.utilisateurs(),
				personnes, affectations));

		List<String> rolesDemandes = List.of(RESPONSABLE, SUPPLEANT, PARTICIPANT);
		Map<String, Integer> roles = affectationRepository.idsRoles(rolesDemandes);
		if (roles.size() != rolesDemandes.size()) {
			throw new DonneesInvalidesException("Les rôles d'affectation ne sont pas tous disponibles.");
		}
		planActionRepository.verrouillerPourAvancement(idPlanAction);
		if (TERMINEE.equals(planActionRepository.avancement(idPlanAction).codeStatut())) {
			throw new ConflitException("Les affectations d'un plan terminé ne peuvent plus être modifiées.");
		}
		planActionRepository.desaffecter(idPlanAction);
		planActionRepository.affecter(idPlanAction, affectations, roles);
	}

	private Contexte contexte(Integer idPlanAction, String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		List<ServiceDepartement> servicesAutorises = perimetreService.servicesAutorises(utilisateur);
		List<Integer> idsAutorises = servicesAutorises.stream().map(ServiceDepartement::getId).toList();
		List<Integer> idsPourAcces = idsAutorises.isEmpty() ? List.of(-1) : idsAutorises;
		planActionRepository.consulterAccessible(idPlanAction, idsPourAcces, utilisateur.getId())
				.orElseThrow(() -> new RessourceIntrouvableException("Ce plan d'action n'est pas disponible."));

		Set<Integer> servicesDuPlan = new HashSet<>(
				planActionRepository.servicesPourAffectation(idPlanAction, idsAutorises));
		Map<Integer, Option> utilisateurs = new LinkedHashMap<>();
		servicesAutorises.stream()
				.filter(service -> servicesDuPlan.contains(service.getId()))
				.flatMap(service -> utilisateurRepository
						.findAffectables(service.getId(), service.getDepartement().getId())
						.stream())
				.forEach(membre -> utilisateurs.putIfAbsent(
						membre.getId(), new Option(membre.getId(), membre.nomComplet())));
		String codeStatut = planActionRepository.avancement(idPlanAction).codeStatut();
		return new Contexte(utilisateur, utilisateurs, codeStatut);
	}

	private void ajouter(Integer idUtilisateur, String codeRole, Map<Integer, Option> utilisateurs,
			Set<Integer> personnes, List<AffectationPlanAction> affectations) {
		if (idUtilisateur == null) return;
		if (!utilisateurs.containsKey(idUtilisateur)) {
			throw new DonneesInvalidesException(
					"Chaque personne affectée doit appartenir à un service lié au plan d'action.");
		}
		if (!personnes.add(idUtilisateur)) {
			throw new DonneesInvalidesException("Une personne ne peut recevoir qu'un rôle par plan d'action.");
		}
		affectations.add(new AffectationPlanAction(codeRole, idUtilisateur,
				utilisateurs.get(idUtilisateur).nom()));
	}

	private record Contexte(Utilisateur utilisateur, Map<Integer, Option> utilisateurs, String codeStatut) {
	}
}
