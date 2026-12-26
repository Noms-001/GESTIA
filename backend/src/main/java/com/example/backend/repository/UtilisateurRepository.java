package com.example.backend.repository;

import com.example.backend.model.Utilisateur;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Integer> {

	/** Verrouille la ligne : des essais simultanés ne peuvent pas contourner la limite. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select u from Utilisateur u where u.matricule = :matricule")
	Optional<Utilisateur> findByMatriculePourConnexion(@Param("matricule") String matricule);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select u from Utilisateur u where u.id = :id")
	Optional<Utilisateur> findByIdPourModification(@Param("id") Integer id);

	@EntityGraph(attributePaths = { "poste", "departement", "service" })
	List<Utilisateur> findAllByOrderByNomAscPrenomAsc();

	Optional<Utilisateur> findByMatricule(String matricule);

	boolean existsByMatricule(String matricule);

	boolean existsByEmailIgnoreCase(String email);

	boolean existsByMatriculeAndActifTrue(String matricule);

}
