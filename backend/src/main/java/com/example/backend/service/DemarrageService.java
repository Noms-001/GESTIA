package com.example.backend.service;

import com.example.backend.dto.DemarragesResponse;
import com.example.backend.dto.DemarragesResponse.ActiviteDemarrage;
import com.example.backend.dto.DemarragesResponse.SousActiviteDemarrage;
import com.example.backend.exception.ConflitException;
import com.example.backend.exception.RessourceIntrouvableException;
import com.example.backend.model.Activite;
import com.example.backend.model.ServiceDepartement;
import com.example.backend.model.Statut;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.AffectationRepository;
import com.example.backend.repository.AffectationRepository.AffectationLigne;
import com.example.backend.repository.ActiviteRepository;
import com.example.backend.repository.StatutRepository;
import com.example.backend.repository.UtilisateurRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Démarrage des activités par leur équipe affectée et des sous-activités par leurs participants. */
@Service
@RequiredArgsConstructor
public class DemarrageService {

	private static final String NON_COMMENCEE = "NON_COMMENCEE";

	private static final String EN_COURS = "EN_COURS";

	private static final String RESPONSABLE = "RESPONSABLE";

	private static final String SUPPLEANT = "SUPPLEANT";

	private static final String PARTICIPANT = "PARTICIPANT";

	private static final List<String> STATUTS_DEMARRAGE = List.of(CircuitService.VALIDEE, NON_COMMENCEE, EN_COURS);

	private final ActiviteRepository activiteRepository;

	private final AffectationRepository affectationRepository;

	private final StatutRepository statutRepository;

	private final UtilisateurRepository utilisateurRepository;

	private final PerimetreService perimetreService;

	private final NotificationService notificationService;

	@Transactional(readOnly = true)
	public DemarragesResponse lister(String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		List<ServiceDepartement> services = perimetreService.servicesAutorises(utilisateur);
		List<Integer> idsServices = services.stream().map(ServiceDepartement::getId).toList();
		if (idsServices.isEmpty()) {
			return new DemarragesResponse(List.of());
		}

		List<Activite> activites = activiteRepository.findPourDemarrage(idsServices, STATUTS_DEMARRAGE);
		List<Integer> idsRessources = activites.stream()
				.flatMap(activite -> java.util.stream.Stream.concat(
						java.util.stream.Stream.of(activite), activite.getSousActivites().stream()))
				.map(Activite::getId)
				.toList();
		Map<Integer, List<AffectationLigne>> affectations = affectationRepository.lignesAffectation(idsRessources)
				.stream()
				.collect(Collectors.groupingBy(AffectationLigne::idActivite));
		Set<Integer> servicesAffectables = services.stream()
				.filter(service -> utilisateurRepository
						.findAffectables(service.getId(), service.getDepartement().getId())
						.stream()
						.anyMatch(membre -> membre.getId().equals(utilisateur.getId())))
				.map(ServiceDepartement::getId)
				.collect(Collectors.toSet());

		return new DemarragesResponse(activites.stream()
				.filter(activite -> {
					if (!servicesAffectables.contains(activite.getService().getId())) {
						return false;
					}
					boolean gereActivite = responsableOuSuppleant(
							lignes(affectations, activite.getId()), utilisateur.getId());
					return gereActivite || activite.getSousActivites()
							.stream()
							.anyMatch(sousActivite -> aRole(lignes(affectations, sousActivite.getId()),
									utilisateur.getId(), PARTICIPANT));
				})
				.map(activite -> reponse(activite, affectations, utilisateur.getId(),
						servicesAffectables.contains(activite.getService().getId())))
				.toList());
	}

	@Transactional
	public void demarrer(Integer idActivite, String matricule) {
		Activite activite = trouverPrincipale(idActivite);
		if (!CircuitService.VALIDEE.equals(activite.statutActuel().getCode())) {
			throw new ConflitException("Seule une activité validée et pas encore démarrée peut être démarrée.");
		}
		Utilisateur utilisateur = utilisateurPour(activite, matricule);
		List<Integer> idsRessources = idsRessources(activite);
		Map<Integer, List<AffectationLigne>> affectations = affectations(idsRessources);
		List<AffectationLigne> lignesActivite = lignes(affectations, activite.getId());
		if (!responsableOuSuppleant(lignesActivite, utilisateur.getId())) {
			throw new ConflitException("Seul le responsable ou son suppléant peut démarrer l'activité.");
		}
		if (!estConfirmee(lignesActivite)) {
			throw new ConflitException("Affectez d'abord un responsable ou un suppléant à l'activité.");
		}

		Set<Integer> participants = utilisateursParRole(lignesActivite, PARTICIPANT);
		for (Activite sousActivite : activite.getSousActivites()) {
			Set<Integer> affectes = utilisateursParRole(lignes(affectations, sousActivite.getId()), PARTICIPANT);
			if (affectes.isEmpty() || !participants.containsAll(affectes)) {
				throw new ConflitException(
						"Affectez chaque sous-activité à au moins un participant de l'activité avant de la démarrer.");
			}
		}

		activite.changerStatut(statut(NON_COMMENCEE), utilisateur, null);
		List<Integer> idsParticipants = utilisateursParRole(lignesActivite, PARTICIPANT).stream().toList();
		if (!idsParticipants.isEmpty()) {
			notificationService.notifier(utilisateurRepository.findAllById(idsParticipants), activite,
					"Activité démarrée : " + activite.getCode(),
					("Le responsable ou son suppléant a démarré l'activité « %s » (%s). "
							+ "Vous pouvez maintenant démarrer les sous-activités qui vous sont affectées.")
							.formatted(activite.getDesignation(), activite.getCode()));
		}
	}

	@Transactional
	public LocalDate demarrerSousActivite(Integer idActivite, Integer idSousActivite, String matricule) {
		Activite activite = trouverPrincipale(idActivite);
		String statutActuel = activite.statutActuel().getCode();
		if (!NON_COMMENCEE.equals(statutActuel) && !EN_COURS.equals(statutActuel)) {
			throw new ConflitException("Le responsable ou son suppléant doit d'abord démarrer l'activité.");
		}
		Activite sousActivite = activite.getSousActivites()
				.stream()
				.filter(element -> element.getId().equals(idSousActivite))
				.findFirst()
				.orElseThrow(this::introuvable);
		if (sousActivite.getDateDebutReelle() != null) {
			throw new ConflitException("Cette sous-activité a déjà été démarrée.");
		}

		Utilisateur utilisateur = utilisateurPour(activite, matricule);
		Map<Integer, List<AffectationLigne>> affectations = affectations(idsRessources(activite));
		List<AffectationLigne> participantsActivite = lignes(affectations, activite.getId());
		List<AffectationLigne> participantsSousActivite = lignes(affectations, sousActivite.getId());
		Set<Integer> idsParticipantsActivite = utilisateursParRole(participantsActivite, PARTICIPANT);
		if (!idsParticipantsActivite.contains(utilisateur.getId())
				|| !utilisateursParRole(participantsSousActivite, PARTICIPANT).contains(utilisateur.getId())) {
			throw new ConflitException("Seul un participant affecté à cette sous-activité peut la démarrer.");
		}

		LocalDate dateDebut = LocalDate.now();
		sousActivite.setDateDebutReelle(dateDebut);
		if (activite.getDateDebutReelle() == null || dateDebut.isBefore(activite.getDateDebutReelle())) {
			activite.setDateDebutReelle(dateDebut);
		}
		if (NON_COMMENCEE.equals(statutActuel)) {
			activite.changerStatut(statut(EN_COURS), utilisateur, null);
		}
		return dateDebut;
	}

	private ActiviteDemarrage reponse(Activite activite, Map<Integer, List<AffectationLigne>> affectations,
			Integer idUtilisateur, boolean estAffectable) {
		List<AffectationLigne> lignesActivite = lignes(affectations, activite.getId());
		boolean gereActivite = estAffectable && responsableOuSuppleant(lignesActivite, idUtilisateur);
		String codeStatut = activite.statutActuel().getCode();
		List<SousActiviteDemarrage> sousActivites = activite.getSousActivites()
				.stream()
				.filter(sousActivite -> gereActivite
						|| aRole(lignes(affectations, sousActivite.getId()), idUtilisateur, PARTICIPANT))
				.map(sousActivite -> {
					List<AffectationLigne> lignesSousActivite = lignes(affectations, sousActivite.getId());
					List<String> participants = nomsParRole(lignesSousActivite, PARTICIPANT);
					boolean peutDemarrer = estAffectable
							&& (NON_COMMENCEE.equals(codeStatut) || EN_COURS.equals(codeStatut))
							&& sousActivite.getDateDebutReelle() == null
							&& aRole(lignesSousActivite, idUtilisateur, PARTICIPANT);
					return new SousActiviteDemarrage(sousActivite.getId(), sousActivite.getCode(),
							sousActivite.getDesignation(), sousActivite.getDateDebutPrevue(),
							sousActivite.getDateDebutReelle(), participants, peutDemarrer);
				})
				.toList();
		List<String> participants = gereActivite ? nomsParRole(lignesActivite, PARTICIPANT) : List.of();
		boolean toutesSousActivitesAffectees = activite.getSousActivites()
				.stream()
				.allMatch(sousActivite -> {
					Set<Integer> idsSousActivite = utilisateursParRole(
							lignes(affectations, sousActivite.getId()), PARTICIPANT);
					return !idsSousActivite.isEmpty()
							&& utilisateursParRole(lignesActivite, PARTICIPANT).containsAll(idsSousActivite);
				});
		boolean peutDemarrer = gereActivite && CircuitService.VALIDEE.equals(codeStatut)
				&& estConfirmee(lignesActivite) && toutesSousActivitesAffectees;
		String raison = gereActivite && CircuitService.VALIDEE.equals(codeStatut)
				&& !toutesSousActivitesAffectees
						? "Affectez chaque sous-activité à un participant de l'activité avant de démarrer."
						: null;
		return new ActiviteDemarrage(activite.getId(), activite.getCode(), activite.getDesignation(),
				codeStatut, activite.statutActuel().getLibelle(), activite.getDateDebutReelle(),
				gereActivite ? nomParRole(lignesActivite, RESPONSABLE) : null,
				gereActivite ? nomParRole(lignesActivite, SUPPLEANT) : null,
				participants, gereActivite, peutDemarrer, raison, sousActivites);
	}

	private List<Integer> idsRessources(Activite activite) {
		List<Integer> ids = new ArrayList<>();
		ids.add(activite.getId());
		activite.getSousActivites().stream().map(Activite::getId).forEach(ids::add);
		return ids;
	}

	private Map<Integer, List<AffectationLigne>> affectations(List<Integer> idsRessources) {
		return affectationRepository.lignesAffectation(idsRessources)
				.stream()
				.collect(Collectors.groupingBy(AffectationLigne::idActivite));
	}

	private List<AffectationLigne> lignes(Map<Integer, List<AffectationLigne>> affectations, Integer id) {
		return affectations.getOrDefault(id, List.of());
	}

	private boolean responsableOuSuppleant(List<AffectationLigne> lignes, Integer idUtilisateur) {
		return lignes.stream().anyMatch(ligne -> idUtilisateur.equals(ligne.idUtilisateur())
				&& (RESPONSABLE.equals(ligne.codeRole()) || SUPPLEANT.equals(ligne.codeRole())));
	}

	private boolean estConfirmee(List<AffectationLigne> lignes) {
		return lignes.stream().anyMatch(ligne -> RESPONSABLE.equals(ligne.codeRole())
				|| SUPPLEANT.equals(ligne.codeRole()));
	}

	private boolean aRole(List<AffectationLigne> lignes, Integer idUtilisateur, String role) {
		return lignes.stream().anyMatch(ligne -> idUtilisateur.equals(ligne.idUtilisateur())
				&& role.equals(ligne.codeRole()));
	}

	private Set<Integer> utilisateursParRole(List<AffectationLigne> lignes, String role) {
		return lignes.stream()
				.filter(ligne -> role.equals(ligne.codeRole()))
				.map(AffectationLigne::idUtilisateur)
				.collect(Collectors.toSet());
	}

	private List<String> nomsParRole(List<AffectationLigne> lignes, String role) {
		return lignes.stream()
				.filter(ligne -> role.equals(ligne.codeRole()))
				.map(AffectationLigne::nomComplet)
				.toList();
	}

	private String nomParRole(List<AffectationLigne> lignes, String role) {
		return lignes.stream()
				.filter(ligne -> role.equals(ligne.codeRole()))
				.map(AffectationLigne::nomComplet)
				.findFirst()
				.orElse(null);
	}

	private Activite trouverPrincipale(Integer id) {
		return activiteRepository.findByIdPourModification(id)
				.filter(Activite::estPrincipale)
				.orElseThrow(this::introuvable);
	}

	private Utilisateur utilisateurPour(Activite activite, String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		perimetreService.serviceAutorise(utilisateur, activite.getService().getId());
		return utilisateur;
	}

	private Statut statut(String code) {
		return statutRepository.findByCode(code)
				.orElseThrow(() -> new IllegalStateException("Statut absent de la base : " + code));
	}

	private RessourceIntrouvableException introuvable() {
		return new RessourceIntrouvableException("Cette activité n'existe pas.");
	}

}
