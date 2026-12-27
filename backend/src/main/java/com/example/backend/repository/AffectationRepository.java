package com.example.backend.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** Requêtes de lecture et d'écriture sur la table d'affectation existante. */
@Repository
@RequiredArgsConstructor
public class AffectationRepository {

	private final NamedParameterJdbcTemplate jdbc;

	public List<AffectationLigne> lignesAffectation(List<Integer> idsActivites) {
		if (idsActivites.isEmpty()) {
			return List.of();
		}
		return jdbc.query("""
				SELECT af.id_activite, r.code, u.id_utilisateur,
					concat(u.prenom, ' ', u.nom) AS nom_complet,
					af.date_affectation
				FROM affectation af
				JOIN role r ON r.id_role = af.id_role
				JOIN utilisateur u ON u.id_utilisateur = af.id_utilisateur
				WHERE af.date_desaffectation IS NULL
				AND af.id_activite IN (:idsActivites)
				ORDER BY af.id_affectation
				""", Map.of("idsActivites", idsActivites), (result, row) -> new AffectationLigne(
				result.getInt("id_activite"), result.getString("code"), result.getInt("id_utilisateur"),
				result.getString("nom_complet"), result.getTimestamp("date_affectation").toLocalDateTime()));
	}

	public Map<String, Integer> idsRoles(List<String> codes) {
		if (codes.isEmpty()) {
			return Map.of();
		}
		return jdbc.query("SELECT code, id_role FROM role WHERE code IN (:codes) AND actif = TRUE",
				Map.of("codes", codes), (result, row) -> Map.entry(result.getString("code"),
						result.getInt("id_role")))
			.stream()
			.collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
	}

	public boolean estConfirmee(Integer idActivite) {
		Boolean existe = jdbc.queryForObject("""
				SELECT EXISTS (
					SELECT 1 FROM affectation af
					JOIN role r ON r.id_role = af.id_role
					WHERE af.id_activite = :idActivite
					AND af.date_desaffectation IS NULL
					AND r.code IN ('RESPONSABLE', 'SUPPLEANT')
				)
				""", Map.of("idActivite", idActivite), Boolean.class);
		return Boolean.TRUE.equals(existe);
	}

	public boolean estDecideur(Integer idActivite, Integer idUtilisateur) {
		Boolean decideur = jdbc.queryForObject("""
				SELECT EXISTS (
					SELECT 1 FROM validation v
					WHERE v.id_activite = :idActivite
					AND v.id_decideur = :idUtilisateur
					AND v.decision = 'VALIDEE'
				)
				""", Map.of("idActivite", idActivite, "idUtilisateur", idUtilisateur), Boolean.class);
		return Boolean.TRUE.equals(decideur);
	}

	public Set<Integer> activitesDecidees(Integer idUtilisateur, List<Integer> idsActivites) {
		if (idsActivites.isEmpty()) {
			return Set.of();
		}
		return jdbc.query("""
				SELECT DISTINCT id_activite
				FROM validation
				WHERE id_activite IN (:idsActivites)
				AND id_decideur = :idUtilisateur
				AND decision = 'VALIDEE'
				""", Map.of("idsActivites", idsActivites, "idUtilisateur", idUtilisateur),
				(result, row) -> result.getInt("id_activite"))
			.stream()
			.collect(Collectors.toSet());
	}

	public boolean estResponsableOuSuppleant(Integer idActivite, Integer idUtilisateur) {
		Boolean affecteur = jdbc.queryForObject("""
				SELECT EXISTS (
					SELECT 1 FROM affectation af
					JOIN role r ON r.id_role = af.id_role
					WHERE af.id_activite = :idActivite
					AND af.id_utilisateur = :idUtilisateur
					AND af.date_desaffectation IS NULL
					AND r.code IN ('RESPONSABLE', 'SUPPLEANT')
				)
				""", Map.of("idActivite", idActivite, "idUtilisateur", idUtilisateur), Boolean.class);
		return Boolean.TRUE.equals(affecteur);
	}

	public boolean estResponsable(Integer idActivite, Integer idUtilisateur) {
		Boolean responsable = jdbc.queryForObject("""
				SELECT EXISTS (
					SELECT 1 FROM affectation af
					JOIN role r ON r.id_role = af.id_role
					WHERE af.id_activite = :idActivite
					AND af.id_utilisateur = :idUtilisateur
					AND af.date_desaffectation IS NULL
					AND r.code = 'RESPONSABLE'
				)
				""", Map.of("idActivite", idActivite, "idUtilisateur", idUtilisateur), Boolean.class);
		return Boolean.TRUE.equals(responsable);
	}

	public boolean estParticipant(Integer idActivite, Integer idUtilisateur) {
		Boolean participant = jdbc.queryForObject("""
				SELECT EXISTS (
					SELECT 1 FROM affectation af
					JOIN role r ON r.id_role = af.id_role
					WHERE af.id_activite = :idActivite
					AND af.id_utilisateur = :idUtilisateur
					AND af.date_desaffectation IS NULL
					AND r.code = 'PARTICIPANT'
				)
				""", Map.of("idActivite", idActivite, "idUtilisateur", idUtilisateur), Boolean.class);
		return Boolean.TRUE.equals(participant);
	}

	public List<Integer> idsParticipants(Integer idActivite) {
		return jdbc.query("""
				SELECT af.id_utilisateur
				FROM affectation af
				JOIN role r ON r.id_role = af.id_role
				WHERE af.id_activite = :idActivite
				AND af.date_desaffectation IS NULL
				AND r.code = 'PARTICIPANT'
				ORDER BY af.id_affectation
				""", Map.of("idActivite", idActivite), (result, row) -> result.getInt("id_utilisateur"));
	}

	public void desaffecterSousActivites(Integer idActivite) {
		jdbc.update("""
				UPDATE affectation
				SET date_desaffectation = CURRENT_TIMESTAMP
				WHERE date_desaffectation IS NULL
				AND id_activite IN (
					SELECT id_activite FROM activite WHERE id_activite_parent = :idActivite
				)
				""", Map.of("idActivite", idActivite));
	}

	public void desaffecterResponsables(Integer idActivite) {
				jdbc.update("""
						UPDATE affectation af
						SET date_desaffectation = CURRENT_TIMESTAMP
						FROM role r
						WHERE r.id_role = af.id_role
						AND af.date_desaffectation IS NULL
						AND af.id_activite = :idActivite
						AND r.code IN ('RESPONSABLE', 'SUPPLEANT')
						""", Map.of("idActivite", idActivite));
	}

	public void inserer(List<NouvelleAffectation> affectations, Map<String, Integer> roles) {
		if (affectations.isEmpty()) {
			return;
		}
		jdbc.getJdbcTemplate().batchUpdate(
				"INSERT INTO affectation (id_activite, id_utilisateur, id_role) VALUES (?, ?, ?)",
				affectations, affectations.size(), (statement, affectation) -> {
					statement.setInt(1, affectation.idActivite());
					statement.setInt(2, affectation.idUtilisateur());
					statement.setInt(3, roles.get(affectation.codeRole()));
				});
	}

	public record AffectationLigne(Integer idActivite, String codeRole, Integer idUtilisateur, String nomComplet,
			LocalDateTime dateAffectation) {
	}

	public record NouvelleAffectation(Integer idActivite, Integer idUtilisateur, String codeRole) {
	}

}
