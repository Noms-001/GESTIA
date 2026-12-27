package com.example.backend.service;

import com.example.backend.dto.AffectationsResponse;
import com.example.backend.dto.AffectationsResponse.ActiviteAffectation;
import com.example.backend.dto.AffectationsResponse.ServiceAffectation;
import com.example.backend.dto.AffectationsResponse.SousActiviteAffectation;
import com.example.backend.dto.AjouterParticipantsRequest;
import com.example.backend.dto.AffecterSousActivitesRequest;
import com.example.backend.dto.ConfirmerAffectationRequest;
import com.example.backend.dto.ModifierResponsablesRequest;
import com.example.backend.dto.ReferentielsResponse.Option;
import com.example.backend.exception.ConflitException;
import com.example.backend.exception.DonneesInvalidesException;
import com.example.backend.exception.RessourceIntrouvableException;
import com.example.backend.model.Activite;
import com.example.backend.model.ServiceDepartement;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.AffectationRepository;
import com.example.backend.repository.AffectationRepository.AffectationLigne;
import com.example.backend.repository.AffectationRepository.NouvelleAffectation;
import com.example.backend.repository.ActiviteRepository;
import com.example.backend.repository.UtilisateurRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Affectations des activités validées, enregistrées dans la table existante à
 * la confirmation.
 */
@Service
@RequiredArgsConstructor
public class AffectationService {

	private static final String RESPONSABLE = "RESPONSABLE";

	private static final String SUPPLEANT = "SUPPLEANT";

	private static final String PARTICIPANT = "PARTICIPANT";

	private final ActiviteRepository activiteRepository;

	private final UtilisateurRepository utilisateurRepository;

	private final AffectationRepository affectationRepository;

	private final PerimetreService perimetreService;

	private final NotificationService notificationService;

	@Transactional(readOnly = true)
	public AffectationsResponse lister(String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		List<ServiceDepartement> services = perimetreService.servicesAutorises(utilisateur);
		List<Integer> idsServices = services.stream().map(ServiceDepartement::getId).toList();
		if (idsServices.isEmpty()) {
			return new AffectationsResponse(List.of());
		}

		List<Activite> activites = activiteRepository.findValideesPourAffectation(idsServices, CircuitService.VALIDEE);
		List<Integer> idsActivites = activites.stream()
				.flatMap(activite -> Stream.concat(Stream.of(activite), activite.getSousActivites().stream()))
				.map(Activite::getId)
				.toList();
		Map<Integer, List<AffectationLigne>> affectations = affectationRepository
				.lignesAffectation(idsActivites)
				.stream()
				.collect(Collectors.groupingBy(AffectationLigne::idActivite));
		Map<Integer, List<Activite>> activitesParService = activites.stream()
				.collect(Collectors.groupingBy(activite -> activite.getService().getId()));
		Map<Integer, List<Option>> utilisateursParService = services.stream()
				.collect(Collectors.toMap(ServiceDepartement::getId,
						service -> utilisateurRepository
								.findAffectables(service.getId(), service.getDepartement().getId())
								.stream()
								.map(membre -> new Option(membre.getId(), membre.nomComplet()))
								.toList()));
		Map<Integer, Set<Integer>> membresParService = utilisateursParService.entrySet()
				.stream()
				.collect(Collectors.toMap(Map.Entry::getKey, entree -> entree.getValue()
						.stream()
						.map(Option::id)
						.collect(Collectors.toSet())));
		Set<Integer> idsDecidees = affectationRepository.activitesDecidees(utilisateur.getId(), activites.stream()
				.map(Activite::getId)
				.toList());

		return new AffectationsResponse(services.stream()
				.map(service -> {
					Set<Integer> membres = membresParService.getOrDefault(service.getId(), Set.of());
					List<ActiviteAffectation> activitesDuService = activitesParService
							.getOrDefault(service.getId(), List.of())
							.stream()
							.map(activite -> reponse(activite, affectations, utilisateur.getId(),
									idsDecidees.contains(activite.getId()), membres.contains(utilisateur.getId())))
							.filter(activite -> activite.peutAffecterInitial() || activite.peutGererAffectation()
									|| activite.peutModifierResponsables())
							.toList();
					return new ServiceAffectation(service.getId(), service.getNom(),
							utilisateursParService.getOrDefault(service.getId(), List.of()), activitesDuService);
				})
				.filter(service -> !service.activites().isEmpty())
				.toList());
	}

	@Transactional(readOnly = true)
	public ServiceAffectation consulter(Integer idActivite, String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		Activite activite = activiteRepository.findById(idActivite)
				.filter(Activite::estPrincipale)
				.orElseThrow(this::introuvable);
		ServiceDepartement service = activite.getService();
		perimetreService.serviceAutorise(utilisateur, service.getId());

		List<Utilisateur> membres = utilisateurRepository.findAffectables(service.getId(),
				service.getDepartement().getId());
		List<Option> options = membres.stream()
				.map(membre -> new Option(membre.getId(), membre.nomComplet()))
				.toList();
		List<Integer> idsAffectations = Stream.concat(Stream.of(activite),
				activite.getSousActivites().stream()).map(Activite::getId).toList();
		Map<Integer, List<AffectationLigne>> affectations = affectationRepository
				.lignesAffectation(idsAffectations)
				.stream()
				.collect(Collectors.groupingBy(AffectationLigne::idActivite));
		boolean estDecideur = affectationRepository.activitesDecidees(utilisateur.getId(),
				List.of(activite.getId())).contains(activite.getId());
		boolean estAffectable = membres.stream().anyMatch(membre -> membre.getId().equals(utilisateur.getId()));

		ActiviteAffectation detail = reponse(activite, affectations, utilisateur.getId(), estDecideur,
				estAffectable);
		return new ServiceAffectation(service.getId(), service.getNom(), options, List.of(detail));
	}

	@Transactional
	public void confirmer(Integer idActivite, ConfirmerAffectationRequest requete, String matricule) {
		Activite activite = trouverAffectable(idActivite, matricule);
		if (affectationRepository.estConfirmee(activite.getId())) {
			throw new ConflitException("Cette affectation est déjà confirmée.");
		}
		if (requete.idResponsable() == null && requete.idSuppleant() == null) {
			throw new DonneesInvalidesException("Un responsable ou un suppléant est obligatoire.");
		}
		if (new HashSet<>(requete.idsParticipants()).size() != requete.idsParticipants().size()) {
			throw new DonneesInvalidesException("Un participant est sélectionné plusieurs fois.");
		}

		Utilisateur decideur = perimetreService.utilisateur(matricule);
		Set<Integer> membres = membresDuService(activite);
		if (!membres.contains(decideur.getId())
				|| !affectationRepository.estDecideur(activite.getId(), decideur.getId())) {
			throw new ConflitException("Seul un décideur ayant validé une étape peut affecter cette activité.");
		}
		List<NouvelleAffectation> aInserer = new ArrayList<>();
		Set<Integer> personnesActivite = new HashSet<>();
		if (requete.idResponsable() != null) {
			ajouterAffectation(activite.getId(), requete.idResponsable(), RESPONSABLE, membres, aInserer,
					personnesActivite);
		}
		if (requete.idSuppleant() != null) {
			ajouterAffectation(activite.getId(), requete.idSuppleant(), SUPPLEANT, membres, aInserer,
					personnesActivite);
		}
		requete.idsParticipants().forEach(participant -> ajouterAffectation(activite.getId(), participant,
				PARTICIPANT, membres, aInserer, personnesActivite));
		insererAffectations(aInserer);
		List<Integer> idsAffectes = aInserer.stream().map(NouvelleAffectation::idUtilisateur).toList();
		notifierAffectes(activite, idsAffectes, "Affectation confirmée : " + activite.getCode(),
				"Vous avez été affecté(e) à l'activité « %s » (%s)."
					.formatted(activite.getDesignation(), activite.getCode()));
	}

	@Transactional
	public void modifierResponsables(Integer idActivite, ModifierResponsablesRequest requete, String matricule) {
		Activite activite = trouverAffectable(idActivite, matricule);
		if (!affectationRepository.estConfirmee(activite.getId())) {
			throw new ConflitException("Confirmez d'abord l'affectation de l'activité.");
		}
		if (requete.idResponsable() == null && requete.idSuppleant() == null) {
			throw new DonneesInvalidesException("Un responsable ou un suppléant est obligatoire.");
		}
		if (requete.idResponsable() != null && requete.idResponsable().equals(requete.idSuppleant())) {
			throw new DonneesInvalidesException("Le responsable et le suppléant doivent être deux personnes différentes.");
		}

		Utilisateur decideur = perimetreService.utilisateur(matricule);
		Set<Integer> membres = membresDuService(activite);
		if (!membres.contains(decideur.getId())
				|| !affectationRepository.estDecideur(activite.getId(), decideur.getId())) {
			throw new ConflitException("Seul un décideur ayant validé une étape peut modifier les responsables.");
		}

		List<AffectationLigne> lignes = affectationRepository.lignesAffectation(List.of(activite.getId()));
		Set<Integer> participants = lignes.stream()
				.filter(ligne -> PARTICIPANT.equals(ligne.codeRole()))
				.map(AffectationLigne::idUtilisateur)
				.collect(Collectors.toSet());
		List<NouvelleAffectation> aInserer = new ArrayList<>();
		Set<Integer> personnes = new HashSet<>(participants);
		if (requete.idResponsable() != null) {
			ajouterAffectation(activite.getId(), requete.idResponsable(), RESPONSABLE, membres, aInserer,
					personnes);
		}
		if (requete.idSuppleant() != null) {
			ajouterAffectation(activite.getId(), requete.idSuppleant(), SUPPLEANT, membres, aInserer,
					personnes);
		}

		List<NouvelleAffectation> nouveauxResponsables = aInserer.stream()
				.filter(affectation -> {
					AffectationLigne existante = parRole(lignes, affectation.codeRole());
					return existante == null || !existante.idUtilisateur().equals(affectation.idUtilisateur());
				})
				.toList();
		affectationRepository.desaffecterResponsables(activite.getId());
		insererAffectations(aInserer);
		notifierAffectes(activite,
				nouveauxResponsables.stream().map(NouvelleAffectation::idUtilisateur).toList(),
				"Responsabilités modifiées : " + activite.getCode(),
				"Vous avez été désigné(e) responsable ou suppléant de l'activité « %s » (%s)."
					.formatted(activite.getDesignation(), activite.getCode()));
	}

	@Transactional
	public void ajouterParticipants(Integer idActivite, AjouterParticipantsRequest requete, String matricule) {
		Activite activite = trouverAffectable(idActivite, matricule);
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		Set<Integer> membres = membresDuService(activite);
		if (!membres.contains(utilisateur.getId())
				|| !affectationRepository.estResponsableOuSuppleant(activite.getId(), utilisateur.getId())) {
			throw new ConflitException("Seul le responsable ou son suppléant peut ajouter des participants.");
		}
		if (new HashSet<>(requete.idsParticipants()).size() != requete.idsParticipants().size()) {
			throw new DonneesInvalidesException("Un participant est sélectionné plusieurs fois.");
		}

		Set<Integer> personnesActivite = affectationRepository.lignesAffectation(List.of(activite.getId()))
				.stream()
				.map(AffectationLigne::idUtilisateur)
				.collect(Collectors.toSet());
		List<NouvelleAffectation> aInserer = new ArrayList<>();
		requete.idsParticipants().forEach(participant -> ajouterAffectation(activite.getId(), participant,
				PARTICIPANT, membres, aInserer, personnesActivite));
		insererAffectations(aInserer);
		notifierAffectes(activite, aInserer.stream().map(NouvelleAffectation::idUtilisateur).toList(),
				"Ajout à l'activité : " + activite.getCode(),
				"Vous avez été ajouté(e) comme participant à l'activité « %s » (%s)."
					.formatted(activite.getDesignation(), activite.getCode()));
	}

	@Transactional
	public void affecterSousActivites(Integer idActivite, AffecterSousActivitesRequest requete, String matricule) {
		Activite activite = trouverAffectable(idActivite, matricule);
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		if (!affectationRepository.estConfirmee(activite.getId())) {
			throw new ConflitException("Confirmez d'abord l'affectation de l'activité.");
		}
		Set<Integer> membres = membresDuService(activite);
		if (!membres.contains(utilisateur.getId())
				|| !affectationRepository.estResponsable(activite.getId(), utilisateur.getId())) {
			throw new ConflitException("Seul le responsable peut affecter les sous-activités.");
		}

		Map<Integer, Activite> sousActivites = activite.getSousActivites()
				.stream()
				.collect(Collectors.toMap(Activite::getId, activiteEnfant -> activiteEnfant));
		Map<Integer, AffecterSousActivitesRequest.SousActivite> demandes = new HashMap<>();
		for (AffecterSousActivitesRequest.SousActivite demande : requete.sousActivites()) {
			if (demandes.putIfAbsent(demande.id(), demande) != null) {
				throw new DonneesInvalidesException("Une sous-activité est présente plusieurs fois.");
			}
		}
		if (!demandes.keySet().equals(sousActivites.keySet())) {
			throw new DonneesInvalidesException("Les sous-activités affectées ne correspondent pas à l'activité.");
		}

		Map<Integer, Set<Integer>> participantsDejaAffectes = affectationRepository
				.lignesAffectation(new ArrayList<>(sousActivites.keySet()))
				.stream()
				.filter(ligne -> PARTICIPANT.equals(ligne.codeRole()))
				.collect(Collectors.groupingBy(AffectationLigne::idActivite,
						Collectors.mapping(AffectationLigne::idUtilisateur, Collectors.toSet())));
		Set<Integer> participantsActivite = new HashSet<>(affectationRepository.idsParticipants(activite.getId()));
		List<NouvelleAffectation> aInserer = new ArrayList<>();
		demandes.forEach((idSousActivite, demande) -> {
			if (new HashSet<>(demande.idsParticipants()).size() != demande.idsParticipants().size()) {
				throw new DonneesInvalidesException("Un participant est sélectionné plusieurs fois.");
			}
			for (Integer participant : demande.idsParticipants()) {
				if (!participantsActivite.contains(participant) || !membres.contains(participant)) {
					throw new DonneesInvalidesException(
							"Seuls les participants de l'activité appartenant au même service peuvent être affectés.");
				}
				aInserer.add(new NouvelleAffectation(idSousActivite, participant, PARTICIPANT));
			}
		});

		Map<String, Integer> roles = idsRoles(aInserer);
		affectationRepository.desaffecterSousActivites(activite.getId());
		affectationRepository.inserer(aInserer, roles);
		demandes.forEach((idSousActivite, demande) -> {
			Set<Integer> dejaAffectes = participantsDejaAffectes.getOrDefault(idSousActivite, Set.of());
			List<Integer> nouveauxParticipants = demande.idsParticipants()
					.stream()
					.filter(participant -> !dejaAffectes.contains(participant))
					.toList();
			if (!nouveauxParticipants.isEmpty()) {
				Activite sousActivite = sousActivites.get(idSousActivite);
				notifierAffectes(activite, nouveauxParticipants,
						"Sous-activité attribuée : " + sousActivite.getCode(),
						"Vous avez été affecté(e) à la sous-activité « %s » (%s) de l'activité « %s »."
							.formatted(sousActivite.getDesignation(), sousActivite.getCode(),
									activite.getDesignation()));
			}
		});
	}

	private void notifierAffectes(Activite activite, List<Integer> idsUtilisateurs, String titre, String message) {
		if (!idsUtilisateurs.isEmpty()) {
			notificationService.notifier(utilisateurRepository.findAllById(idsUtilisateurs.stream().distinct().toList()),
					activite, titre, message);
		}
	}

	private void insererAffectations(List<NouvelleAffectation> aInserer) {
		Map<String, Integer> roles = idsRoles(aInserer);
		affectationRepository.inserer(aInserer, roles);
	}

	private Map<String, Integer> idsRoles(List<NouvelleAffectation> affectations) {
		List<String> codesRoles = affectations.stream()
				.map(NouvelleAffectation::codeRole)
				.distinct()
				.toList();
		Map<String, Integer> roles = affectationRepository.idsRoles(codesRoles);
		List<String> rolesManquants = codesRoles.stream().filter(code -> !roles.containsKey(code)).toList();
		if (!rolesManquants.isEmpty()) {
			throw new DonneesInvalidesException("Les rôles suivants ne sont pas disponibles : "
					+ String.join(", ", rolesManquants) + ".");
		}
		return roles;
	}

	private void ajouterAffectation(Integer idActivite, Integer idUtilisateur, String codeRole,
			Set<Integer> membres, List<NouvelleAffectation> affectations, Set<Integer> personnes) {
		if (idUtilisateur == null) {
			throw new DonneesInvalidesException("La personne affectée est obligatoire.");
		}
		if (!membres.contains(idUtilisateur)) {
			throw new DonneesInvalidesException(
					"Chaque personne affectée doit appartenir au service ou au département de l'activité.");
		}
		if (!personnes.add(idUtilisateur)) {
			throw new DonneesInvalidesException("Une personne ne peut recevoir qu'un rôle par activité.");
		}
		affectations.add(new NouvelleAffectation(idActivite, idUtilisateur, codeRole));
	}

	private ActiviteAffectation reponse(Activite activite, Map<Integer, List<AffectationLigne>> affectations,
			Integer idUtilisateur, boolean estDecideur, boolean estAffectable) {
		List<AffectationLigne> lignes = affectations.getOrDefault(activite.getId(), List.of());
		AffectationLigne responsable = parRole(lignes, RESPONSABLE);
		AffectationLigne suppleant = parRole(lignes, SUPPLEANT);
		boolean confirmee = responsable != null || suppleant != null;
		List<Integer> participants = lignes.stream()
				.filter(ligne -> PARTICIPANT.equals(ligne.codeRole()))
				.map(AffectationLigne::idUtilisateur)
				.toList();
		boolean statutAffectable = CircuitService.VALIDEE.equals(activite.statutActuel().getCode());
		boolean peutGererAffectation = statutAffectable && estAffectable && lignes.stream()
				.anyMatch(ligne -> idUtilisateur.equals(ligne.idUtilisateur())
						&& (RESPONSABLE.equals(ligne.codeRole()) || SUPPLEANT.equals(ligne.codeRole())));
		boolean peutAffecterSousActivites = statutAffectable && estAffectable && responsable != null
				&& idUtilisateur.equals(responsable.idUtilisateur());
		boolean peutModifierResponsables = statutAffectable && confirmee && estDecideur && estAffectable;
		AffectationLigne affecteur = responsable == null ? suppleant : responsable;
		return new ActiviteAffectation(activite.getId(), activite.getCode(), activite.getDesignation(),
				id(responsable), nom(responsable), id(suppleant), nom(suppleant), participants, confirmee,
				affecteur == null ? null : affecteur.dateAffectation(),
				statutAffectable && !confirmee && estDecideur && estAffectable,
				peutGererAffectation, peutAffecterSousActivites, peutModifierResponsables,
				activite.getSousActivites()
						.stream()
						.map(sousActivite -> reponseSousActivite(sousActivite, affectations))
						.toList());
	}

	private SousActiviteAffectation reponseSousActivite(Activite activite,
			Map<Integer, List<AffectationLigne>> affectations) {
		List<AffectationLigne> lignes = affectations.getOrDefault(activite.getId(), List.of());
		List<Integer> participants = lignes.stream()
				.filter(ligne -> PARTICIPANT.equals(ligne.codeRole()))
				.map(AffectationLigne::idUtilisateur)
				.toList();
		return new SousActiviteAffectation(activite.getId(), activite.getCode(), activite.getDesignation(),
				participants);
	}

	private AffectationLigne parRole(List<AffectationLigne> lignes, String codeRole) {
		return lignes.stream().filter(ligne -> codeRole.equals(ligne.codeRole())).findFirst().orElse(null);
	}

	private Integer id(AffectationLigne ligne) {
		return ligne == null ? null : ligne.idUtilisateur();
	}

	private String nom(AffectationLigne ligne) {
		return ligne == null ? null : ligne.nomComplet();
	}

	private Activite trouverAffectable(Integer id, String matricule) {
		Activite activite = activiteRepository.findByIdPourModification(id)
				.filter(Activite::estPrincipale)
				.orElseThrow(this::introuvable);
		if (!CircuitService.VALIDEE.equals(activite.statutActuel().getCode())) {
			throw new ConflitException("Seules les activités validées peuvent être affectées.");
		}
		perimetreService.serviceAutorise(perimetreService.utilisateur(matricule), activite.getService().getId());
		return activite;
	}

	private Set<Integer> membresDuService(Activite activite) {
		return utilisateurRepository
				.findAffectables(activite.getService().getId(), activite.getService().getDepartement().getId())
				.stream()
				.map(Utilisateur::getId)
				.collect(Collectors.toSet());
	}

	private RessourceIntrouvableException introuvable() {
		return new RessourceIntrouvableException("Cette activité n'existe pas.");
	}

}
