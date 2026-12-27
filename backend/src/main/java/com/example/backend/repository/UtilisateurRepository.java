package com.example.backend.repository;

import com.example.backend.model.Utilisateur;
import jakarta.persistence.LockModeType;
import java.util.Collection;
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

	List<Utilisateur> findByServiceIdOrderByNomAscPrenomAsc(Integer idService);

	@Query("""
			select u from Utilisateur u
			left join u.service service
			left join u.departement departement
			where u.actif = true
			and (service.id = :idService
				or (service is null and (departement.id = :idDepartement or departement is null)))
			order by u.nom, u.prenom
			""")
	List<Utilisateur> findAffectables(@Param("idService") Integer idService,
			@Param("idDepartement") Integer idDepartement);

	@Query("""
			select u from Utilisateur u
			where u.service.id in :idServices
			order by u.service.nom, u.nom, u.prenom
			""")
	List<Utilisateur> findParServices(@Param("idServices") Collection<Integer> idServices);

	Optional<Utilisateur> findByMatricule(String matricule);

	/**
	 * Titulaires actifs d'un poste décideur de l'étape, dont le périmètre contient le service :
	 * leur service, sinon leur département, sinon tous (voir PerimetreService).
	 */
	@Query("""
			select u from Utilisateur u
			where u.actif = true
			and exists (select 1 from EtapeValidation e join e.decideurs p where e.id = :idEtape and p = u.poste)
			and (u.service.id = :idService
				or (u.service.id is null and (u.departement.id = :idDepartement or u.departement.id is null)))
			order by u.id
			""")
	List<Utilisateur> findDecideurs(@Param("idEtape") Integer idEtape, @Param("idService") Integer idService,
			@Param("idDepartement") Integer idDepartement);

	boolean existsByMatricule(String matricule);

	boolean existsByEmailIgnoreCase(String email);

	boolean existsByMatriculeAndActifTrue(String matricule);

}
