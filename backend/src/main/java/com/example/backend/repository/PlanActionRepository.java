package com.example.backend.repository;

import com.example.backend.dto.PlanActionOption;
import com.example.backend.dto.PlanActionListeResponse.NombreParStatut;
import com.example.backend.dto.PlanActionHistorique;
import com.example.backend.dto.PlanActionSuiviItem;
import com.example.backend.dto.SignalementOption;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class PlanActionRepository {

	private static final List<String> STATUTS = List.of("NON_COMMENCEE", "EN_COURS", "TERMINEE");

	private static final String STATUT_ACTUEL = """
			COALESCE((
				SELECT CASE
					WHEN a.valeur_pourcentage >= 100 THEN 'TERMINEE'
					WHEN a.valeur_pourcentage > 0 THEN 'EN_COURS'
					ELSE 'NON_COMMENCEE'
				END
				FROM avancement_plan_action a
				WHERE a.id_plan_action = p.id_plan_action
				ORDER BY a.date_changement DESC, a.id_avancement_plan_action DESC
				LIMIT 1
			), 'NON_COMMENCEE')
			""";

	private static final String FILTRE_ACCESSIBILITE = """
			EXISTS (
				SELECT 1 FROM plan_action_origine pao_visible
				WHERE pao_visible.id_plan_action = p.id_plan_action
				AND EXISTS (
					SELECT 1 FROM activite_origine ao
					WHERE ao.id_origine = pao_visible.id_origine
					AND (
						ao.id_utilisateur = :idUtilisateur
						OR EXISTS (
							SELECT 1 FROM activite a
							WHERE a.id_activite = ao.id_activite
							AND a.id_service IN (:services)
						)
					)
				)
			)
			""";

	private final NamedParameterJdbcTemplate jdbc;

	public void verrouillerSequence(int annee) {
		jdbc.query("SELECT pg_advisory_xact_lock(hashtext(:cle))",
				new MapSqlParameterSource("cle", "plan-action:" + annee),
				resultat -> {
					while (resultat.next()) {
						// Consomme le résultat void du verrou PostgreSQL.
					}
					return null;
				});
	}

	public String prochainCode(int annee) {
		Integer dernier = jdbc.queryForObject("""
				SELECT COALESCE(MAX(split_part(code, '-', 3)::INTEGER), 0)
				FROM plan_action
				WHERE code ~ :motif
				""", new MapSqlParameterSource("motif", "^PA-" + annee + "-[0-9]{3,}$"), Integer.class);
		return String.format(Locale.ROOT, "PA-%d-%03d", annee, (dernier == null ? 0 : dernier) + 1);
	}

	public long compter(List<Integer> services, Integer idUtilisateur, String terme, String statut) {
		Long total = jdbc.queryForObject("""
				SELECT count(*)
				FROM plan_action p
				WHERE %s
				AND lower(p.code || ' ' || p.designation) LIKE lower('%%' || :terme || '%%')
				AND (:filtrerStatut = false OR (%s) = :statut)
				""".formatted(FILTRE_ACCESSIBILITE, STATUT_ACTUEL),
				Map.of("services", services, "idUtilisateur", idUtilisateur, "terme", terme,
						"filtrerStatut", statut != null, "statut", statut == null ? "" : statut), Long.class);
		return total == null ? 0 : total;
	}

	public List<NombreParStatut> compterParStatut(List<Integer> services, Integer idUtilisateur, String terme) {
		return jdbc.query("""
				SELECT s.code, s.libelle, count(p.id_plan_action) AS nombre
				FROM statut s
				LEFT JOIN plan_action p ON (%s) = s.code
					AND %s
					AND lower(p.code || ' ' || p.designation) LIKE lower('%%' || :terme || '%%')
				WHERE s.code IN (:statuts)
				GROUP BY s.code, s.libelle
				ORDER BY array_position(ARRAY['NON_COMMENCEE', 'EN_COURS', 'TERMINEE'], s.code)
				""".formatted(STATUT_ACTUEL, FILTRE_ACCESSIBILITE),
				Map.of("services", services, "idUtilisateur", idUtilisateur, "terme", terme, "statuts", STATUTS),
				(result, row) -> new NombreParStatut(result.getString("code"), result.getString("libelle"),
						result.getLong("nombre")));
	}

	public List<PlanActionOption> lister(List<Integer> services, Integer idUtilisateur, String terme,
			String statut, int limite, long debut) {
		return jdbc.query("""
				SELECT p.id_plan_action, p.code, p.designation, p.date_debut_prevue, p.date_fin_prevue
				FROM plan_action p
				WHERE %s
				AND lower(p.code || ' ' || p.designation) LIKE lower('%%' || :terme || '%%')
				AND (:filtrerStatut = false OR (%s) = :statut)
				ORDER BY p.date_debut_prevue, p.code, p.id_plan_action
				LIMIT :limite OFFSET :debut
				""".formatted(FILTRE_ACCESSIBILITE, STATUT_ACTUEL),
				Map.of("services", services, "idUtilisateur", idUtilisateur, "terme", terme,
						"filtrerStatut", statut != null, "statut", statut == null ? "" : statut,
						"limite", limite, "debut", debut),
				(result, row) -> new PlanActionOption(result.getInt("id_plan_action"),
						result.getString("code"), result.getString("designation"),
						result.getDate("date_debut_prevue").toLocalDate(),
						result.getDate("date_fin_prevue").toLocalDate()));
	}

	public Optional<PlanActionLigne> consulterAccessible(Integer id, List<Integer> services,
			Integer idUtilisateur) {
		return jdbc.query("""
				SELECT p.id_plan_action, p.code, p.designation, p.date_debut_prevue, p.date_fin_prevue
				FROM plan_action p
				WHERE p.id_plan_action = :idPlanAction
				AND %s
				""".formatted(FILTRE_ACCESSIBILITE),
				Map.of("idPlanAction", id, "services", services, "idUtilisateur", idUtilisateur),
				(result, row) -> new PlanActionLigne(result.getInt("id_plan_action"), result.getString("code"),
						result.getString("designation"), result.getDate("date_debut_prevue").toLocalDate(),
						result.getDate("date_fin_prevue").toLocalDate()))
				.stream()
				.findFirst();
	}

	public List<SignalementOption> originesAccessibles(Integer idPlanAction, List<Integer> services,
			Integer idUtilisateur) {
		return jdbc.query("""
				SELECT o.id_origine, o.code, o.type_origine, o.designation
				FROM plan_action_origine pao
				JOIN origine o ON o.id_origine = pao.id_origine
				WHERE pao.id_plan_action = :idPlanAction
				AND EXISTS (
					SELECT 1 FROM activite_origine ao
					WHERE ao.id_origine = o.id_origine
					AND (
						ao.id_utilisateur = :idUtilisateur
						OR EXISTS (
							SELECT 1 FROM activite a
							WHERE a.id_activite = ao.id_activite
							AND a.id_service IN (:services)
						)
					)
				)
				ORDER BY o.code, o.id_origine
				""", Map.of("idPlanAction", idPlanAction, "services", services, "idUtilisateur", idUtilisateur),
				(result, row) -> new SignalementOption(result.getInt("id_origine"),
						result.getString("code"), result.getString("type_origine"),
						result.getString("designation")));
	}

	public List<Integer> servicesPourAffectation(Integer idPlanAction, List<Integer> servicesAutorises) {
		if (servicesAutorises.isEmpty()) return List.of();
		return jdbc.query("""
				SELECT DISTINCT a.id_service
				FROM plan_action_origine pao
				JOIN activite_origine ao ON ao.id_origine = pao.id_origine
				JOIN activite a ON a.id_activite = ao.id_activite
				WHERE pao.id_plan_action = :idPlanAction
				AND a.id_service IN (:services)
				ORDER BY a.id_service
				""", Map.of("idPlanAction", idPlanAction, "services", servicesAutorises),
				(result, row) -> result.getInt("id_service"));
	}

	public List<AffectationPlanAction> affectations(Integer idPlanAction) {
		return jdbc.query("""
				SELECT r.code, u.id_utilisateur, concat(u.prenom, ' ', u.nom) AS nom_complet
				FROM affectation af
				JOIN role r ON r.id_role = af.id_role
				JOIN utilisateur u ON u.id_utilisateur = af.id_utilisateur
				WHERE af.id_plan_action = :idPlanAction
				AND af.date_desaffectation IS NULL
				ORDER BY r.code, u.nom, u.prenom, u.id_utilisateur
				""", Map.of("idPlanAction", idPlanAction),
				(result, row) -> new AffectationPlanAction(result.getString("code"),
						result.getInt("id_utilisateur"), result.getString("nom_complet")));
	}

	public void desaffecter(Integer idPlanAction) {
		jdbc.update("""
				UPDATE affectation
				SET date_desaffectation = CURRENT_TIMESTAMP
				WHERE id_plan_action = :idPlanAction
				AND date_desaffectation IS NULL
				""", Map.of("idPlanAction", idPlanAction));
	}

	public void affecter(Integer idPlanAction, List<AffectationPlanAction> affectations,
			Map<String, Integer> roles) {
		if (affectations.isEmpty()) return;
		jdbc.getJdbcTemplate().batchUpdate(
				"INSERT INTO affectation (id_plan_action, id_utilisateur, id_role) VALUES (?, ?, ?)",
				affectations, affectations.size(), (statement, affectation) -> {
					statement.setInt(1, idPlanAction);
					statement.setInt(2, affectation.idUtilisateur());
					statement.setInt(3, roles.get(affectation.codeRole()));
				});
	}

	public boolean estAffecte(Integer idPlanAction, Integer idUtilisateur) {
		Boolean affecte = jdbc.queryForObject("""
				SELECT EXISTS (
					SELECT 1 FROM affectation
					WHERE id_plan_action = :idPlanAction
					AND id_utilisateur = :idUtilisateur
					AND date_desaffectation IS NULL
				)
				""", Map.of("idPlanAction", idPlanAction, "idUtilisateur", idUtilisateur), Boolean.class);
		return Boolean.TRUE.equals(affecte);
	}

	public void verrouillerPourAvancement(Integer idPlanAction) {
		jdbc.query("""
				SELECT id_plan_action
				FROM plan_action
				WHERE id_plan_action = :idPlanAction
				FOR UPDATE
				""", Map.of("idPlanAction", idPlanAction), resultat -> {
					while (resultat.next()) {
						// Garde le verrou jusqu'à la fin de la transaction.
					}
					return null;
				});
	}

	public List<PlanActionSuiviItem> listerPourSuivi(List<Integer> services, Integer idUtilisateur) {
		if (services.isEmpty()) return List.of();
		return jdbc.query("""
				SELECT p.id_plan_action, p.code, p.designation, p.date_debut_prevue, p.date_fin_prevue,
					CASE
						WHEN COALESCE(av.valeur_pourcentage, 0) >= 100 THEN 'TERMINEE'
						WHEN COALESCE(av.valeur_pourcentage, 0) > 0 THEN 'EN_COURS'
						ELSE 'NON_COMMENCEE'
					END AS code_statut,
					s.libelle AS statut,
					COALESCE(av.valeur_pourcentage, 0) AS valeur_pourcentage,
					av.commentaire, av.date_changement,
					CASE WHEN u.id_utilisateur IS NULL THEN NULL ELSE concat(u.prenom, ' ', u.nom) END AS modifie_par
				FROM plan_action p
				JOIN affectation af ON af.id_plan_action = p.id_plan_action
					AND af.id_utilisateur = :idUtilisateur
					AND af.date_desaffectation IS NULL
				LEFT JOIN LATERAL (
					SELECT a.valeur_pourcentage, a.commentaire, a.date_changement,
						a.id_utilisateur, a.id_statut
					FROM avancement_plan_action a
					WHERE a.id_plan_action = p.id_plan_action
					ORDER BY a.date_changement DESC, a.id_avancement_plan_action DESC
					LIMIT 1
				) av ON TRUE
				LEFT JOIN statut s ON s.code = CASE
					WHEN COALESCE(av.valeur_pourcentage, 0) >= 100 THEN 'TERMINEE'
					WHEN COALESCE(av.valeur_pourcentage, 0) > 0 THEN 'EN_COURS'
					ELSE 'NON_COMMENCEE'
				END
				LEFT JOIN utilisateur u ON u.id_utilisateur = av.id_utilisateur
				WHERE %s
				ORDER BY p.date_debut_prevue, p.code, p.id_plan_action
				""".formatted(FILTRE_ACCESSIBILITE),
				Map.of("idUtilisateur", idUtilisateur, "services", services),
				(result, row) -> mapperSuivi(result));
	}

	public PlanActionSuiviItem avancement(Integer idPlanAction) {
		return jdbc.queryForObject("""
				SELECT p.id_plan_action, p.code, p.designation, p.date_debut_prevue, p.date_fin_prevue,
					CASE
						WHEN COALESCE(av.valeur_pourcentage, 0) >= 100 THEN 'TERMINEE'
						WHEN COALESCE(av.valeur_pourcentage, 0) > 0 THEN 'EN_COURS'
						ELSE 'NON_COMMENCEE'
					END AS code_statut,
					s.libelle AS statut,
					COALESCE(av.valeur_pourcentage, 0) AS valeur_pourcentage,
					av.commentaire, av.date_changement,
					CASE WHEN u.id_utilisateur IS NULL THEN NULL ELSE concat(u.prenom, ' ', u.nom) END AS modifie_par
				FROM plan_action p
				LEFT JOIN LATERAL (
					SELECT a.valeur_pourcentage, a.commentaire, a.date_changement,
						a.id_utilisateur, a.id_statut
					FROM avancement_plan_action a
					WHERE a.id_plan_action = p.id_plan_action
					ORDER BY a.date_changement DESC, a.id_avancement_plan_action DESC
					LIMIT 1
				) av ON TRUE
				LEFT JOIN statut s ON s.code = CASE
					WHEN COALESCE(av.valeur_pourcentage, 0) >= 100 THEN 'TERMINEE'
					WHEN COALESCE(av.valeur_pourcentage, 0) > 0 THEN 'EN_COURS'
					ELSE 'NON_COMMENCEE'
				END
				LEFT JOIN utilisateur u ON u.id_utilisateur = av.id_utilisateur
				WHERE p.id_plan_action = :idPlanAction
				""", Map.of("idPlanAction", idPlanAction), (result, row) -> mapperSuivi(result));
	}

	public List<PlanActionHistorique> historique(Integer idPlanAction) {
		return jdbc.query("""
				SELECT h.date_changement, s.code AS code_statut, s.libelle AS statut,
					av.valeur_pourcentage, h.commentaire, concat(u.prenom, ' ', u.nom) AS modifie_par
				FROM historique_plan_action h
				JOIN statut s ON s.id_statut = h.id_statut
				JOIN utilisateur u ON u.id_utilisateur = h.id_utilisateur
				LEFT JOIN avancement_plan_action av ON av.id_plan_action = h.id_plan_action
					AND av.id_utilisateur = h.id_utilisateur
					AND av.id_statut = h.id_statut
					AND av.date_changement = h.date_changement
				WHERE h.id_plan_action = :idPlanAction
				ORDER BY h.date_changement DESC, h.id_historique_plan_action DESC
				""", Map.of("idPlanAction", idPlanAction),
				(result, row) -> new PlanActionHistorique(
						result.getTimestamp("date_changement").toLocalDateTime(),
						result.getString("code_statut"), result.getString("statut"),
						result.getBigDecimal("valeur_pourcentage"), result.getString("commentaire"),
						result.getString("modifie_par")));
	}

	public void enregistrerAvancement(Integer idPlanAction, Integer idUtilisateur, Integer idStatut,
			java.math.BigDecimal pourcentage, String commentaire) {
		jdbc.update("""
				WITH ajout AS (
					INSERT INTO avancement_plan_action
						(valeur_pourcentage, commentaire, date_changement, id_utilisateur, id_statut, id_plan_action)
					VALUES (:pourcentage, :commentaire, CURRENT_TIMESTAMP, :idUtilisateur, :idStatut, :idPlanAction)
					RETURNING date_changement
				)
				INSERT INTO historique_plan_action
					(commentaire, date_changement, id_utilisateur, id_statut, id_plan_action)
				SELECT :commentaire, ajout.date_changement, :idUtilisateur, :idStatut, :idPlanAction
				FROM ajout
				""", Map.of("pourcentage", pourcentage, "commentaire", commentaire,
						"idUtilisateur", idUtilisateur, "idStatut", idStatut, "idPlanAction", idPlanAction));
	}

	private PlanActionSuiviItem mapperSuivi(java.sql.ResultSet result) throws java.sql.SQLException {
		java.sql.Timestamp changement = result.getTimestamp("date_changement");
		return new PlanActionSuiviItem(result.getInt("id_plan_action"), result.getString("code"),
				result.getString("designation"), result.getDate("date_debut_prevue").toLocalDate(),
				result.getDate("date_fin_prevue").toLocalDate(), result.getString("code_statut"),
				result.getString("statut"), result.getBigDecimal("valeur_pourcentage"),
				result.getString("commentaire"), changement == null ? null : changement.toLocalDateTime(),
				result.getString("modifie_par"));
	}

	public Integer creer(String code, String designation, LocalDate dateDebutPrevue, LocalDate dateFinPrevue,
			List<Integer> idsOrigines) {
		List<Integer> ids = jdbc.query("""
				INSERT INTO plan_action (code, designation, date_debut_prevue, date_fin_prevue)
				VALUES (:code, :designation, :dateDebutPrevue, :dateFinPrevue)
				ON CONFLICT (code) DO NOTHING
				RETURNING id_plan_action
				""", new MapSqlParameterSource()
				.addValue("code", code)
				.addValue("designation", designation)
				.addValue("dateDebutPrevue", dateDebutPrevue)
				.addValue("dateFinPrevue", dateFinPrevue),
				(result, row) -> result.getInt("id_plan_action"));
		if (ids.isEmpty()) return null;

		Integer idPlanAction = ids.getFirst();
		MapSqlParameterSource[] liens = idsOrigines.stream()
				.map(idOrigine -> new MapSqlParameterSource()
						.addValue("idPlanAction", idPlanAction)
						.addValue("idOrigine", idOrigine))
				.toArray(MapSqlParameterSource[]::new);
		jdbc.batchUpdate("""
				INSERT INTO plan_action_origine (id_plan_action, id_origine)
				VALUES (:idPlanAction, :idOrigine)
				""", liens);
		return idPlanAction;
	}

	public record PlanActionLigne(Integer id, String code, String designation,
			LocalDate dateDebutPrevue, LocalDate dateFinPrevue) {
	}

	public record AffectationPlanAction(String codeRole, Integer idUtilisateur, String nomComplet) {
	}
}
