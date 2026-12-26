package com.example.backend.service;

import com.example.backend.dto.DemandeResponse;
import com.example.backend.dto.EtapesCircuit;
import com.example.backend.model.Activite;
import com.example.backend.model.DecisionValidation;
import com.example.backend.model.EtapeValidation;
import com.example.backend.model.ProcedureValidation;
import com.example.backend.model.ServiceDepartement;
import com.example.backend.model.Utilisateur;
import com.example.backend.model.Validation;
import com.example.backend.repository.ProcedureValidationRepository;
import com.example.backend.repository.UtilisateurRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Lecture du circuit de validation : étapes d'une activité, demande en cours et décideurs. */
@Service
@RequiredArgsConstructor
public class CircuitService {

	public static final String BROUILLON = "BROUILLON";

	public static final String EN_ATTENTE = "EN_ATTENTE_VALIDATION";

	public static final String VALIDEE = "VALIDEE";

	public static final String REJETEE = "REJETEE";

	private final ProcedureValidationRepository procedureRepository;

	private final UtilisateurRepository utilisateurRepository;

	/** Procédure déjà suivie, sinon la première procédure active. Nulle si aucune n'existe. */
	public ProcedureValidation procedure(Activite activite) {
		ProcedureValidation actuelle = activite.getProcedure();
		return actuelle != null && actuelle.isActif() ? actuelle
				: procedureRepository.findFirstByActifTrueOrderById().orElse(null);
	}

	/**
	 * Étapes que l'activité doit franchir. Un créateur lui-même décideur commence après son
	 * étape ; s'il décide de la dernière, il ne reste qu'elle (voir estValidationDirecte).
	 */
	public List<EtapeValidation> etapes(Activite activite) {
		ProcedureValidation procedure = procedure(activite);
		if (procedure == null) {
			return List.of();
		}
		List<EtapeValidation> etapes = procedure.getEtapes()
			.stream()
			.filter(EtapeValidation::isActif)
			.filter(etape -> etape.isObligatoire() || !decideurs(etape, activite).isEmpty())
			.toList();
		Integer posteCreateur = activite.createur().getPoste().getId();
		int niveauCreateur = etapes.stream()
			.filter(etape -> estDecideePar(etape, posteCreateur))
			.mapToInt(EtapeValidation::getNiveau)
			.max()
			.orElse(0);
		List<EtapeValidation> suivantes = etapes.stream()
			.filter(etape -> etape.getNiveau() > niveauCreateur)
			.toList();
		return suivantes.isEmpty() && !etapes.isEmpty() ? List.of(etapes.getLast()) : suivantes;
	}

	/** Étape à laquelle renvoyer l'activité ; nulle si elle revient à son créateur. */
	public EtapeValidation precedente(Validation validation) {
		return etapes(validation.getActivite()).stream()
			.filter(etape -> etape.getNiveau() < validation.getEtape().getNiveau())
			.reduce((premiere, derniere) -> derniere)
			.orElse(null);
	}

	/** Nulle à l'étape finale. */
	public EtapeValidation suivante(Validation validation) {
		return etapes(validation.getActivite()).stream()
			.filter(etape -> etape.getNiveau() > validation.getEtape().getNiveau())
			.findFirst()
			.orElse(null);
	}

	public EtapesCircuit position(Activite activite) {
		Validation demande = demandeEnCours(activite);
		if (demande != null) {
			EtapeValidation precedente = precedente(demande);
			EtapeValidation suivante = suivante(demande);
			return new EtapesCircuit(precedente == null ? "Création" : precedente.getDesignation(),
					demande.getEtape().getDesignation(),
					suivante == null ? "Validation finale" : suivante.getDesignation());
		}
		if (estRejetee(activite) && !activite.getValidations().isEmpty()) {
			return new EtapesCircuit(activite.getValidations().getLast().getEtape().getDesignation(), null, null);
		}
		List<EtapeValidation> etapes = estSoumissible(activite) ? etapes(activite) : List.of();
		if (etapes.isEmpty()) {
			return new EtapesCircuit(null, null, null);
		}
		// Après un retour, l'étape précédente est celle qui l'a décidé.
		return new EtapesCircuit(activite.getValidations().isEmpty() ? null
				: activite.getValidations().getLast().getEtape().getDesignation(), null,
				estValidationDirecte(activite) ? "Validation finale" : etapes.getFirst().getDesignation());
	}

	public Validation demandeEnCours(Activite activite) {
		return activite.getValidations()
			.stream()
			.filter(validation -> validation.getDecision() == DecisionValidation.EN_ATTENTE_VALIDATION)
			.findFirst()
			.orElse(null);
	}

	/** Vrai si la demande vient d'un retour de l'étape suivante, et non d'une soumission. */
	public boolean estRetournee(Validation demande) {
		return precedant(demande) != null;
	}

	/** Motif du retour qui a créé cette demande, nul pour une soumission. */
	public String motifRetour(Validation demande) {
		Validation retour = precedant(demande);
		return retour == null ? null : retour.getCommentaire();
	}

	/** Motif du rejet, ou du dernier retour tant que l'activité n'est pas soumise à nouveau. */
	public String motif(Activite activite) {
		return (estSoumissible(activite) || estRejetee(activite)) && !activite.getValidations().isEmpty()
				? activite.getValidations().getLast().getCommentaire() : null;
	}

	public boolean estSoumissible(Activite activite) {
		return BROUILLON.equals(activite.statutActuel().getCode());
	}

	/** Le créateur est décideur final : il valide lui-même son brouillon, sans le soumettre. */
	public boolean estValidationDirecte(Activite activite) {
		if (!estSoumissible(activite)) {
			return false;
		}
		List<EtapeValidation> etapes = etapes(activite);
		return !etapes.isEmpty() && decideurs(etapes.getLast(), activite).stream()
			.anyMatch(decideur -> decideur.getId().equals(activite.createur().getId()));
	}

	/** Une activité rejetée peut être reprise par le demandeur de l'étape rejetée. */
	public boolean estRejetee(Activite activite) {
		return REJETEE.equals(activite.statutActuel().getCode());
	}

	public List<Utilisateur> decideurs(EtapeValidation etape, Activite activite) {
		ServiceDepartement service = activite.getService();
		return utilisateurRepository.findDecideurs(etape.getId(), service.getId(), service.getDepartement().getId());
	}

	/** Demande en cours si l'utilisateur en est décideur, nulle sinon. */
	public Validation demandePour(Activite activite, String matricule) {
		Validation demande = demandeEnCours(activite);
		return demande != null && decideurs(demande.getEtape(), activite).stream()
			.anyMatch(decideur -> decideur.getMatricule().equals(matricule)) ? demande : null;
	}

	public DemandeResponse droitsDecideur(Validation demande) {
		return new DemandeResponse(demande.getId(), true, !estRetournee(demande), demande.getEtape().isRetour());
	}

	/** Décisions ouvertes à l'utilisateur sur la demande en cours, nulles s'il n'en a aucune. */
	public DemandeResponse droits(Activite activite, String matricule) {
		Validation demande = demandePour(activite, matricule);
		return demande == null ? null : droitsDecideur(demande);
	}

	/** L'utilisateur a soumis l'activité ou s'est prononcé sur elle. */
	public boolean aParticipe(Activite activite, String matricule) {
		return activite.getValidations()
			.stream()
			.anyMatch(validation -> validation.getDemandeur().getMatricule().equals(matricule)
					|| validation.getDecideur() != null
							&& validation.getDecideur().getMatricule().equals(matricule));
	}

	/** L'utilisateur qui a soumis la dernière étape rejetée peut corriger et soumettre à nouveau. */
	public boolean estDemandeurDuRejet(Activite activite, String matricule) {
		return estRejetee(activite) && !activite.getValidations().isEmpty()
				&& activite.getValidations().getLast().getDecision() == DecisionValidation.REJETEE
				&& activite.getValidations().getLast().getDemandeur().getMatricule().equals(matricule);
	}

	private boolean estDecideePar(EtapeValidation etape, Integer idPoste) {
		return etape.getDecideurs().stream().anyMatch(poste -> poste.getId().equals(idPoste));
	}

	/** Retour décidé juste avant, à un niveau supérieur ; après un retour au créateur, c'est une soumission. */
	private Validation precedant(Validation demande) {
		List<Validation> validations = demande.getActivite().getValidations();
		int rang = validations.indexOf(demande);
		if (rang < 1) {
			return null;
		}
		Validation precedente = validations.get(rang - 1);
		return precedente.getDecision() == DecisionValidation.RETOUR_MODIFICATION
				&& precedente.getEtape().getNiveau() > demande.getEtape().getNiveau() ? precedente : null;
	}

}
