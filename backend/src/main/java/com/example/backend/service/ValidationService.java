package com.example.backend.service;

import com.example.backend.dto.ActiviteAValiderResponse;
import com.example.backend.dto.ActiviteRejeteeResponse;
import com.example.backend.dto.DecisionRequest;
import com.example.backend.dto.PrioriteResponse;
import com.example.backend.exception.ConflitException;
import com.example.backend.exception.DonneesInvalidesException;
import com.example.backend.exception.RessourceIntrouvableException;
import com.example.backend.model.Activite;
import com.example.backend.model.DecisionValidation;
import com.example.backend.model.EtapeValidation;
import com.example.backend.model.ServiceDepartement;
import com.example.backend.model.Statut;
import com.example.backend.model.Utilisateur;
import com.example.backend.model.Validation;
import com.example.backend.repository.ActiviteRepository;
import com.example.backend.repository.EtapeValidationRepository;
import com.example.backend.repository.StatutRepository;
import com.example.backend.repository.ValidationRepository;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Soumission d'une activité et décisions des étapes de son circuit. */
@Service
@RequiredArgsConstructor
public class ValidationService {

	private final ActiviteRepository activiteRepository;

	private final ValidationRepository validationRepository;

	private final EtapeValidationRepository etapeRepository;

	private final StatutRepository statutRepository;

	private final CircuitService circuitService;

	private final PerimetreService perimetreService;

	private final NotificationService notificationService;

	@Transactional(readOnly = true)
	public boolean estDecideur(String matricule) {
		return etapeRepository.existsPourPoste(perimetreService.utilisateur(matricule).getPoste().getId());
	}

	/** Vide si l'utilisateur n'est décideur d'aucune étape. */
	@Transactional(readOnly = true)
	public List<ActiviteAValiderResponse> listerAValider(String matricule) {
		return demandes(matricule).stream().map(this::ligne).toList();
	}

	@Transactional(readOnly = true)
	public int compterAValider(String matricule) {
		return demandes(matricule).size();
	}

	@Transactional(readOnly = true)
	public List<ActiviteRejeteeResponse> listerRejetees(String matricule) {
		perimetreService.utilisateur(matricule);
		return validationRepository.findByStatusPourDemandeur(matricule, DecisionValidation.REJETEE, "REJETEE");
	}

	/** Soumet une activité ou la reprend à l'étape qui l'a rejetée. */
	@Transactional
	public void soumettre(Integer id, String matricule) {
		Activite activite = trouver(id);
		boolean repriseApresRejet = circuitService.estDemandeurDuRejet(activite, matricule);
		if (!activite.createur().getMatricule().equals(matricule) && !repriseApresRejet) {
			throw introuvable();
		}
		Utilisateur demandeur = perimetreService.utilisateur(matricule);
		if (repriseApresRejet) {
			EtapeValidation etapeRejetee = activite.getValidations().getLast().getEtape();
			EtapeValidation etapeReprise = circuitService.etapes(activite)
				.stream()
				.filter(etape -> etape.getId().equals(etapeRejetee.getId()))
				.findFirst()
				.orElseThrow(() -> new ConflitException(
						"L'étape de rejet n'est plus disponible dans le circuit de validation."));
			activite.setProcedure(circuitService.procedure(activite));
			activite.changerStatut(statut(CircuitService.EN_ATTENTE), demandeur, null);
			demander(activite, etapeReprise, demandeur, null);
			return;
		}
		if (!circuitService.estSoumissible(activite)) {
			throw new ConflitException("Cette activité a déjà été soumise, validée ou rejetée.");
		}
		List<EtapeValidation> etapes = circuitService.etapes(activite);
		if (etapes.isEmpty()) {
			throw new ConflitException("Aucun circuit de validation n'est configuré.");
		}
		boolean validationDirecte = circuitService.estValidationDirecte(activite);
		activite.setProcedure(circuitService.procedure(activite));
		if (validationDirecte) {
			valider(ajouterDemande(activite, etapes.getLast(), activite.createur()), activite.createur(), null);
			return;
		}
		activite.changerStatut(statut(CircuitService.EN_ATTENTE), activite.createur(), null);
		demander(activite, etapes.getFirst(), activite.createur(), null);
	}

	@Transactional
	public void decider(Integer id, DecisionRequest requete, String matricule) {
		// Le verrou sur l'activité empêche deux décideurs de se prononcer en même temps.
		Activite activite = trouver(id);
		Validation demande = circuitService.demandeEnCours(activite);
		if (demande == null || !demande.getId().equals(requete.idValidation())) {
			throw new ConflitException("Cette demande a déjà été traitée. Rechargez la page.");
		}
		if (circuitService.demandePour(activite, matricule) == null) {
			throw introuvable();
		}

		Utilisateur decideur = perimetreService.utilisateur(matricule);
		String commentaire = requete.commentaire() == null || requete.commentaire().isBlank() ? null
				: requete.commentaire().trim();
		switch (requete.decision()) {
			case VALIDEE -> valider(demande, decideur, commentaire);
			case REJETEE -> rejeter(demande, decideur, exigerMotif(commentaire));
			case RETOUR_MODIFICATION -> retourner(demande, decideur, exigerMotif(commentaire));
			case EN_ATTENTE_VALIDATION -> throw new DonneesInvalidesException("Cette décision n'est pas valide.");
		}
	}

	private void valider(Validation demande, Utilisateur decideur, String commentaire) {
		Activite activite = demande.getActivite();
		EtapeValidation suivante = circuitService.suivante(demande);
		cloturer(demande, DecisionValidation.VALIDEE, decideur, commentaire);
		if (suivante != null) {
			demander(activite, suivante, decideur, null);
			return;
		}
		activite.changerStatut(statut(CircuitService.VALIDEE), decideur, commentaire);
		notificationService.notifier(autresParticipants(activite, decideur), activite,
				"Activité validée : " + activite.getCode(),
				"L'activité « %s » a été validée définitivement par %s.".formatted(activite.getDesignation(),
						decideur.nomComplet()) + suffixe("Commentaire", commentaire));
	}

	private void rejeter(Validation demande, Utilisateur decideur, String motif) {
		if (circuitService.estRetournee(demande)) {
			throw new ConflitException("Une activité retournée pour modification ne peut pas être rejetée.");
		}
		Activite activite = demande.getActivite();
		cloturer(demande, DecisionValidation.REJETEE, decideur, motif);
		activite.changerStatut(statut(CircuitService.REJETEE), decideur, motif);
		notificationService.notifier(autresParticipants(activite, decideur), activite,
				"Activité rejetée : " + activite.getCode(),
				"L'activité « %s » a été rejetée par %s à l'étape « %s ».".formatted(activite.getDesignation(),
						decideur.nomComplet(), demande.getEtape().getDesignation()) + suffixe("Motif", motif));
	}

	/** Renvoie à l'étape précédente, ou au créateur depuis la première : l'activité redevient un brouillon. */
	private void retourner(Validation demande, Utilisateur decideur, String motif) {
		if (!demande.getEtape().isRetour()) {
			throw new ConflitException("Cette étape ne permet pas le retour pour modification.");
		}
		Activite activite = demande.getActivite();
		EtapeValidation precedente = circuitService.precedente(demande);
		cloturer(demande, DecisionValidation.RETOUR_MODIFICATION, decideur, motif);
		if (precedente != null) {
			demander(activite, precedente, decideur, motif);
			return;
		}
		activite.changerStatut(statut(CircuitService.BROUILLON), decideur, motif);
		if (decideur.getId().equals(activite.createur().getId())) {
			return;
		}
		notificationService.notifier(Set.of(activite.createur()), activite,
				"Activité à modifier : " + activite.getCode(),
				"L'activité « %s » vous est retournée par %s pour modification.".formatted(activite.getDesignation(),
						decideur.nomComplet()) + suffixe("Motif", motif));
	}

	private void cloturer(Validation demande, DecisionValidation decision, Utilisateur decideur, String commentaire) {
		demande.setDecision(decision);
		demande.setDecideur(decideur);
		demande.setDateDecision(LocalDateTime.now());
		demande.setCommentaire(commentaire);
	}

	/** Place l'activité à cette étape et prévient ses décideurs ; le motif est celui d'un retour. */
	private void demander(Activite activite, EtapeValidation etape, Utilisateur demandeur, String motifRetour) {
		List<Utilisateur> decideurs = circuitService.decideurs(etape, activite);
		if (decideurs.isEmpty()) {
			throw new ConflitException(
					"Personne ne peut décider de l'étape « %s » pour ce service. Contactez l'administrateur."
						.formatted(etape.getDesignation()));
		}
		ajouterDemande(activite, etape, demandeur);

		String message = motifRetour == null
				? "L'activité « %s » est soumise par %s et attend votre décision à l'étape « %s »."
				: "L'activité « %s » est retournée par %s pour modification à l'étape « %s ».";
		notificationService.notifier(new LinkedHashSet<>(decideurs), activite,
				(motifRetour == null ? "Activité à valider : " : "Activité à modifier : ") + activite.getCode(),
				message.formatted(activite.getDesignation(), demandeur.nomComplet(), etape.getDesignation())
						+ suffixe("Motif", motifRetour));
	}

	private Validation ajouterDemande(Activite activite, EtapeValidation etape, Utilisateur demandeur) {
		Validation demande = new Validation();
		demande.setActivite(activite);
		demande.setEtape(etape);
		demande.setDemandeur(demandeur);
		activite.getValidations().add(demande);
		return demande;
	}

	/** Créateur, demandeurs et décideurs de toutes les étapes franchies. */
	private Set<Utilisateur> autresParticipants(Activite activite, Utilisateur decideur) {
		Set<Utilisateur> participants = new LinkedHashSet<>();
		participants.add(activite.createur());
		activite.getValidations().forEach(validation -> {
			participants.add(validation.getDemandeur());
			if (validation.getDecideur() != null) {
				participants.add(validation.getDecideur());
			}
		});
		participants.removeIf(participant -> participant.getId().equals(decideur.getId()));
		return participants;
	}

	private List<Validation> demandes(String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		return validationRepository.findPourPoste(DecisionValidation.EN_ATTENTE_VALIDATION,
				utilisateur.getPoste().getId(),
				perimetreService.servicesAutorises(utilisateur).stream().map(ServiceDepartement::getId).toList());
	}

	private ActiviteAValiderResponse ligne(Validation demande) {
		Activite activite = demande.getActivite();
		return new ActiviteAValiderResponse(activite.getId(), activite.getCode(), activite.getReference(),
				activite.getDesignation(), activite.getType() == null ? null : activite.getType().getDesignation(),
				activite.getService().getNom(),
				activite.getPriorite() == null ? null : PrioriteResponse.depuis(activite.getPriorite()),
				demande.getDemandeur().nomComplet(), demande.getDateDemande(), circuitService.estRetournee(demande),
				circuitService.motifRetour(demande), circuitService.position(activite),
				circuitService.droitsDecideur(demande));
	}

	private Activite trouver(Integer id) {
		return activiteRepository.findByIdPourModification(id)
			.filter(Activite::estPrincipale)
			.orElseThrow(this::introuvable);
	}

	private RessourceIntrouvableException introuvable() {
		return new RessourceIntrouvableException("Cette activité n'existe pas.");
	}

	private Statut statut(String code) {
		return statutRepository.findByCode(code)
			.orElseThrow(() -> new IllegalStateException("Statut absent de la base : " + code));
	}

	private String exigerMotif(String commentaire) {
		if (commentaire == null) {
			throw new DonneesInvalidesException("Le motif est obligatoire.");
		}
		return commentaire;
	}

	private String suffixe(String libelle, String texte) {
		return texte == null ? "" : "\n" + libelle + " : " + texte;
	}

}
