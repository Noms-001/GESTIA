package com.example.backend.repository;

import com.example.backend.dto.SignalementActiviteLieeResponse;
import com.example.backend.dto.SignalementOption;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class OrigineRepository {

	private static final String FILTRE_ACCESSIBILITE = """
			EXISTS (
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
			""";

	private final NamedParameterJdbcTemplate jdbc;

	public void verrouillerSequence(String prefixe, int annee) {
		jdbc.query("SELECT pg_advisory_xact_lock(hashtext(:cle))",
				Map.of("cle", "signalement:" + prefixe + ":" + annee),
				resultat -> {
					while (resultat.next()) {
						// Consomme le résultat void du verrou PostgreSQL.
					}
					return null;
				});
	}

	public int prochainNumero(String prefixe, int annee) {
		Integer dernier = jdbc.queryForObject("""
				SELECT COALESCE(MAX(split_part(code, '-', 3)::INTEGER), 0)
				FROM origine
				WHERE code ~ (:motif)
				""", Map.of("motif", "^" + prefixe + "-" + annee + "-[0-9]{3,}$"), Integer.class);
		return (dernier == null ? 0 : dernier) + 1;
	}

	public SignalementLigne enregistrer(String code, String type, String designation, String description,
			Integer idUtilisateur, Integer idActivite) {
		Integer idOrigine = jdbc.queryForObject("""
				INSERT INTO origine (code, designation, type_origine)
				VALUES (:code, :designation, :type)
				RETURNING id_origine
				""", Map.of("code", code, "designation", designation, "type", type), Integer.class);
		jdbc.update("""
				INSERT INTO activite_origine (id_activite, id_origine, description, id_utilisateur)
				VALUES (:idActivite, :idOrigine, :description, :idUtilisateur)
				""", new MapSqlParameterSource()
				.addValue("idActivite", idActivite)
				.addValue("idOrigine", idOrigine)
				.addValue("description", description)
				.addValue("idUtilisateur", idUtilisateur));
		return consulter(idOrigine, idActivite).orElseThrow(() -> new IllegalStateException(
				"Le signalement enregistré est introuvable."));
	}

	public List<SignalementOption> rechercher(List<Integer> services, Integer idUtilisateur, String terme) {
		return rechercher(services, idUtilisateur, terme, false);
	}

	public List<SignalementOption> rechercherPourPlanAction(
			List<Integer> services, Integer idUtilisateur, String terme) {
		return rechercher(services, idUtilisateur, terme, true);
	}

	private List<SignalementOption> rechercher(List<Integer> services, Integer idUtilisateur, String terme,
			boolean exclureOriginesDejaUtilisees) {
		return jdbc.query("""
				SELECT DISTINCT o.id_origine, o.code, o.type_origine, o.designation
				FROM origine o
				WHERE %s
				AND (:exclureOriginesDejaUtilisees = false OR NOT EXISTS (
					SELECT 1 FROM plan_action_origine pao
					WHERE pao.id_origine = o.id_origine
				))
				AND lower(o.code || ' ' || o.designation) LIKE lower('%%' || :terme || '%%')
				ORDER BY o.code, o.id_origine
				LIMIT 10
				""".formatted(FILTRE_ACCESSIBILITE),
				Map.of("services", services, "idUtilisateur", idUtilisateur, "terme", terme,
						"exclureOriginesDejaUtilisees", exclureOriginesDejaUtilisees),
				(result, row) -> new SignalementOption(result.getInt("id_origine"),
						result.getString("code"), result.getString("type_origine"),
						result.getString("designation")));
	}

	public boolean estDejaDansUnPlanAction(Integer idOrigine) {
		Boolean utilisee = jdbc.queryForObject("""
				SELECT EXISTS (
					SELECT 1 FROM plan_action_origine
					WHERE id_origine = :idOrigine
				)
				""", Map.of("idOrigine", idOrigine), Boolean.class);
		return Boolean.TRUE.equals(utilisee);
	}

	public long compter(List<Integer> services, Integer idUtilisateur, String terme) {
		Long total = jdbc.queryForObject("""
				SELECT count(*)
				FROM origine o
				WHERE %s
				AND lower(o.code || ' ' || o.designation) LIKE lower('%%' || :terme || '%%')
				""".formatted(FILTRE_ACCESSIBILITE),
				Map.of("services", services, "idUtilisateur", idUtilisateur, "terme", terme), Long.class);
		return total == null ? 0 : total;
	}

	public List<SignalementOption> lister(List<Integer> services, Integer idUtilisateur, String terme,
			int limite, long debut) {
		return jdbc.query("""
				SELECT o.id_origine, o.code, o.type_origine, o.designation
				FROM origine o
				WHERE %s
				AND lower(o.code || ' ' || o.designation) LIKE lower('%%' || :terme || '%%')
				ORDER BY (
					SELECT max(ao.date_signalement)
					FROM activite_origine ao
					WHERE ao.id_origine = o.id_origine
				) DESC, o.id_origine DESC
				LIMIT :limite OFFSET :debut
				""".formatted(FILTRE_ACCESSIBILITE),
				Map.of("services", services, "idUtilisateur", idUtilisateur, "terme", terme,
						"limite", limite, "debut", debut),
				(result, row) -> new SignalementOption(result.getInt("id_origine"),
						result.getString("code"), result.getString("type_origine"),
						result.getString("designation")));
	}

	public Optional<SignalementDetailLigne> consulterAccessible(Integer idOrigine, List<Integer> services,
			Integer idUtilisateur) {
		return jdbc.query("""
				SELECT o.id_origine, o.code, o.type_origine, o.designation
				FROM origine o
				WHERE o.id_origine = :idOrigine
				AND %s
				""".formatted(FILTRE_ACCESSIBILITE),
				Map.of("idOrigine", idOrigine, "services", services, "idUtilisateur", idUtilisateur),
				(result, row) -> new SignalementDetailLigne(result.getInt("id_origine"),
						result.getString("code"), result.getString("type_origine"),
						result.getString("designation")))
				.stream()
				.findFirst();
	}

	public List<SignalementActiviteLieeResponse> activitesLiees(Integer idOrigine) {
		return jdbc.query("""
				SELECT a.id_activite, a.code, a.designation, ao.date_signalement, ao.description,
					u.nom AS nom_declarant, u.prenom AS prenom_declarant
				FROM activite_origine ao
				JOIN activite a ON a.id_activite = ao.id_activite
				JOIN utilisateur u ON u.id_utilisateur = ao.id_utilisateur
				WHERE ao.id_origine = :idOrigine
				ORDER BY a.code, a.id_activite
				""", Map.of("idOrigine", idOrigine), (result, row) -> new SignalementActiviteLieeResponse(
				result.getInt("id_activite"), result.getString("code"), result.getString("designation"),
				result.getTimestamp("date_signalement").toLocalDateTime(), result.getString("description"),
				result.getString("nom_declarant"), result.getString("prenom_declarant")));
	}

	public boolean estAccessible(Integer idOrigine, List<Integer> services, Integer idUtilisateur) {
		Boolean accessible = jdbc.queryForObject("""
				SELECT EXISTS (
					SELECT 1 FROM origine o
					WHERE o.id_origine = :idOrigine
					AND %s
				)
				""".formatted(FILTRE_ACCESSIBILITE),
				Map.of("idOrigine", idOrigine, "services", services, "idUtilisateur", idUtilisateur), Boolean.class);
		return Boolean.TRUE.equals(accessible);
	}

	public int lier(Integer idOrigine, Integer idActivite, Integer idUtilisateur, String description) {
		return jdbc.update("""
				INSERT INTO activite_origine (id_activite, id_origine, description, id_utilisateur)
				VALUES (:idActivite, :idOrigine, :description, :idUtilisateur)
				ON CONFLICT (id_activite, id_origine) DO NOTHING
				""", new MapSqlParameterSource()
				.addValue("idActivite", idActivite)
				.addValue("idOrigine", idOrigine)
				.addValue("description", description)
				.addValue("idUtilisateur", idUtilisateur));
	}

	public Optional<SignalementLigne> consulter(Integer idOrigine, Integer idActivite) {
		return jdbc.query("""
				SELECT o.id_origine, o.code, o.type_origine, o.designation,
					ao.date_signalement, ao.description,
					a.id_activite, a.code AS code_activite, a.designation AS designation_activite
				FROM origine o
				JOIN activite_origine ao ON ao.id_origine = o.id_origine
				JOIN activite a ON a.id_activite = ao.id_activite
				WHERE o.id_origine = :idOrigine
				AND a.id_activite = :idActivite
				""", Map.of("idOrigine", idOrigine, "idActivite", idActivite), (result, row) -> new SignalementLigne(
				result.getInt("id_origine"), result.getString("code"), result.getString("type_origine"),
				result.getString("designation"), result.getTimestamp("date_signalement").toLocalDateTime(),
				result.getString("description"),
				result.getInt("id_activite"), result.getString("code_activite"),
				result.getString("designation_activite")))
				.stream()
				.findFirst();
	}

	public record SignalementLigne(Integer id, String code, String type, String designation,
			java.time.LocalDateTime dateSignalement, String description, Integer idActivite, String codeActivite,
			String designationActivite) {
	}

	public record SignalementDetailLigne(Integer id, String code, String type, String designation) {
	}

}
