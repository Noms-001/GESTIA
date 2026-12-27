package com.example.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.backend.dto.ActiviteAValiderResponse;
import com.example.backend.dto.ActiviteRequest;
import com.example.backend.dto.ActiviteResponse;
import com.example.backend.dto.ActiviteResumeResponse;
import com.example.backend.dto.DecisionRequest;
import com.example.backend.dto.DemandeResponse;
import com.example.backend.dto.EtapesCircuit;
import com.example.backend.dto.NotificationsResponse;
import com.example.backend.exception.ConflitException;
import com.example.backend.exception.DonneesInvalidesException;
import com.example.backend.exception.RessourceIntrouvableException;
import com.example.backend.model.DecisionValidation;
import jakarta.persistence.EntityManager;
import java.time.Year;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/** Circuit de trois étapes ; les deux premières permettent le retour. Aucun email ne part : tout est annulé. */
@SpringBootTest
@Transactional
class ValidationServiceTests {

	private static final String CREATEUR = "T-CREATEUR";

	private static final String NIVEAU_1 = "T-NIVEAU-1";

	private static final String AUTRE_SERVICE = "T-AUTRE-SERVICE";

	private static final String NIVEAU_2 = "T-NIVEAU-2";

	private static final String NIVEAU_3 = "T-NIVEAU-3";

	@Autowired
	private ValidationService validationService;

	@Autowired
	private ActiviteService activiteService;

	@Autowired
	private NotificationService notificationService;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private EntityManager entityManager;

	private Integer type;

	private Integer serviceA;

	@BeforeEach
	void preparer() {
		Integer departement = inserer("INSERT INTO departement (code, nom) VALUES ('TDEP', 'Test')");
		serviceA = inserer("INSERT INTO service (nom, id_departement) VALUES ('A', ?)", departement);
		Integer serviceB = inserer("INSERT INTO service (nom, id_departement) VALUES ('B', ?)", departement);
		type = inserer("INSERT INTO type_activite (designation) VALUES ('Test')");

		jdbc.update("UPDATE \"procedure\" SET actif = FALSE");
		Integer procedure = jdbc.queryForObject(
				"INSERT INTO \"procedure\" (designation) VALUES ('Test') RETURNING id_procedure", Integer.class);
		utilisateur(CREATEUR, poste("Createur"), departement, serviceA);
		Integer poste1 = etape(procedure, 1, true);
		utilisateur(NIVEAU_1, poste1, departement, serviceA);
		utilisateur(AUTRE_SERVICE, poste1, departement, serviceB);
		utilisateur(NIVEAU_2, etape(procedure, 2, true), departement, null);
		utilisateur(NIVEAU_3, etape(procedure, 3, false), null, null);
	}

	@Test
	void parcourtToutLeCircuit() {
		Integer id = creer(CREATEUR);
		assertThat(brouillon(id).etapes()).isEqualTo(new EtapesCircuit(null, null, "Étape 1"));

		validationService.soumettre(id, CREATEUR);
		assertThat(consulter(id, CREATEUR).statut().code()).isEqualTo("EN_ATTENTE_VALIDATION");
		assertThat(brouillon(id).soumissible()).isFalse();
		assertThat(aValider(NIVEAU_1).getFirst().etapes()).isEqualTo(new EtapesCircuit("Création", "Étape 1", "Étape 2"));
		assertThat(aValider(NIVEAU_2)).isEmpty();
		assertThatThrownBy(() -> validationService.soumettre(id, CREATEUR)).isInstanceOf(ConflitException.class);

		decider(id, NIVEAU_1, DecisionValidation.VALIDEE, null);
		assertThat(aValider(NIVEAU_1)).isEmpty();
		assertThat(consulter(id, CREATEUR).statut().code()).isEqualTo("EN_ATTENTE_VALIDATION");
		decider(id, NIVEAU_2, DecisionValidation.VALIDEE, null);
		assertThat(aValider(NIVEAU_3).getFirst().etapes())
			.isEqualTo(new EtapesCircuit("Étape 2", "Étape 3", "Validation finale"));
		decider(id, NIVEAU_3, DecisionValidation.VALIDEE, "Bon travail");

		ActiviteResponse validee = consulter(id, CREATEUR);
		assertThat(validee.statut().code()).isEqualTo("VALIDEE");
		assertThat(validee.modifiable()).isFalse();
		assertThat(validee.validations()).hasSize(3);
		assertThat(activiteService.listerBrouillons(CREATEUR)).isEmpty();
		for (String participant : List.of(CREATEUR, NIVEAU_1, NIVEAU_2)) {
			assertThat(notifications(participant).getFirst().titre()).startsWith("Activité validée");
		}
		assertThat(notifications(NIVEAU_3)).singleElement()
			.satisfies(notification -> assertThat(notification.titre()).startsWith("Activité à valider"));
		assertThat(notifications(AUTRE_SERVICE)).isEmpty();
	}

	@Test
	void reserveLaDecisionAuxDecideursDeLEtapeEtDuPerimetre() {
		Integer id = soumise();
		Integer demande = consulter(id, NIVEAU_1).demande().idValidation();

		assertThat(consulter(id, CREATEUR).demande()).isNull();
		assertThat(aValider(CREATEUR)).isEmpty();
		assertThat(aValider(AUTRE_SERVICE)).isEmpty();
		assertThat(validationService.estDecideur(CREATEUR)).isFalse();
		assertThat(validationService.estDecideur(NIVEAU_1)).isTrue();
		for (String intrus : List.of(CREATEUR, AUTRE_SERVICE, NIVEAU_2)) {
			assertThatThrownBy(() -> validationService.decider(id,
					new DecisionRequest(demande, DecisionValidation.VALIDEE, null), intrus))
				.isInstanceOf(RessourceIntrouvableException.class);
		}
		assertThatThrownBy(() -> validationService.soumettre(creer(CREATEUR), NIVEAU_1))
			.isInstanceOf(RessourceIntrouvableException.class);

		decider(id, NIVEAU_1, DecisionValidation.VALIDEE, null);
		// La demande affichée a déjà été traitée.
		assertThatThrownBy(() -> validationService.decider(id,
				new DecisionRequest(demande, DecisionValidation.VALIDEE, null), NIVEAU_1))
			.isInstanceOf(ConflitException.class);
	}

	@Test
	void retourneALEtapePrecedenteSansPouvoirEtreRejetee() {
		Integer id = soumise();
		decider(id, NIVEAU_1, DecisionValidation.VALIDEE, null);
		assertThatThrownBy(() -> decider(id, NIVEAU_2, DecisionValidation.RETOUR_MODIFICATION, " "))
			.isInstanceOf(DonneesInvalidesException.class);
		decider(id, NIVEAU_2, DecisionValidation.RETOUR_MODIFICATION, "À préciser");

		ActiviteAValiderResponse retournee = aValider(NIVEAU_1).getFirst();
		assertThat(retournee.retournee()).isTrue();
		assertThat(retournee.commentaire()).isEqualTo("À préciser");
		assertThat(retournee.demande().peutRejeter()).isFalse();
		assertThatThrownBy(() -> decider(id, NIVEAU_1, DecisionValidation.REJETEE, "Non"))
			.isInstanceOf(ConflitException.class);

		// Soumise à nouveau à l'étape 2, elle peut y être rejetée.
		decider(id, NIVEAU_1, DecisionValidation.VALIDEE, null);
		assertThat(aValider(NIVEAU_2).getFirst().demande().peutRejeter()).isTrue();
	}

	@Test
	void retourneAuCreateurDepuisLaPremiereEtape() {
		Integer id = soumise();
		decider(id, NIVEAU_1, DecisionValidation.RETOUR_MODIFICATION, "Incomplet");

		ActiviteResumeResponse brouillon = brouillon(id);
		assertThat(brouillon.codeStatut()).isEqualTo("BROUILLON");
		assertThat(brouillon.motif()).isEqualTo("Incomplet");
		assertThat(brouillon.etapes()).isEqualTo(new EtapesCircuit("Étape 1", null, "Étape 1"));
		assertThat(notifications(CREATEUR).getFirst().titre()).startsWith("Activité à modifier");

		validationService.soumettre(id, CREATEUR);
		assertThat(aValider(NIVEAU_1).getFirst().demande().peutRejeter()).isTrue();
	}

	@Test
	void refuseLeRetourSiLEtapeNeLePermetPas() {
		Integer id = soumise();
		decider(id, NIVEAU_1, DecisionValidation.VALIDEE, null);
		decider(id, NIVEAU_2, DecisionValidation.VALIDEE, null);
		assertThat(aValider(NIVEAU_3).getFirst().demande().peutRetourner()).isFalse();
		assertThatThrownBy(() -> decider(id, NIVEAU_3, DecisionValidation.RETOUR_MODIFICATION, "Non"))
			.isInstanceOf(ConflitException.class);
	}

	@Test
	void rejetteEtPrevientLesParticipants() {
		Integer id = soumise();
		decider(id, NIVEAU_1, DecisionValidation.VALIDEE, null);
		assertThatThrownBy(() -> decider(id, NIVEAU_2, DecisionValidation.REJETEE, null))
			.isInstanceOf(DonneesInvalidesException.class);
		decider(id, NIVEAU_2, DecisionValidation.REJETEE, "Hors budget");

		assertThat(brouillon(id).codeStatut()).isEqualTo("REJETEE");
		assertThat(brouillon(id).soumissible()).isFalse();
		assertThat(brouillon(id).modifiable()).isFalse();
		assertThat(brouillon(id).motif()).isEqualTo("Hors budget");
		assertThat(brouillon(id).etapes()).isEqualTo(new EtapesCircuit("Étape 2", null, null));
		assertThat(consulter(id, CREATEUR).modifiable()).isFalse();
		assertThat(consulter(id, CREATEUR).supprimable()).isFalse();
		assertThat(consulter(id, NIVEAU_1).modifiable()).isTrue();
		assertThat(consulter(id, NIVEAU_1).supprimable()).isTrue();
		assertThatThrownBy(() -> validationService.soumettre(id, CREATEUR)).isInstanceOf(ConflitException.class);
		assertThatThrownBy(() -> activiteService.modifier(id, requete("Interdit"), CREATEUR))
			.isInstanceOf(RessourceIntrouvableException.class);
		Integer priorite = consulter(id, CREATEUR).priorite().id();
		assertThatThrownBy(() -> activiteService.changerPriorite(id, priorite, CREATEUR))
			.isInstanceOf(ConflitException.class);
		for (String participant : List.of(CREATEUR, NIVEAU_1)) {
			assertThat(notifications(participant).getFirst().message()).contains("Hors budget");
		}
		assertThat(notifications(NIVEAU_2)).singleElement()
			.satisfies(notification -> assertThat(notification.titre()).startsWith("Activité à valider"));
		assertThat(notifications(NIVEAU_3)).isEmpty();
		assertThat(consulter(id, NIVEAU_1).modifiable()).isTrue();

		activiteService.supprimer(id, NIVEAU_1);
		entityManager.flush();
	}

	@Test
	void leDemandeurDuRejetPeutCorrigerResoumettreOuSupprimer() {
		Integer id = soumise();
		decider(id, NIVEAU_1, DecisionValidation.VALIDEE, null);
		decider(id, NIVEAU_2, DecisionValidation.REJETEE, "À corriger");

		assertThat(validationService.listerRejetees(NIVEAU_1)).hasSize(1);
		assertThat(validationService.listerRejetees(CREATEUR)).isEmpty();
		assertThat(activiteService.modifier(id, requete("Corrigée"), NIVEAU_1).designation()).isEqualTo("Corrigée");
		assertThatThrownBy(() -> validationService.soumettre(id, CREATEUR))
			.isInstanceOf(RessourceIntrouvableException.class);

		validationService.soumettre(id, NIVEAU_1);
		assertThat(aValider(NIVEAU_2)).hasSize(1);
		assertThat(aValider(NIVEAU_2).getFirst().demandeur()).isEqualTo("Prenom Nom");
		assertThat(validationService.listerRejetees(NIVEAU_1)).isEmpty();

		decider(id, NIVEAU_2, DecisionValidation.REJETEE, "Encore à corriger");
		activiteService.supprimer(id, NIVEAU_1);
		entityManager.flush();
	}

	@Test
	void soumetApresLEtapeDuCreateurDecideur() {
		Integer id = creer(NIVEAU_1);
		validationService.soumettre(id, NIVEAU_1);
		assertThat(aValider(NIVEAU_2).getFirst().etapes()).isEqualTo(new EtapesCircuit("Création", "Étape 2", "Étape 3"));
		// L'étape 1 n'a pas eu lieu : le retour revient au créateur.
		decider(id, NIVEAU_2, DecisionValidation.RETOUR_MODIFICATION, "Incomplet");
		assertThat(consulter(id, NIVEAU_1).statut().code()).isEqualTo("BROUILLON");
	}

	@Test
	void valideDirectementLeBrouillonDuDecideurFinal() {
		Integer id = creer(NIVEAU_3);
		ActiviteResponse brouillon = consulter(id, NIVEAU_3);
		assertThat(brouillon.validationDirecte()).isTrue();
		assertThat(brouillon.etapes().suivante()).isEqualTo("Validation finale");
		assertThat(consulter(creer(CREATEUR), CREATEUR).validationDirecte()).isFalse();

		validationService.soumettre(id, NIVEAU_3);
		ActiviteResponse validee = consulter(id, NIVEAU_3);
		assertThat(validee.statut().code()).isEqualTo("VALIDEE");
		assertThat(validee.validations()).singleElement()
			.satisfies(validation -> assertThat(validation.decision()).isEqualTo(DecisionValidation.VALIDEE));
		assertThat(aValider(NIVEAU_3)).isEmpty();
	}

	@Test
	void seulUnDecideurPeutRetournerUneActivite() {
		Integer id = soumise();
		decider(id, NIVEAU_1, DecisionValidation.VALIDEE, null);
		assertThat(brouillon(id).demande()).isNull();
		Integer demandeNiveau2 = consulter(id, NIVEAU_2).demande().idValidation();
		assertThatThrownBy(() -> validationService.decider(id,
				new DecisionRequest(demandeNiveau2, DecisionValidation.RETOUR_MODIFICATION, "Oubli"), CREATEUR))
			.isInstanceOf(RessourceIntrouvableException.class);
		assertThat(brouillon(id).demande()).isNull();
		assertThat(aValider(NIVEAU_2)).hasSize(1);

		decider(id, NIVEAU_2, DecisionValidation.RETOUR_MODIFICATION, "Oubli");
		assertThat(aValider(NIVEAU_2)).isEmpty();
		assertThat(aValider(NIVEAU_1).getFirst().commentaire()).isEqualTo("Oubli");
	}

	@Test
	void limiteLeDecideurASonDepartement() {
		Integer autre = inserer("INSERT INTO departement (code, nom) VALUES ('TDE2', 'Autre')");
		Integer poste2 = jdbc.queryForObject("SELECT id_poste FROM utilisateur WHERE matricule = ?", Integer.class,
				NIVEAU_2);
		utilisateur("T-AUTRE-DEP", poste2, autre, null);
		Integer id = soumise();
		decider(id, NIVEAU_1, DecisionValidation.VALIDEE, null);
		assertThat(aValider(NIVEAU_2)).hasSize(1);
		assertThat(aValider("T-AUTRE-DEP")).isEmpty();
		assertThatThrownBy(() -> activiteService.consulter(id, "T-AUTRE-DEP"))
			.isInstanceOf(RessourceIntrouvableException.class);
	}

	@Test
	void seulLeDecideurDeLEtapeEnCoursPeutModifierUneActiviteSoumise() {
		Integer id = soumise();
		assertThat(consulter(id, CREATEUR).modifiable()).isFalse();
		assertThat(consulter(id, CREATEUR).supprimable()).isFalse();
		assertThat(consulter(id, NIVEAU_1).modifiable()).isTrue();
		assertThat(consulter(id, NIVEAU_1).supprimable()).isFalse();
		assertThatThrownBy(() -> activiteService.supprimer(id, CREATEUR)).isInstanceOf(ConflitException.class);
		assertThatThrownBy(() -> activiteService.modifier(id, requete("Interdit"), CREATEUR))
			.isInstanceOf(ConflitException.class);
		Integer priorite = consulter(id, CREATEUR).priorite().id();
		assertThatThrownBy(() -> activiteService.changerPriorite(id, priorite, CREATEUR))
			.isInstanceOf(ConflitException.class);
		assertThat(activiteService.modifier(id, requete("Corrigée"), NIVEAU_1).designation()).isEqualTo("Corrigée");
		assertThatThrownBy(() -> activiteService.supprimer(id, NIVEAU_1)).isInstanceOf(ConflitException.class);

		decider(id, NIVEAU_1, DecisionValidation.VALIDEE, null);
		assertThat(consulter(id, NIVEAU_1).modifiable()).isFalse();
		assertThat(consulter(id, NIVEAU_2).modifiable()).isTrue();
		assertThatThrownBy(() -> activiteService.modifier(id, requete("Interdit"), NIVEAU_1))
			.isInstanceOf(ConflitException.class);
		assertThatThrownBy(() -> activiteService.changerPriorite(id, priorite, NIVEAU_1))
			.isInstanceOf(ConflitException.class);
		Integer prioriteCritique = jdbc.queryForObject("SELECT id_priorite FROM priorite WHERE code = 'CRITIQUE'",
				Integer.class);
		activiteService.changerPriorite(id, prioriteCritique, NIVEAU_2);
		assertThat(consulter(id, NIVEAU_2).priorite().id()).isEqualTo(prioriteCritique);
		assertThat(activiteService.modifier(id, requete("Étape 2"), NIVEAU_2).designation()).isEqualTo("Étape 2");
	}

	@Test
	void signaleUneEtapeSansDecideur() {
		Integer id = creer(CREATEUR);
		jdbc.update("UPDATE utilisateur SET actif = FALSE WHERE matricule = ?", NIVEAU_1);
		entityManager.clear();
		assertThatThrownBy(() -> validationService.soumettre(id, CREATEUR)).isInstanceOf(ConflitException.class)
			.hasMessageContaining("Étape 1");
	}

	@Test
	void sauteUneEtapeFacultativeSansDecideur() {
		jdbc.update("UPDATE etape_validation SET obligatoire = FALSE WHERE designation = 'Étape 1'");
		jdbc.update("UPDATE utilisateur SET actif = FALSE WHERE matricule = ?", NIVEAU_1);
		validationService.soumettre(creer(CREATEUR), CREATEUR);
		assertThat(aValider(NIVEAU_2)).hasSize(1);
	}

	@Test
	void marqueLesNotificationsCommeLues() {
		soumise();
		assertThat(notificationService.compterNonLues(NIVEAU_1)).isEqualTo(1);
		Integer id = notifications(NIVEAU_1).getFirst().id();
		notificationService.marquerLues(CREATEUR, id);
		assertThat(notificationService.compterNonLues(NIVEAU_1)).isEqualTo(1);
		notificationService.marquerLues(NIVEAU_1, id);
		assertThat(notificationService.compterNonLues(NIVEAU_1)).isZero();
		notificationService.marquerLues(NIVEAU_1, null);
	}

	private Integer soumise() {
		Integer id = creer(CREATEUR);
		validationService.soumettre(id, CREATEUR);
		return id;
	}

	private void decider(Integer id, String matricule, DecisionValidation decision, String commentaire) {
		validationService.decider(id,
				new DecisionRequest(consulter(id, matricule).demande().idValidation(), decision, commentaire),
				matricule);
	}

	private ActiviteResponse consulter(Integer id, String matricule) {
		recharger();
		return activiteService.consulter(id, matricule);
	}

	private List<ActiviteAValiderResponse> aValider(String matricule) {
		recharger();
		return validationService.listerAValider(matricule);
	}

	private List<NotificationsResponse.Element> notifications(String matricule) {
		recharger();
		return notificationService.lister(matricule);
	}

	private ActiviteResumeResponse brouillon(Integer id) {
		recharger();
		return activiteService.listerBrouillons(CREATEUR)
			.stream()
			.filter(activite -> activite.id().equals(id))
			.findFirst()
			.orElseThrow();
	}

	/** Relit la base, comme le ferait une nouvelle requête. */
	private void recharger() {
		entityManager.flush();
		entityManager.clear();
	}

	private Integer creer(String matricule) {
		Integer id = activiteService.creer(requete("Activité"), matricule).id();
		recharger();
		return id;
	}

	private ActiviteRequest requete(String designation) {
		Integer normale = jdbc.queryForObject("SELECT id_priorite FROM priorite WHERE code = 'NORMALE'",
				Integer.class);
		return new ActiviteRequest(false, Year.now().getValue(), serviceA, null, designation, type, null, normale,
				List.of(), List.of(), List.of());
	}

	/** Crée l'étape et retourne le poste qui en décide. */
	private Integer etape(Integer procedure, int niveau, boolean retour) {
		Integer poste = poste("Décideur " + niveau);
		Integer etape = inserer(
				"INSERT INTO etape_validation (designation, niveau, retour, id_procedure) VALUES (?, ?, ?, ?)",
				"Étape " + niveau, niveau, retour, procedure);
		jdbc.update("INSERT INTO etape_validation_decideur VALUES (?, ?)", etape, poste);
		return poste;
	}

	private Integer poste(String nom) {
		return inserer("INSERT INTO poste (nom) VALUES (?)", nom);
	}

	private void utilisateur(String matricule, Integer poste, Integer departement, Integer service) {
		inserer("""
				INSERT INTO utilisateur (matricule, nom, prenom, email, id_poste, id_departement, id_service)
				VALUES (?, 'Nom', 'Prenom', ?, ?, ?, ?)""", matricule, matricule.toLowerCase() + "@example.com", poste,
				departement, service);
	}

	private Integer inserer(String requete, Object... parametres) {
		String table = requete.trim().split("\\s+")[2];
		return jdbc.queryForObject(requete + " RETURNING id_" + table, Integer.class, parametres);
	}

}
