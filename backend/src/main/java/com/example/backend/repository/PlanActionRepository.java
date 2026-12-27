package com.example.backend.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class PlanActionRepository {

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
}
