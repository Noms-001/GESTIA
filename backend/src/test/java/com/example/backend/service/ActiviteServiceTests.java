package com.example.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.backend.dto.ActiviteRequest;
import com.example.backend.dto.ActiviteRequest.Resultat;
import com.example.backend.dto.ActiviteRequest.SousActivite;
import com.example.backend.dto.ActiviteResponse;
import com.example.backend.dto.ActiviteSuiviResponse;
import com.example.backend.dto.AjouterLivrablesRequest;
import com.example.backend.dto.AjouterParticipantsRequest;
import com.example.backend.dto.AffecterSousActivitesRequest;
import com.example.backend.dto.ConfirmerAffectationRequest;
import com.example.backend.dto.CreationObjectifRequest;
import com.example.backend.dto.FiltreActivites;
import com.example.backend.dto.ListeActivitesResponse;
import com.example.backend.dto.MettreAJourAvancementRequest;
import com.example.backend.dto.ModifierResponsablesRequest;
import com.example.backend.dto.ObjectifResponse;
import com.example.backend.dto.PlanActionAffectationRequest;
import com.example.backend.dto.PlanActionAffectationResponse;
import com.example.backend.dto.PlanActionListeResponse;
import com.example.backend.dto.PlanActionOption;
import com.example.backend.dto.PlanActionRequest;
import com.example.backend.dto.SignalementActiviteLieeResponse;
import com.example.backend.dto.SignalementOption;
import com.example.backend.dto.SignalementRequest;
import com.example.backend.dto.SuiviResponse;
import com.example.backend.exception.ConflitException;
import com.example.backend.exception.DonneesInvalidesException;
import com.example.backend.exception.RessourceIntrouvableException;
import com.example.backend.model.TypeIndicateur;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/** Utilise la base configurée ; chaque test est annulé à la fin. */
@SpringBootTest
@Transactional
class ActiviteServiceTests {

	private static final int ANNEE = Year.now().getValue();

	/** Rattaché au service A. */
	private static final String AVEC_SERVICE = "T-AVEC-SERVICE";

	/** Rattaché au département seulement. */
	private static final String SANS_SERVICE = "T-SANS-SERVICE";

	@Autowired
	private ActiviteService activiteService;

	@Autowired
	private AffectationService affectationService;

	@Autowired
	private DemarrageService demarrageService;

	@Autowired
	private SuiviService suiviService;

	@Autowired
	private LivrableService livrableService;

	@Autowired
	private SignalementService signalementService;

	@Autowired
	private PlanActionService planActionService;

	@Autowired
	private PlanActionAffectationService planActionAffectationService;

	@Autowired
	private PlanActionSuiviService planActionSuiviService;

	@Autowired
	private NotificationService notificationService;

	@Autowired
	private ObjectifSpecifiqueService objectifService;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private EntityManager entityManager;

	private Integer serviceA;

	private Integer serviceB;

	private Integer serviceAutreDepartement;

	private Integer type;

	private Integer normale;

	private Integer etapeValidation;

	@BeforeEach
	void preparer() {
		Integer departement = inserer("INSERT INTO departement (code, nom) VALUES ('TDEP', 'Test')");
		Integer autre = inserer("INSERT INTO departement (code, nom) VALUES ('TAUT', 'Autre')");
		serviceA = inserer("INSERT INTO service (nom, id_departement) VALUES ('A', ?)", departement);
		serviceB = inserer("INSERT INTO service (nom, id_departement) VALUES ('B', ?)", departement);
		serviceAutreDepartement = inserer("INSERT INTO service (nom, id_departement) VALUES ('C', ?)", autre);
		type = inserer("INSERT INTO type_activite (designation) VALUES ('Test')");
		normale = priorite("NORMALE");
		Integer poste = inserer("INSERT INTO poste (nom) VALUES ('Test')");
		String utilisateur = """
				INSERT INTO utilisateur (matricule, nom, prenom, email, id_poste, id_departement, id_service)
				VALUES (?, 'Nom', 'Prenom', ?, ?, ?, ?)""";
		inserer(utilisateur, AVEC_SERVICE, "t-avec@example.com", poste, departement, serviceA);
		inserer(utilisateur, SANS_SERVICE, "t-sans@example.com", poste, departement, null);
		Integer procedure = jdbc.queryForObject(
				"INSERT INTO \"procedure\" (designation) VALUES ('Test affectation') RETURNING id_procedure",
				Integer.class);
		etapeValidation = inserer("INSERT INTO etape_validation (designation, niveau, id_procedure) "
				+ "VALUES ('Décision test', 1, ?)", procedure);
	}

	@Test
	void numeroteUneActivitePtaEtSesSousActivites() {
		ObjectifResponse premier = objectif(ANNEE);
		ObjectifResponse second = objectif(ANNEE);
		assertThat(premier.code()).isEqualTo("DTSTDEP/1");
		assertThat(second.code()).isEqualTo("DTSTDEP/2");
		assertThat(objectif(ANNEE + 1).code()).isEqualTo("DTSTDEP/1");

		assertThat(activiteService.prochainNumero(serviceA, ANNEE, second.id(), AVEC_SERVICE).code())
			.isEqualTo("A-" + ANNEE + "-002-001");
		ActiviteResponse activite = creer(AVEC_SERVICE, null, second.id(), sous("Un", 10, 12), sous("Deux", 3, 11));

		assertThat(activite.code()).isEqualTo("A-" + ANNEE + "-002-001");
		assertThat(activite.reference()).isEqualTo("DTSTDEP/2_1");
		assertThat(activite.statut().code()).isEqualTo("BROUILLON");
		assertThat(activite.service().id()).isEqualTo(serviceA);
		assertThat(activite.sousActivites()).extracting(ActiviteResponse.SousActivite::code)
			.containsExactly("SA-" + ANNEE + "-002-001-001", "SA-" + ANNEE + "-002-001-002");
		assertThat(activite.dateDebutPrevue()).isEqualTo(jour(3));
		assertThat(activite.dateFinPrevue()).isEqualTo(jour(12));
		assertThat(creer(AVEC_SERVICE, null, second.id()).reference()).isEqualTo("DTSTDEP/2_2");
	}

	@Test
	void numeroteHorsPtaParService() {
		ActiviteResponse activite = creer(SANS_SERVICE, serviceA, null, sous("Un", 1, 2));
		assertThat(activite.code()).isEqualTo("A-" + ANNEE + "-001");
		assertThat(activite.reference()).isNull();
		assertThat(activite.objectif()).isNull();
		assertThat(activite.sousActivites().getFirst().code()).isEqualTo("SA-" + ANNEE + "-001-001");

		assertThat(creer(SANS_SERVICE, serviceA, null).code()).isEqualTo("A-" + ANNEE + "-002");
		assertThat(creer(SANS_SERVICE, serviceB, null).code()).isEqualTo("A-" + ANNEE + "-001");
	}

	@Test
	void limiteLeServiceAuPerimetreDeLUtilisateur() {
		assertThat(creer(AVEC_SERVICE, serviceB, null).service().id()).isEqualTo(serviceA);
		assertThatThrownBy(() -> creer(SANS_SERVICE, null, null)).isInstanceOf(DonneesInvalidesException.class);
		assertThatThrownBy(() -> creer(SANS_SERVICE, serviceAutreDepartement, null))
			.isInstanceOf(DonneesInvalidesException.class);
	}

	@Test
	void exigeUnObjectifDuPtaDeLaMemeAnnee() {
		assertThatThrownBy(() -> activiteService.creer(requete(true, ANNEE, null, null, List.of()), AVEC_SERVICE))
			.isInstanceOf(DonneesInvalidesException.class);
		Integer suivant = objectif(ANNEE + 1).id();
		assertThatThrownBy(() -> creer(AVEC_SERVICE, null, suivant)).isInstanceOf(DonneesInvalidesException.class);
		assertThatThrownBy(() -> creer(AVEC_SERVICE, null, null, sous("Inversée", 5, 4)))
			.isInstanceOf(DonneesInvalidesException.class);
	}

	@Test
	void modifieEnConservantLeCodeEtLesElementsExistants() {
		ActiviteResponse activite = creer(AVEC_SERVICE, null, null, sous("Un", 1, 2), sous("Deux", 3, 4));
		ActiviteResponse.SousActivite deux = activite.sousActivites().getLast();
		Integer indicateur = inserer("""
				INSERT INTO indicateur (code, designation, type_indicateur)
				VALUES ('T-IND', 'Indicateur de test', 'RISQUE')""");

		ActiviteResponse modifiee = activiteService.modifier(activite.id(), new ActiviteRequest(false, ANNEE, null,
				null, "Modifiée", type, null, normale,
				List.of(new SousActivite(deux.id(), "Deux bis", jour(5), jour(6)), sous("Trois", 7, 8)),
				List.of(new Resultat(null, "Résultat")), List.of(indicateur)), AVEC_SERVICE);
		entityManager.clear();
		modifiee = activiteService.consulter(modifiee.id(), AVEC_SERVICE);

		assertThat(modifiee.code()).isEqualTo(activite.code());
		assertThat(modifiee.designation()).isEqualTo("Modifiée");
		// Le numéro d'une sous-activité supprimée n'est pas réutilisé.
		assertThat(modifiee.sousActivites()).extracting(ActiviteResponse.SousActivite::code)
			.containsExactly("SA-" + ANNEE + "-001-002", "SA-" + ANNEE + "-001-003");
		assertThat(modifiee.dateDebutPrevue()).isEqualTo(jour(5));
		assertThat(modifiee.resultats()).hasSize(1);
		assertThat(modifiee.indicateurs().getFirst().type()).isEqualTo(TypeIndicateur.RISQUE);
	}

	@Test
	void renumeroteQuandLActiviteEntreDansLePta() {
		ActiviteResponse activite = creer(AVEC_SERVICE, null, null, sous("Un", 1, 2));
		var sousActivite = activite.sousActivites().getFirst();
		ActiviteResponse modifiee = activiteService.modifier(activite.id(),
				requete(true, ANNEE, null, objectif(ANNEE).id(),
						List.of(new SousActivite(sousActivite.id(), "Un", jour(1), jour(2)))),
				AVEC_SERVICE);
		assertThat(modifiee.code()).isEqualTo("A-" + ANNEE + "-001-001");
		assertThat(modifiee.reference()).isEqualTo("DTSTDEP/1_1");
		assertThat(modifiee.sousActivites().getFirst().code()).isEqualTo("SA-" + ANNEE + "-001-001-001");
	}

	@Test
	void changeDeServiceSeulementSansSousActivite() {
		ActiviteResponse libre = creer(SANS_SERVICE, serviceA, null);
		assertThat(activiteService.modifier(libre.id(), requete(false, ANNEE, serviceB, null, List.of()), SANS_SERVICE)
			.service()
			.id()).isEqualTo(serviceB);

		ActiviteResponse liee = creer(SANS_SERVICE, serviceA, null, sous("Un", 1, 2));
		assertThatThrownBy(() -> activiteService.modifier(liee.id(),
				requete(false, ANNEE, serviceB, null, List.of()), SANS_SERVICE))
			.isInstanceOf(ConflitException.class);
	}

	@Test
	void reserveLActiviteASonCreateur() {
		ActiviteResponse activite = creer(AVEC_SERVICE, null, null, sous("Un", 1, 2));
		entityManager.clear();

		assertThat(activiteService.listerBrouillons(AVEC_SERVICE)).hasSize(1);
		assertThat(activiteService.listerBrouillons(SANS_SERVICE)).isEmpty();
		assertThatThrownBy(() -> activiteService.consulter(activite.id(), SANS_SERVICE))
			.isInstanceOf(RessourceIntrouvableException.class);
		assertThatThrownBy(() -> activiteService.supprimer(activite.id(), SANS_SERVICE))
			.isInstanceOf(RessourceIntrouvableException.class);
		assertThatThrownBy(() -> activiteService.consulter(activite.sousActivites().getFirst().id(), AVEC_SERVICE))
			.isInstanceOf(RessourceIntrouvableException.class);
	}

	@Test
	void supprimeTantQueLActiviteNEstPasValidee() {
		ActiviteResponse rejetee = creer(AVEC_SERVICE, null, null, sous("Un", 1, 2));
		changerStatut(rejetee, "REJETEE");
		activiteService.supprimer(rejetee.id(), AVEC_SERVICE);
		entityManager.flush();
		assertThat(jdbc.queryForObject("SELECT count(*) FROM activite WHERE id_activite = ? OR id_activite_parent = ?",
				Integer.class, rejetee.id(), rejetee.id()))
			.isZero();

		ActiviteResponse validee = creer(AVEC_SERVICE, null, null);
		changerStatut(validee, "VALIDEE");
		assertThat(activiteService.listerBrouillons(AVEC_SERVICE)).isEmpty();
		assertThat(activiteService.consulter(validee.id(), AVEC_SERVICE).modifiable()).isFalse();
		assertThatThrownBy(() -> activiteService.supprimer(validee.id(), AVEC_SERVICE))
			.isInstanceOf(ConflitException.class);
	}

	@Test
	void affecteResponsableSuppleantEtParticipantsPuisRepartitLesSousActivites() {
		rolesAffectation();
		Integer idUtilisateur = jdbc.queryForObject(
				"SELECT id_utilisateur FROM utilisateur WHERE matricule = ?", Integer.class, AVEC_SERVICE);
		Integer membreDuDepartement = jdbc.queryForObject(
				"SELECT id_utilisateur FROM utilisateur WHERE matricule = ?", Integer.class, SANS_SERVICE);
		Integer suppleant = inserer("""
				INSERT INTO utilisateur (matricule, nom, prenom, email, id_poste, id_departement, id_service)
				SELECT 'T-SUPPLEANT', 'Suppléant', 'Membre', 'suppleant@example.com', id_poste,
					id_departement, id_service
				FROM utilisateur WHERE matricule = ?""", AVEC_SERVICE);
		Integer participant = inserer("""
				INSERT INTO utilisateur (matricule, nom, prenom, email, id_poste, id_departement, id_service)
				SELECT 'T-PARTICIPANT', 'Participant', 'Membre', 'participant@example.com', id_poste,
					id_departement, id_service
				FROM utilisateur WHERE matricule = ?""", AVEC_SERVICE);
		ActiviteResponse activite = creer(AVEC_SERVICE, null, null, sous("Sous-activité", 1, 2));
		changerStatut(activite, "VALIDEE");
		ajouterDecisionValidee(activite.id(), SANS_SERVICE);
		var sousActivite = activite.sousActivites().getFirst();
		ConfirmerAffectationRequest affectation = new ConfirmerAffectationRequest(idUtilisateur, suppleant,
				List.of(participant, membreDuDepartement));

		var decideurVue = affectationService.lister(SANS_SERVICE).services().stream()
				.flatMap(service -> service.activites().stream())
				.filter(element -> element.id().equals(activite.id()))
				.findFirst()
				.orElseThrow();
		assertThat(decideurVue.peutAffecterInitial()).isTrue();
		affectationService.confirmer(activite.id(), affectation, SANS_SERVICE);
		entityManager.flush();
		assertThat(activiteService.consulter(activite.id(), AVEC_SERVICE).statut().code()).isEqualTo("VALIDEE");
		assertThat(jdbc.queryForObject("""
				SELECT count(*) FROM affectation
				WHERE id_activite = ? AND date_desaffectation IS NULL""",
				Integer.class, activite.id())).isEqualTo(4);
		assertThat(notificationService.lister(AVEC_SERVICE).getFirst().titre())
			.isEqualTo("Affectation confirmée : " + activite.code());
		assertThat(notificationService.lister("T-SUPPLEANT").getFirst().message())
			.contains(activite.designation());
		assertThat(notificationService.lister("T-PARTICIPANT").getFirst().titre())
			.isEqualTo("Affectation confirmée : " + activite.code());
		assertThat(jdbc.queryForObject("""
				SELECT count(*) FROM affectation
				WHERE id_activite = ? AND date_desaffectation IS NULL""",
				Integer.class, sousActivite.id())).isZero();
		Integer participantAjoute = inserer("""
				INSERT INTO utilisateur (matricule, nom, prenom, email, id_poste, id_departement, id_service)
				SELECT 'T-PARTICIPANT-AJOUTE', 'Ajouté', 'Membre', 'ajoute@example.com', id_poste,
					id_departement, id_service
				FROM utilisateur WHERE matricule = ?""", AVEC_SERVICE);
		affectationService.ajouterParticipants(activite.id(),
				new AjouterParticipantsRequest(List.of(participantAjoute)), "T-SUPPLEANT");
		assertThat(notificationService.lister("T-PARTICIPANT-AJOUTE").getFirst().titre())
			.isEqualTo("Ajout à l'activité : " + activite.code());
		var repartition = new AffecterSousActivitesRequest(List.of(
				new AffecterSousActivitesRequest.SousActivite(
						sousActivite.id(), List.of(participant, participantAjoute))));
		affectationService.affecterSousActivites(activite.id(), repartition, AVEC_SERVICE);
		assertThatThrownBy(() -> affectationService.affecterSousActivites(
				activite.id(), repartition, "T-SUPPLEANT"))
			.isInstanceOf(ConflitException.class)
			.hasMessageContaining("Seul le responsable");
		affectationService.affecterSousActivites(activite.id(), repartition, AVEC_SERVICE);
		assertThat(jdbc.queryForObject("""
				SELECT count(*) FROM affectation
				WHERE id_activite = ? AND date_desaffectation IS NULL""",
				Integer.class, sousActivite.id())).isEqualTo(2);
		assertThat(notificationService.lister(AVEC_SERVICE).getFirst().titre())
			.isEqualTo("Affectation confirmée : " + activite.code());
		assertThat(notificationService.lister("T-SUPPLEANT").getFirst().titre())
			.isEqualTo("Affectation confirmée : " + activite.code());
		assertThat(notificationService.lister("T-PARTICIPANT").getFirst().titre())
			.isEqualTo("Sous-activité attribuée : " + sousActivite.code());
		assertThat(notificationService.lister("T-PARTICIPANT-AJOUTE").getFirst().titre())
			.isEqualTo("Sous-activité attribuée : " + sousActivite.code());
		assertThat(notificationService.lister("T-PARTICIPANT-AJOUTE").stream()
				.filter(notification -> notification.titre().equals("Sous-activité attribuée : "
						+ sousActivite.code())))
			.hasSize(1);
		var responsableVue = affectationService.lister(AVEC_SERVICE).services().stream()
				.flatMap(service -> service.activites().stream())
				.filter(element -> element.id().equals(activite.id()))
				.findFirst()
				.orElseThrow();
		assertThat(responsableVue.peutAffecterInitial()).isFalse();
		assertThat(responsableVue.peutGererAffectation()).isTrue();
		assertThat(responsableVue.peutAffecterSousActivites()).isTrue();
		assertThat(responsableVue.idsParticipants()).containsExactly(participant, membreDuDepartement,
				participantAjoute);
		assertThat(responsableVue.sousActivites().getFirst().idsParticipants())
				.containsExactly(participant, participantAjoute);
		var detailAffectation = affectationService.consulter(activite.id(), "T-PARTICIPANT");
		assertThat(detailAffectation.activites()).hasSize(1);
		assertThat(detailAffectation.activites().getFirst().responsable()).isEqualTo("Prenom Nom");
		assertThat(detailAffectation.activites().getFirst().idsParticipants())
				.containsExactly(participant, membreDuDepartement, participantAjoute);
		assertThat(detailAffectation.activites().getFirst().peutGererAffectation()).isFalse();
		var suppleantVue = affectationService.lister("T-SUPPLEANT").services().stream()
				.flatMap(service -> service.activites().stream())
				.filter(element -> element.id().equals(activite.id()))
				.findFirst()
				.orElseThrow();
		assertThat(suppleantVue.peutGererAffectation()).isTrue();
		assertThat(suppleantVue.peutAffecterSousActivites()).isFalse();
		assertThat(affectationService.lister("T-PARTICIPANT").services().stream()
				.flatMap(service -> service.activites().stream())
				.noneMatch(element -> element.id().equals(activite.id()))).isTrue();
		entityManager.clear();
		assertThat(activiteService.consulter(activite.id(), AVEC_SERVICE).statut().code()).isEqualTo("VALIDEE");
		assertThatThrownBy(() -> affectationService.confirmer(activite.id(), affectation, SANS_SERVICE))
			.isInstanceOf(ConflitException.class);
	}

	@Test
	void refuseDAffecterUnePersonneDUnAutreService() {
		rolesAffectation();
		Integer idAutreService = inserer("""
				INSERT INTO utilisateur (matricule, nom, prenom, email, id_poste, id_departement, id_service)
				SELECT 'T-AUTRE-AFFECTE', 'Autre', 'Service', 'autre-affecte@example.com', id_poste,
					id_departement, ? FROM utilisateur WHERE matricule = ?""", serviceB, AVEC_SERVICE);
		ActiviteResponse activite = creer(AVEC_SERVICE, null, null, sous("Sous-activité", 1, 2));
		changerStatut(activite, "VALIDEE");
		ConfirmerAffectationRequest affectation = new ConfirmerAffectationRequest(idAutreService, null, List.of());

		assertThatThrownBy(() -> affectationService.confirmer(activite.id(), affectation, AVEC_SERVICE))
			.isInstanceOf(DonneesInvalidesException.class)
			.hasMessageContaining("service ou au département");
	}

	@Test
	void decideurPeutModifierLesResponsablesSansSupprimerLesParticipants() {
		rolesAffectation();
		Integer responsableInitial = inserer("""
				INSERT INTO utilisateur (matricule, nom, prenom, email, id_poste, id_departement, id_service)
				SELECT 'T-RESP-INITIAL', 'Responsable', 'Initial', 'responsable-initial@example.com',
					id_poste, id_departement, id_service
				FROM utilisateur WHERE matricule = ?""", AVEC_SERVICE);
		Integer suppleant = inserer("""
				INSERT INTO utilisateur (matricule, nom, prenom, email, id_poste, id_departement, id_service)
				SELECT 'T-SUPP-INITIAL', 'Suppleant', 'Initial', 'suppleant-initial@example.com',
					id_poste, id_departement, id_service
				FROM utilisateur WHERE matricule = ?""", AVEC_SERVICE);
		Integer nouveauResponsable = inserer("""
				INSERT INTO utilisateur (matricule, nom, prenom, email, id_poste, id_departement, id_service)
				SELECT 'T-RESP-NOUVEAU', 'Responsable', 'Nouveau', 'responsable-nouveau@example.com',
					id_poste, id_departement, id_service
				FROM utilisateur WHERE matricule = ?""", AVEC_SERVICE);
		Integer participant = inserer("""
				INSERT INTO utilisateur (matricule, nom, prenom, email, id_poste, id_departement, id_service)
				SELECT 'T-PARTICIPANT-MODIF', 'Participant', 'Equipe', 'participant-modif@example.com',
					id_poste, id_departement, id_service
				FROM utilisateur WHERE matricule = ?""", AVEC_SERVICE);
		ActiviteResponse activite = creer(AVEC_SERVICE, null, null);
		changerStatut(activite, "VALIDEE");
		ajouterDecisionValidee(activite.id(), SANS_SERVICE);
		affectationService.confirmer(activite.id(),
				new ConfirmerAffectationRequest(responsableInitial, suppleant, List.of(participant)),
				SANS_SERVICE);

		ModifierResponsablesRequest modification = new ModifierResponsablesRequest(nouveauResponsable, suppleant);
		assertThatThrownBy(() -> affectationService.modifierResponsables(
				activite.id(), modification, "T-RESP-INITIAL"))
			.isInstanceOf(ConflitException.class)
			.hasMessageContaining("décideur ayant validé une étape");

		affectationService.modifierResponsables(activite.id(), modification, SANS_SERVICE);
		assertThat(jdbc.queryForObject("""
				SELECT count(*) FROM affectation af
				JOIN role r ON r.id_role = af.id_role
				WHERE af.id_activite = ? AND af.id_utilisateur = ?
				AND af.date_desaffectation IS NULL AND r.code = 'RESPONSABLE'""",
				Integer.class, activite.id(), nouveauResponsable)).isEqualTo(1);
		assertThat(jdbc.queryForObject("""
				SELECT count(*) FROM affectation af
				JOIN role r ON r.id_role = af.id_role
				WHERE af.id_activite = ? AND af.id_utilisateur = ?
				AND af.date_desaffectation IS NULL AND r.code = 'RESPONSABLE'""",
				Integer.class, activite.id(), responsableInitial)).isZero();
		assertThat(jdbc.queryForObject("""
				SELECT count(*) FROM affectation af
				JOIN role r ON r.id_role = af.id_role
				WHERE af.id_activite = ? AND af.id_utilisateur = ?
				AND af.date_desaffectation IS NULL AND r.code = 'PARTICIPANT'""",
				Integer.class, activite.id(), participant)).isEqualTo(1);
		assertThat(notificationService.lister("T-RESP-NOUVEAU").getFirst().titre())
			.isEqualTo("Responsabilités modifiées : " + activite.code());
		var decideurVue = affectationService.lister(SANS_SERVICE).services().stream()
				.flatMap(service -> service.activites().stream())
				.filter(element -> element.id().equals(activite.id()))
				.findFirst()
				.orElseThrow();
		assertThat(decideurVue.peutModifierResponsables()).isTrue();
	}

	@Test
	void seulUnDecideurAyantValideUneEtapePeutAffecterLequipeInitiale() {
		rolesAffectation();
		Integer idResponsable = jdbc.queryForObject(
				"SELECT id_utilisateur FROM utilisateur WHERE matricule = ?", Integer.class, AVEC_SERVICE);
		ActiviteResponse activite = creer(AVEC_SERVICE, null, null);
		changerStatut(activite, "VALIDEE");

		assertThatThrownBy(() -> affectationService.confirmer(activite.id(),
				new ConfirmerAffectationRequest(idResponsable, null, List.of()), SANS_SERVICE))
			.isInstanceOf(ConflitException.class)
			.hasMessageContaining("décideur ayant validé une étape");
	}

	@Test
	void refuseLaRepartitionDesSousActivitesAvantConfirmationDeLActivite() {
		ActiviteResponse activite = creer(AVEC_SERVICE, null, null, sous("Sous-activité", 1, 2));
		changerStatut(activite, "VALIDEE");
		var sousActivite = activite.sousActivites().getFirst();
		assertThatThrownBy(() -> affectationService.affecterSousActivites(activite.id(),
				new AffecterSousActivitesRequest(List.of(
						new AffecterSousActivitesRequest.SousActivite(sousActivite.id(), List.of()))),
				AVEC_SERVICE))
			.isInstanceOf(ConflitException.class)
			.hasMessageContaining("Confirmez d'abord");
	}

	@Test
	void demarreUneActiviteQuandToutesSesSousActivitesSontAffectees() {
		rolesAffectation();
		ActiviteResponse activite = creer(AVEC_SERVICE, null, null,
				sous("Première sous-activité", 1, 2), sous("Deuxième sous-activité", 3, 4));
		changerStatut(activite, "VALIDEE");
		ajouterDecisionValidee(activite.id(), SANS_SERVICE);
		Integer participant = jdbc.queryForObject(
				"SELECT id_utilisateur FROM utilisateur WHERE matricule = ?", Integer.class, SANS_SERVICE);
		List<ActiviteResponse.SousActivite> sousActivites = activite.sousActivites();
		affectationService.confirmer(activite.id(),
				new ConfirmerAffectationRequest(jdbc.queryForObject(
						"SELECT id_utilisateur FROM utilisateur WHERE matricule = ?", Integer.class, AVEC_SERVICE),
						null, List.of(participant)),
				SANS_SERVICE);
		affectationService.affecterSousActivites(activite.id(), new AffecterSousActivitesRequest(List.of(
				new AffecterSousActivitesRequest.SousActivite(sousActivites.get(0).id(), List.of(participant)),
				new AffecterSousActivitesRequest.SousActivite(sousActivites.get(1).id(), List.of()))),
				AVEC_SERVICE);

		var avantAffectationComplete = demarrageService.lister(AVEC_SERVICE).activites().getFirst();
		assertThat(avantAffectationComplete.peutDemarrer()).isFalse();
		assertThat(avantAffectationComplete.raisonDemarrage()).contains("chaque sous-activité");
		assertThatThrownBy(() -> demarrageService.demarrer(activite.id(), AVEC_SERVICE))
				.isInstanceOf(ConflitException.class)
				.hasMessageContaining("chaque sous-activité");
		assertThatThrownBy(() -> demarrageService.demarrer(activite.id(), SANS_SERVICE))
				.isInstanceOf(ConflitException.class)
				.hasMessageContaining("Seul le responsable");

		affectationService.affecterSousActivites(activite.id(), new AffecterSousActivitesRequest(List.of(
				new AffecterSousActivitesRequest.SousActivite(sousActivites.get(0).id(), List.of(participant)),
				new AffecterSousActivitesRequest.SousActivite(sousActivites.get(1).id(), List.of(participant)))),
				AVEC_SERVICE);
		assertThat(demarrageService.lister(AVEC_SERVICE).activites().getFirst().peutDemarrer()).isTrue();
		demarrageService.demarrer(activite.id(), AVEC_SERVICE);
		assertThat(activiteService.consulter(activite.id(), AVEC_SERVICE).statut().code())
				.isEqualTo("NON_COMMENCEE");
		var activitePourParticipant = demarrageService.lister(SANS_SERVICE).activites().getFirst();
		assertThat(activitePourParticipant.sousActivites())
				.filteredOn(sousActivite -> sousActivite.id().equals(sousActivites.getFirst().id()))
				.extracting(sousActivite -> sousActivite.peutDemarrer())
				.containsExactly(true);
		assertThat(notificationService.lister(SANS_SERVICE))
				.anySatisfy(notification -> {
					assertThat(notification.titre()).isEqualTo("Activité démarrée : " + activite.code());
					assertThat(notification.message())
							.contains("Le responsable ou son suppléant a démarré l'activité « "
									+ activite.designation() + " » (" + activite.code() + ").")
							.doesNotContain("%s");
				});

		assertThatThrownBy(() -> demarrageService.demarrerSousActivite(
				activite.id(), sousActivites.get(0).id(), AVEC_SERVICE))
				.isInstanceOf(ConflitException.class)
				.hasMessageContaining("participant affecté");
		LocalDate dateDebutReelle = demarrageService.demarrerSousActivite(
				activite.id(), sousActivites.get(0).id(), SANS_SERVICE);
		ActiviteResponse activiteApresDemarrageSousActivite =
				activiteService.consulter(activite.id(), AVEC_SERVICE);
		assertThat(activiteApresDemarrageSousActivite.statut().code()).isEqualTo("NON_COMMENCEE");
		assertThat(dateDebutReelle).isEqualTo(LocalDate.now());
		assertThat(activiteApresDemarrageSousActivite.sousActivites().getFirst().dateDebutReelle())
				.isEqualTo(dateDebutReelle);
		assertThat(activiteApresDemarrageSousActivite.sousActivites().getFirst().dateFinReelle()).isNull();
		assertThat(activiteApresDemarrageSousActivite.sousActivites().getFirst().codeStatut())
				.isEqualTo("NON_COMMENCEE");
		var activiteDansLaListeDemarrage = demarrageService.lister(SANS_SERVICE).activites().getFirst();
		assertThat(activiteDansLaListeDemarrage.codeStatut()).isEqualTo("NON_COMMENCEE");
		assertThat(activiteDansLaListeDemarrage.sousActivites().getFirst().dateDebutReelle())
				.isEqualTo(dateDebutReelle);
		entityManager.flush();
		assertThat(jdbc.queryForObject(
				"SELECT date_debut_reelle FROM activite WHERE id_activite = ?",
				LocalDate.class, activite.id())).isEqualTo(LocalDate.now());
		assertThat(jdbc.queryForObject(
				"SELECT date_debut_reelle FROM activite WHERE id_activite = ?",
				LocalDate.class, sousActivites.get(0).id())).isEqualTo(LocalDate.now());
	}

	@Test
	void metAJourLeSuiviAvecCommentaireEtTermineLActiviteQuandToutesLesSousActivitesSontTerminees() {
		rolesAffectation();
		Integer participant = jdbc.queryForObject(
				"SELECT id_utilisateur FROM utilisateur WHERE matricule = ?", Integer.class, SANS_SERVICE);
		ActiviteResponse activite = creer(AVEC_SERVICE, null, null,
				sous("Première sous-activité", 1, 2), sous("Deuxième sous-activité", 3, 4));
		changerStatut(activite, "VALIDEE");
		preparerSuivi(activite, participant);
		Integer premiereSousActivite = activite.sousActivites().get(0).id();
		Integer deuxiemeSousActivite = activite.sousActivites().get(1).id();

		assertThatThrownBy(() -> suiviService.mettreAJour(activite.id(), premiereSousActivite,
				new MettreAJourAvancementRequest(BigDecimal.valueOf(20), "Avancement"), AVEC_SERVICE))
			.isInstanceOf(ConflitException.class)
			.hasMessageContaining("participant affecté");
		assertThatThrownBy(() -> suiviService.mettreAJour(activite.id(), premiereSousActivite,
				new MettreAJourAvancementRequest(BigDecimal.valueOf(20), "  "), SANS_SERVICE))
			.isInstanceOf(DonneesInvalidesException.class)
			.hasMessageContaining("commentaire est obligatoire");
		assertThatThrownBy(() -> suiviService.mettreAJour(activite.id(), premiereSousActivite,
				new MettreAJourAvancementRequest(BigDecimal.valueOf(101), "Avancement"), SANS_SERVICE))
			.isInstanceOf(DonneesInvalidesException.class)
			.hasMessageContaining("compris entre 0 et 100");

		suiviService.mettreAJour(activite.id(), premiereSousActivite,
				new MettreAJourAvancementRequest(BigDecimal.ZERO, "Pas encore commencée"), SANS_SERVICE);
		var suiviNonCommence = suiviService.lister(SANS_SERVICE).activites().getFirst();
		assertThat(suiviNonCommence.codeStatut()).isEqualTo("NON_COMMENCEE");
		assertThat(suiviNonCommence.sousActivites().getFirst().codeStatut()).isEqualTo("NON_COMMENCEE");
		assertThat(activiteService.consulter(activite.id(), SANS_SERVICE).sousActivites().getFirst().codeStatut())
				.isEqualTo("NON_COMMENCEE");

		suiviService.mettreAJour(activite.id(), premiereSousActivite,
				new MettreAJourAvancementRequest(BigDecimal.valueOf(25), "Travail commencé"), SANS_SERVICE);
		var activiteEnCours = activiteService.consulter(activite.id(), AVEC_SERVICE);
		assertThat(activiteEnCours.statut().code()).isEqualTo("EN_COURS");
		assertThat(activiteEnCours.sousActivites().getFirst().dateDebutReelle()).isEqualTo(LocalDate.now());
		var suiviEnCours = suiviService.lister(SANS_SERVICE).activites().getFirst();
		assertThat(suiviEnCours.sousActivites().getFirst().codeStatut()).isEqualTo("EN_COURS");
		assertThat(suiviEnCours.sousActivites().getFirst().valeurPourcentage())
				.isEqualByComparingTo(BigDecimal.valueOf(25));
		assertThat(suiviEnCours.sousActivites().getFirst().commentaire()).isEqualTo("Travail commencé");
		assertThat(activiteEnCours.sousActivites().getFirst().codeStatut()).isEqualTo("EN_COURS");
		assertThatThrownBy(() -> suiviService.mettreAJour(activite.id(), premiereSousActivite,
				new MettreAJourAvancementRequest(BigDecimal.valueOf(5), "Correction à la baisse"), SANS_SERVICE))
			.isInstanceOf(ConflitException.class)
			.hasMessageContaining("ne peut pas diminuer");

		suiviService.mettreAJour(activite.id(), premiereSousActivite,
				new MettreAJourAvancementRequest(BigDecimal.valueOf(100), "Première sous-activité terminée"),
				SANS_SERVICE);
		var suiviPartiel = suiviService.lister(SANS_SERVICE).activites().getFirst();
		assertThat(suiviPartiel.codeStatut()).isEqualTo("EN_COURS");
		assertThat(suiviPartiel.sousActivites().getFirst().codeStatut()).isEqualTo("TERMINEE");
		assertThat(suiviPartiel.sousActivites().getFirst().commentaire())
				.isEqualTo("Première sous-activité terminée");
		assertThat(suiviPartiel.sousActivites().getFirst().dateFinReelle()).isEqualTo(LocalDate.now());
		assertThatThrownBy(() -> suiviService.mettreAJour(activite.id(), premiereSousActivite,
				new MettreAJourAvancementRequest(BigDecimal.valueOf(100), "Nouvelle mise à jour"), SANS_SERVICE))
			.isInstanceOf(ConflitException.class)
			.hasMessageContaining("terminée ne peut plus être modifiée");

		jdbc.update("UPDATE activite SET date_debut_reelle = ?, date_fin_reelle = ? WHERE id_activite = ?",
				LocalDate.now().minusDays(1), LocalDate.now().minusDays(1), deuxiemeSousActivite);
		entityManager.clear();
		suiviService.mettreAJour(activite.id(), deuxiemeSousActivite,
				new MettreAJourAvancementRequest(BigDecimal.valueOf(100), "Toutes terminées"), SANS_SERVICE);
		var suiviTermine = suiviService.lister(SANS_SERVICE).activites().getFirst();
		assertThat(suiviTermine.codeStatut()).isEqualTo("TERMINEE");
		assertThat(suiviTermine.sousActivitesTerminees()).isEqualTo(2);
		assertThat(suiviTermine.sousActivites())
				.allSatisfy(sousActivite -> assertThat(sousActivite.valeurPourcentage())
						.isEqualByComparingTo(BigDecimal.valueOf(100)));
		entityManager.flush();
		LocalDate dateFinSousActiviteTermineeEnDernier = jdbc.queryForObject(
				"SELECT date_fin_reelle FROM activite WHERE id_activite = ?",
				LocalDate.class, deuxiemeSousActivite);
		assertThat(dateFinSousActiviteTermineeEnDernier).isEqualTo(LocalDate.now());
		assertThat(jdbc.queryForObject(
				"SELECT date_fin_reelle FROM activite WHERE id_activite = ?", LocalDate.class, activite.id()))
			.isEqualTo(dateFinSousActiviteTermineeEnDernier);
		assertThat(jdbc.queryForObject(
				"SELECT count(*) FROM avancement_activite WHERE id_activite IN (?, ?)",
				Integer.class, premiereSousActivite, deuxiemeSousActivite))
			.isEqualTo(4);
	}

	@Test
	void trieLeSuiviParPrioritePuisParDatePrevueCroissante() {
		rolesAffectation();
		Integer participant = jdbc.queryForObject(
				"SELECT id_utilisateur FROM utilisateur WHERE matricule = ?", Integer.class, SANS_SERVICE);
		ActiviteResponse tardive = creer(AVEC_SERVICE, null, null, sous("Tardive", 10, 12));
		ActiviteResponse proche = creer(AVEC_SERVICE, null, null, sous("Proche", 3, 5));
		ActiviteResponse critique = creer(AVEC_SERVICE, null, null, sous("Critique", 6, 8));
		for (ActiviteResponse activite : List.of(tardive, proche, critique)) {
			changerStatut(activite, "VALIDEE");
		}
		activiteService.changerPriorite(critique.id(), priorite("CRITIQUE"), SANS_SERVICE);
		preparerSuivi(tardive, participant);
		preparerSuivi(proche, participant);
		preparerSuivi(critique, participant);

		assertThat(suiviService.lister(SANS_SERVICE).activites())
				.extracting(SuiviResponse.ActiviteSuivi::id)
				.containsExactly(critique.id(), proche.id(), tardive.id());
	}

	@Test
	void declareUnSignalementAvecUnCodeProposeEtUnLienVersLActivite() {
		ActiviteResponse activite = creer(AVEC_SERVICE, null, null, sous("Activité concernée", 1, 2));
		changerStatut(activite, "VALIDEE");
		String codePropose = signalementService.prochainCode("INCIDENT");

		var signalement = signalementService.declarer(
				new SignalementRequest("INCIDENT", "Incident de test", "Description déclarée", activite.id()),
				AVEC_SERVICE);

		assertThat(signalement.code()).isEqualTo(codePropose);
		assertThat(signalement.code()).matches("INC-" + ANNEE + "-\\d{3,}");
		assertThat(signalement.type()).isEqualTo("INCIDENT");
		assertThat(signalement.description()).isEqualTo("Description déclarée");
		assertThat(signalement.idActivite()).isEqualTo(activite.id());
		assertThat(jdbc.queryForObject("""
				SELECT count(*) FROM origine o
				JOIN activite_origine ao ON ao.id_origine = o.id_origine
				WHERE o.code = ? AND ao.id_activite = ?
				""", Integer.class, signalement.code(), activite.id())).isEqualTo(1);
		assertThat(signalementService.rechercherActivites(activite.designation(), AVEC_SERVICE).activites())
				.anySatisfy(option -> assertThat(option.id()).isEqualTo(activite.id()));
		ActiviteResponse autreActivite = creer(AVEC_SERVICE, null, null, sous("Autre activité", 3, 4));
		var signalementLie = signalementService.lierExistant(
				signalement.id(), autreActivite.id(), "Description du lien", AVEC_SERVICE);
		assertThat(signalementLie.id()).isEqualTo(signalement.id());
		assertThat(signalementLie.idActivite()).isEqualTo(autreActivite.id());
		assertThat(signalementLie.description()).isEqualTo("Description du lien");
		assertThat(jdbc.queryForObject("SELECT count(*) FROM origine WHERE id_origine = ?",
				Integer.class, signalement.id())).isEqualTo(1);
		assertThat(jdbc.queryForObject("SELECT count(*) FROM activite_origine WHERE id_origine = ?",
				Integer.class, signalement.id())).isEqualTo(2);
		assertThatThrownBy(() -> signalementService.lierExistant(
				signalement.id(), autreActivite.id(), null, AVEC_SERVICE))
			.isInstanceOf(ConflitException.class)
			.hasMessageContaining("déjà lié");
		assertThat(signalementService.rechercherExistants(signalement.code(), AVEC_SERVICE).signalements())
				.anySatisfy(existant -> assertThat(existant.id()).isEqualTo(signalement.id()));
		assertThat(signalementService.prochainCode("RISQUE"))
				.matches("RSQ-" + ANNEE + "-\\d{3,}");
		assertThat(signalementService.prochainCode("AUTRE"))
				.matches("AUT-" + ANNEE + "-\\d{3,}");
		assertThatThrownBy(() -> signalementService.declarer(
				new SignalementRequest("INCONNU", "Type non valide", null, activite.id()), AVEC_SERVICE))
			.isInstanceOf(DonneesInvalidesException.class)
			.hasMessageContaining("Incident, Risque ou Autre");
	}

	@Test
	void rechercheEtLieUnSignalementDUnTypeQuelconque() {
		ActiviteResponse activiteSource = creer(AVEC_SERVICE, null, null);
		ActiviteResponse activiteCible = creer(AVEC_SERVICE, null, null);
		Integer utilisateur = jdbc.queryForObject(
				"SELECT id_utilisateur FROM utilisateur WHERE matricule = ?", Integer.class, AVEC_SERVICE);
		Integer idOrigine = jdbc.queryForObject("""
				INSERT INTO origine (code, designation, type_origine)
				VALUES ('OBS-TEST-001', 'Observation de test', 'OBSERVATION')
				RETURNING id_origine
				""", Integer.class);
		jdbc.update("INSERT INTO activite_origine (id_activite, id_origine, id_utilisateur) VALUES (?, ?, ?)",
				activiteSource.id(), idOrigine, utilisateur);

		assertThat(signalementService.rechercherExistants("OBS-TEST-001", AVEC_SERVICE).signalements())
				.anySatisfy(option -> {
					assertThat(option.id()).isEqualTo(idOrigine);
					assertThat(option.type()).isEqualTo("OBSERVATION");
				});
		assertThat(signalementService.lierExistant(idOrigine, activiteCible.id(), null, AVEC_SERVICE).type())
				.isEqualTo("OBSERVATION");
	}

	@Test
	void listeLesSignalementsAvecLeursActivitesRattachees() {
		ActiviteResponse activite = creer(AVEC_SERVICE, null, null);
		Integer utilisateur = jdbc.queryForObject(
				"SELECT id_utilisateur FROM utilisateur WHERE matricule = ?", Integer.class, AVEC_SERVICE);
		Integer idOrigine = jdbc.queryForObject("""
				INSERT INTO origine (code, designation, type_origine)
				VALUES ('SIG-LISTE-TEST', 'Signalement pour la liste', 'OBSERVATION')
				RETURNING id_origine
				""", Integer.class);
		jdbc.update("""
				INSERT INTO activite_origine
					(id_activite, id_origine, description, id_utilisateur)
				VALUES (?, ?, 'Description de test', ?)
				""", activite.id(), idOrigine, utilisateur);

		var liste = signalementService.lister("SIG-LISTE-TEST", 0, AVEC_SERVICE);
		var detail = signalementService.consulter(idOrigine, AVEC_SERVICE);

		assertThat(liste.total()).isEqualTo(1);
		assertThat(liste.signalements()).anySatisfy(option -> assertThat(option.id()).isEqualTo(idOrigine));
		assertThat(detail.activites()).extracting(SignalementActiviteLieeResponse::id)
				.containsExactly(activite.id());
		assertThat(detail.activites().getFirst().description()).isEqualTo("Description de test");
		assertThat(detail.activites().getFirst().nomDeclarant()).isEqualTo("Nom");
		assertThat(detail.activites().getFirst().prenomDeclarant()).isEqualTo("Prenom");
	}

	@Test
	void creeUnPlanActionAvecPlusieursOriginesAccessibles() {
		ActiviteResponse activite = creer(AVEC_SERVICE, null, null);
		Integer utilisateur = jdbc.queryForObject(
				"SELECT id_utilisateur FROM utilisateur WHERE matricule = ?", Integer.class, AVEC_SERVICE);
		Integer premiereOrigine = insererOriginePourPlan("PA-ORIGINE-1", utilisateur, activite.id());
		Integer deuxiemeOrigine = insererOriginePourPlan("PA-ORIGINE-2", utilisateur, activite.id());
		LocalDate debut = LocalDate.of(ANNEE, 1, 1);
		LocalDate fin = LocalDate.of(ANNEE, 12, 31);

		assertThat(planActionService.rechercherOrigines("PA-ORIGINE-1", AVEC_SERVICE).signalements())
				.extracting(SignalementOption::id)
				.containsExactly(premiereOrigine);
		String codePropose = planActionService.prochainCode();
		assertThat(codePropose).matches("PA-" + ANNEE + "-\\d{3,}");
		var plan = planActionService.creer(new PlanActionRequest(
				"Plan d'action de test", debut, fin, List.of(premiereOrigine, deuxiemeOrigine)), AVEC_SERVICE);

		int prochainNumero = Integer.parseInt(codePropose.substring(codePropose.lastIndexOf('-') + 1)) + 1;
		assertThat(planActionService.prochainCode())
				.isEqualTo(String.format("PA-%d-%03d", ANNEE, prochainNumero));
		assertThat(plan.code()).isEqualTo(codePropose);
		assertThat(plan.idsOrigines()).containsExactly(premiereOrigine, deuxiemeOrigine);
		assertThat(jdbc.queryForObject(
				"SELECT count(*) FROM plan_action_origine WHERE id_plan_action = ?",
				Integer.class, plan.id())).isEqualTo(2);
		assertThat(planActionService.rechercherOrigines("PA-ORIGINE-1", AVEC_SERVICE).signalements())
				.isEmpty();
		var plans = planActionService.lister("Plan d'action de test", null, 0, AVEC_SERVICE);
		assertThat(plans.plansAction())
				.extracting(PlanActionOption::id)
				.containsExactly(plan.id());
		assertThat(plans.totalGeneral()).isEqualTo(1);
		assertThat(plans.statuts())
				.filteredOn(statut -> statut.code().equals("NON_COMMENCEE"))
				.extracting(PlanActionListeResponse.NombreParStatut::nombre)
				.containsExactly(1L);
		assertThat(planActionService.consulter(plan.id(), AVEC_SERVICE).origines())
				.extracting(SignalementOption::id)
				.containsExactly(premiereOrigine, deuxiemeOrigine);

		rolesAffectation();
		Integer responsable = jdbc.queryForObject(
				"SELECT id_utilisateur FROM utilisateur WHERE matricule = ?", Integer.class, AVEC_SERVICE);
		Integer participant = jdbc.queryForObject(
				"SELECT id_utilisateur FROM utilisateur WHERE matricule = ?", Integer.class, SANS_SERVICE);
		assertThatThrownBy(() -> planActionSuiviService.mettreAJour(plan.id(),
				new MettreAJourAvancementRequest(BigDecimal.valueOf(25), "Avancement"),
				SANS_SERVICE))
				.isInstanceOf(ConflitException.class)
				.hasMessageContaining("affectées");
		planActionAffectationService.enregistrer(plan.id(),
				new PlanActionAffectationRequest(responsable, null, List.of(participant)), AVEC_SERVICE);
		assertThat(planActionAffectationService.consulter(plan.id(), AVEC_SERVICE).affectations())
				.extracting(PlanActionAffectationResponse.Affectation::codeRole)
				.containsExactly("PARTICIPANT", "RESPONSABLE");

		planActionSuiviService.mettreAJour(plan.id(),
				new MettreAJourAvancementRequest(BigDecimal.valueOf(25), "Avancement"),
				SANS_SERVICE);
		assertThat(planActionService.consulter(plan.id(), AVEC_SERVICE).suivi().codeStatut())
				.isEqualTo("EN_COURS");
		assertThatThrownBy(() -> planActionSuiviService.mettreAJour(plan.id(),
				new MettreAJourAvancementRequest(BigDecimal.valueOf(20), "Réduction"),
				SANS_SERVICE))
				.isInstanceOf(ConflitException.class)
				.hasMessageContaining("ne peut pas diminuer");
		planActionSuiviService.mettreAJour(plan.id(),
				new MettreAJourAvancementRequest(BigDecimal.valueOf(100), "Terminé"),
				SANS_SERVICE);
		var planTermine = planActionService.consulter(plan.id(), AVEC_SERVICE);
		assertThat(planTermine.suivi().codeStatut()).isEqualTo("TERMINEE");
		assertThat(planTermine.suivi().valeurPourcentage()).isEqualByComparingTo("100");
		assertThat(planTermine.historique()).hasSize(2);
		assertThat(jdbc.queryForObject("""
				SELECT count(*) FROM affectation
				WHERE id_plan_action = ? AND date_desaffectation IS NULL
				""", Integer.class, plan.id())).isZero();
		assertThat(jdbc.queryForObject("""
				SELECT count(*) FROM affectation
				WHERE id_plan_action = ? AND date_desaffectation IS NOT NULL
				""", Integer.class, plan.id())).isEqualTo(2);
		assertThatThrownBy(() -> planActionSuiviService.mettreAJour(plan.id(),
				new MettreAJourAvancementRequest(BigDecimal.valueOf(100), "Nouvelle mise à jour"),
				SANS_SERVICE))
				.isInstanceOf(ConflitException.class)
				.hasMessageContaining("terminé");
	}

	private Integer insererOriginePourPlan(String code, Integer utilisateur, Integer idActivite) {
		Integer idOrigine = jdbc.queryForObject("""
				INSERT INTO origine (code, designation, type_origine)
				VALUES (?, ?, 'AUTRE')
				RETURNING id_origine
				""", Integer.class, code, "Origine " + code);
		jdbc.update("""
				INSERT INTO activite_origine (id_activite, id_origine, id_utilisateur)
				VALUES (?, ?, ?)
				""", idActivite, idOrigine, utilisateur);
		return idOrigine;
	}

	@Test
	void ajouteLesLivrablesEnCoursPuisPermetUneFinalisationUnique() {
		rolesAffectation();
		Integer participant = jdbc.queryForObject(
				"SELECT id_utilisateur FROM utilisateur WHERE matricule = ?", Integer.class, SANS_SERVICE);
		ActiviteResponse activite = creer(AVEC_SERVICE, null, null, sous("Livrable", 1, 2));
		changerStatut(activite, "VALIDEE");
		preparerSuivi(activite, participant);
		Integer idSousActivite = activite.sousActivites().getFirst().id();
		assertThat(livrableService.consulter(activite.id(), idSousActivite, AVEC_SERVICE).id())
				.isEqualTo(idSousActivite);
		assertThatThrownBy(() -> livrableService.ajouter(activite.id(), idSousActivite,
				new AjouterLivrablesRequest(false, List.of(
						new AjouterLivrablesRequest.Livrable("Non autorisé", null, List.of()))),
				List.of(), AVEC_SERVICE))
			.isInstanceOf(ConflitException.class)
			.hasMessageContaining("participant affecté");
		assertThatThrownBy(() -> livrableService.ajouter(activite.id(), idSousActivite,
				new AjouterLivrablesRequest(false, List.of(
						new AjouterLivrablesRequest.Livrable("Trop tôt", null, List.of()))),
				List.of(), SANS_SERVICE))
			.isInstanceOf(ConflitException.class)
			.hasMessageContaining("en cours");
		suiviService.mettreAJour(activite.id(), idSousActivite,
				new MettreAJourAvancementRequest(BigDecimal.valueOf(10), "Travail commencé"), SANS_SERVICE);

		var detailsEnCours = livrableService.consulter(activite.id(), idSousActivite, SANS_SERVICE);
		assertThat(detailsEnCours.codeStatut()).isEqualTo("EN_COURS");
		assertThat(detailsEnCours.peutAjouterLivrables()).isTrue();
		var detailsAvecLivrable = livrableService.ajouter(activite.id(), idSousActivite,
				new AjouterLivrablesRequest(false, List.of(
						new AjouterLivrablesRequest.Livrable("Rapport intermédiaire", null, List.of()))),
				List.of(), SANS_SERVICE);
		assertThat(detailsAvecLivrable.livrables()).extracting(
				com.example.backend.dto.SousActiviteDetailResponse.Livrable::designation)
				.containsExactly("Rapport intermédiaire");
		assertThat(detailsAvecLivrable.livrables().getFirst().fichiers()).isEmpty();

		suiviService.mettreAJour(activite.id(), idSousActivite,
				new MettreAJourAvancementRequest(BigDecimal.valueOf(100), "Travail terminé"), SANS_SERVICE);
		var detailsFinalises = livrableService.ajouter(activite.id(), idSousActivite,
				new AjouterLivrablesRequest(true, List.of(
						new AjouterLivrablesRequest.Livrable("Rapport final", null, List.of()))),
				List.of(), SANS_SERVICE);
		assertThat(detailsFinalises.livrablesFinalises()).isTrue();
		assertThat(detailsFinalises.peutAjouterLivrables()).isFalse();
		assertThat(detailsFinalises.livrables()).hasSize(2);
		entityManager.flush();
		entityManager.clear();
		assertThatThrownBy(() -> livrableService.ajouter(activite.id(), idSousActivite,
				new AjouterLivrablesRequest(true, List.of(
						new AjouterLivrablesRequest.Livrable("Autre rapport", null, List.of()))),
				List.of(), SANS_SERVICE))
			.isInstanceOf(ConflitException.class)
			.hasMessageContaining("déjà été finalisés");
	}

	@Test
	void seulLeResponsablePeutAffecterLesSousActivitesEtLesParticipantsDoiventEtrePreaffectes() {
		rolesAffectation();
		Integer responsable = inserer("""
				INSERT INTO utilisateur (matricule, nom, prenom, email, id_poste, id_departement, id_service)
				SELECT 'T-RESPONSABLE', 'Responsable', 'Membre', 'responsable@example.com', id_poste,
					id_departement, id_service
				FROM utilisateur WHERE matricule = ?""", AVEC_SERVICE);
		Integer participant = inserer("""
				INSERT INTO utilisateur (matricule, nom, prenom, email, id_poste, id_departement, id_service)
				SELECT 'T-PARTICIPANT-2', 'Participant', 'Membre', 'participant2@example.com', id_poste,
					id_departement, id_service
				FROM utilisateur WHERE matricule = ?""", AVEC_SERVICE);
		ActiviteResponse activite = creer(AVEC_SERVICE, null, null, sous("Sous-activité", 1, 2));
		changerStatut(activite, "VALIDEE");
		var sousActivite = activite.sousActivites().getFirst();
		affectationService.confirmer(activite.id(),
				new ConfirmerAffectationRequest(responsable, null, List.of()), AVEC_SERVICE);

		assertThatThrownBy(() -> affectationService.ajouterParticipants(activite.id(),
				new AjouterParticipantsRequest(List.of(participant)), AVEC_SERVICE))
			.isInstanceOf(ConflitException.class)
			.hasMessageContaining("responsable ou son suppléant");

		assertThatThrownBy(() -> affectationService.affecterSousActivites(activite.id(),
				new AffecterSousActivitesRequest(List.of(
						new AffecterSousActivitesRequest.SousActivite(sousActivite.id(), List.of()))),
				AVEC_SERVICE))
			.isInstanceOf(ConflitException.class)
			.hasMessageContaining("Seul le responsable");

		assertThatThrownBy(() -> affectationService.affecterSousActivites(activite.id(),
				new AffecterSousActivitesRequest(List.of(
						new AffecterSousActivitesRequest.SousActivite(sousActivite.id(), List.of(participant)))),
				"T-RESPONSABLE"))
			.isInstanceOf(DonneesInvalidesException.class)
			.hasMessageContaining("participants de l'activité");
	}

	private void rolesAffectation() {
		for (String code : List.of("RESPONSABLE", "SUPPLEANT", "PARTICIPANT")) {
			jdbc.update("INSERT INTO role (code, designation) VALUES (?, ?) ON CONFLICT (code) DO NOTHING",
					code, code);
		}
	}

	private void preparerSuivi(ActiviteResponse activite, Integer participant) {
		Integer responsable = jdbc.queryForObject(
				"SELECT id_utilisateur FROM utilisateur WHERE matricule = ?", Integer.class, AVEC_SERVICE);
		affectationService.confirmer(activite.id(),
				new ConfirmerAffectationRequest(responsable, null, List.of(participant)), AVEC_SERVICE);
		affectationService.affecterSousActivites(activite.id(), new AffecterSousActivitesRequest(
				activite.sousActivites().stream()
						.map(sousActivite -> new AffecterSousActivitesRequest.SousActivite(
								sousActivite.id(), List.of(participant)))
						.toList()), AVEC_SERVICE);
		demarrageService.demarrer(activite.id(), AVEC_SERVICE);
	}

	@Test
	void listeParPrioritePuisParDateEtCompteLesStatuts() {
		ActiviteResponse ancienne = suivie(serviceA, "EN_COURS");
		ActiviteResponse recente = suivie(serviceA, "TERMINEE");
		ActiviteResponse critique = suivie(serviceB, "EN_COURS");
		creer(SANS_SERVICE, serviceA, null);
		activiteService.changerPriorite(critique.id(), priorite("CRITIQUE"), SANS_SERVICE);

		var liste = activiteService.lister(filtre(false, null, null, null), 0, SANS_SERVICE);
		assertThat(liste.activites()).extracting(ActiviteSuiviResponse::id)
			.containsExactly(critique.id(), recente.id(), ancienne.id());
		assertThat(liste.statuts()).extracting(ListeActivitesResponse.NombreParStatut::nombre)
			.containsExactly(0L, 0L, 2L, 1L, 0L, 0L, 0L);
		assertThat(liste.annees()).containsExactly(ANNEE);

		var filtree = activiteService.lister(filtre(false, "EN_COURS", normale, "ACTIVITÉ"), 0, SANS_SERVICE);
		assertThat(filtree.activites()).extracting(ActiviteSuiviResponse::id).containsExactly(ancienne.id());
		// Les compteurs ignorent le statut choisi, pas les autres filtres.
		assertThat(filtree.statuts()).extracting(ListeActivitesResponse.NombreParStatut::nombre)
			.containsExactly(0L, 0L, 1L, 1L, 0L, 0L, 0L);
		assertThat(activiteService.lister(filtre(false, null, null, "introuvable"), 0, SANS_SERVICE).resultats())
			.isZero();
		assertThat(activiteService.lister(filtre(false, "BROUILLON", null, null), 0, SANS_SERVICE).resultats())
			.isZero();
		assertThat(activiteService.lister(filtre(true, null, null, null), 0, SANS_SERVICE).resultats()).isZero();
	}

	@Test
	void filtreParPeriodeEtParObjectif() {
		Integer objectif = objectif(ANNEE).id();
		ActiviteResponse juin = creer(AVEC_SERVICE, null, objectif, sous("Un", 10, 20));
		changerStatut(juin, "EN_COURS");
		ActiviteResponse sansDates = creer(AVEC_SERVICE, null, objectif(ANNEE).id());
		changerStatut(sansDates, "EN_COURS");

		assertThat(idsPta(null, null, null)).containsExactly(sansDates.id(), juin.id());
		assertThat(idsPta(objectif, null, null)).containsExactly(juin.id());
		// La période prévue doit croiser celle du filtre, bornes comprises.
		assertThat(idsPta(null, jour(20), jour(30))).containsExactly(juin.id());
		assertThat(idsPta(null, jour(15), jour(15))).containsExactly(juin.id());
		assertThat(idsPta(null, null, jour(10))).containsExactly(juin.id());
		assertThat(idsPta(null, jour(21), null)).isEmpty();
		assertThat(idsPta(null, null, jour(9))).isEmpty();
	}

	private List<Integer> idsPta(Integer idObjectif, LocalDate du, LocalDate au) {
		return activiteService
			.lister(new FiltreActivites(true, null, null, null, null, idObjectif, null, null, du, au), 0, AVEC_SERVICE)
			.activites()
			.stream()
			.map(ActiviteSuiviResponse::id)
			.toList();
	}

	@Test
	void pagineLaListe() {
		for (int i = 0; i < 11; i++) {
			suivie(serviceA, "EN_COURS");
		}
		var suite = activiteService.lister(filtre(false, null, null, null), 1, SANS_SERVICE);
		assertThat(suite.activites()).hasSize(1);
		assertThat(suite.pages()).isEqualTo(2);
		assertThat(suite.resultats()).isEqualTo(11);
	}

	@Test
	void limiteLeSuiviAuPerimetre() {
		ActiviteResponse serviceDeLUtilisateur = suivie(serviceA, "EN_COURS");
		ActiviteResponse autreService = suivie(serviceB, "EN_COURS");

		assertThat(activiteService.lister(filtre(false, null, null, null), 0, AVEC_SERVICE).activites())
			.extracting(ActiviteSuiviResponse::id)
			.containsExactly(serviceDeLUtilisateur.id());
		assertThat(activiteService.consulter(serviceDeLUtilisateur.id(), AVEC_SERVICE).modifiable()).isFalse();
		assertThatThrownBy(() -> activiteService.consulter(autreService.id(), AVEC_SERVICE))
			.isInstanceOf(RessourceIntrouvableException.class);
		assertThatThrownBy(() -> activiteService.changerPriorite(autreService.id(), normale, AVEC_SERVICE))
			.isInstanceOf(RessourceIntrouvableException.class);
	}

	private ActiviteResponse suivie(Integer service, String statut) {
		ActiviteResponse activite = creer(SANS_SERVICE, service, null);
		changerStatut(activite, statut);
		return activite;
	}

	private FiltreActivites filtre(boolean pta, String statut, Integer idPriorite, String recherche) {
		return new FiltreActivites(pta, statut, idPriorite, null, null, null, null, recherche, null,
				null);
	}

	private Integer priorite(String code) {
		return jdbc.queryForObject("SELECT id_priorite FROM priorite WHERE code = ?", Integer.class, code);
	}

	private void changerStatut(ActiviteResponse activite, String statut) {
		jdbc.update("""
				INSERT INTO historique_activite (id_activite, id_utilisateur, id_statut)
				SELECT ?, (SELECT id_utilisateur FROM utilisateur WHERE matricule = ?), id_statut
				FROM statut WHERE code = ?""", activite.id(), AVEC_SERVICE, statut);
		if ("VALIDEE".equals(statut)) {
			ajouterDecisionValidee(activite.id(), AVEC_SERVICE);
		}
		entityManager.clear();
	}

	private void ajouterDecisionValidee(Integer idActivite, String matricule) {
		Integer utilisateur = jdbc.queryForObject(
				"SELECT id_utilisateur FROM utilisateur WHERE matricule = ?", Integer.class, matricule);
		jdbc.update("""
				INSERT INTO validation (
					decision, date_decision, id_activite, id_etape_validation, id_demandeur, id_decideur
				) VALUES ('VALIDEE', CURRENT_TIMESTAMP, ?, ?, ?, ?)
				""", idActivite, etapeValidation, utilisateur, utilisateur);
	}

	private ObjectifResponse objectif(int annee) {
		return objectifService.creer(new CreationObjectifRequest(serviceA, annee, "Objectif"), AVEC_SERVICE);
	}

	private ActiviteResponse creer(String matricule, Integer service, Integer objectif, SousActivite... sousActivites) {
		return activiteService.creer(requete(objectif != null, ANNEE, service, objectif, List.of(sousActivites)),
				matricule);
	}

	private ActiviteRequest requete(boolean pta, int annee, Integer service, Integer objectif,
			List<SousActivite> sousActivites) {
		return new ActiviteRequest(pta, annee, service, objectif, "Activité", type, null, normale,
				sousActivites, List.of(),
				List.of());
	}

	private SousActivite sous(String designation, int debut, int fin) {
		return new SousActivite(null, designation, jour(debut), jour(fin));
	}

	private LocalDate jour(int jour) {
		return LocalDate.of(ANNEE, 6, jour);
	}

	private Integer inserer(String requete, Object... parametres) {
		String table = requete.trim().split("\\s+")[2];
		return jdbc.queryForObject(requete + " RETURNING id_" + table, Integer.class, parametres);
	}

}
