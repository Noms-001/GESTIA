package com.example.backend.repository;

import com.example.backend.model.AvancementActivite;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AvancementActiviteRepository extends JpaRepository<AvancementActivite, Integer> {

	@Query("""
			select a from AvancementActivite a
			join fetch a.statut
			join fetch a.utilisateur
			where a.activite.id in :idsActivites
			and a.id = (
				select max(dernier.id) from AvancementActivite dernier
				where dernier.activite.id = a.activite.id
			)
			""")
	List<AvancementActivite> findDerniersParActivites(@Param("idsActivites") Collection<Integer> idsActivites);

}
