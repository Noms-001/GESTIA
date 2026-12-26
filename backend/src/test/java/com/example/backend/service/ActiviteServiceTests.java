package com.example.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.backend.dto.ActiviteRequest;
import com.example.backend.dto.ActiviteRequest.Resultat;
import com.example.backend.dto.ActiviteRequest.SousActivite;
import com.example.backend.dto.ActiviteResponse;
import com.example.backend.dto.ActiviteSuiviResponse;
import com.example.backend.dto.CreationObjectifRequest;
import com.example.backend.dto.FiltreActivites;
import com.example.backend.dto.ListeActivitesResponse;
import com.example.backend.dto.ObjectifResponse;
import com.example.backend.exception.ConflitException;
import com.example.backend.exception.DonneesInvalidesException;
import com.example.backend.exception.RessourceIntrouvableException;
import com.example.backend.model.TypeIndicateur;
import jakarta.persistence.EntityManager;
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
		entityManager.clear();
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
