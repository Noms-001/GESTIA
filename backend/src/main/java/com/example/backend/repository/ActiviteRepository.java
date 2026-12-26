package com.example.backend.repository;

import com.example.backend.model.Activite;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ActiviteRepository extends JpaRepository<Activite, Integer> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from Activite a where a.id = :id")
	Optional<Activite> findByIdPourModification(@Param("id") Integer id);

	/** Activités principales créées par l'utilisateur et dont le statut actuel est celui demandé. */
	@Query("""
			select a from Activite a
			join fetch a.service
			left join fetch a.type
			where a.parent is null
			and exists (
				select 1 from HistoriqueActivite creation
				where creation.activite = a and creation.utilisateur.matricule = :matricule
				and creation.id = (select min(h.id) from HistoriqueActivite h where h.activite = a))
			and exists (
				select 1 from HistoriqueActivite actuel
				where actuel.activite = a and actuel.statut.code = :statut
				and actuel.id = (select max(h.id) from HistoriqueActivite h where h.activite = a))
			order by a.id desc
			""")
	List<Activite> findParCreateurEtStatut(@Param("matricule") String matricule, @Param("statut") String statut);

}
