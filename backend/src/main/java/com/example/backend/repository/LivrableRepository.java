package com.example.backend.repository;

import com.example.backend.model.Livrable;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LivrableRepository extends JpaRepository<Livrable, Integer> {

	@Query("""
			select distinct l from Livrable l
			left join fetch l.fichiers f
			left join fetch f.utilisateur
			where l.activite.id = :idSousActivite
			order by l.id
			""")
	List<Livrable> findParSousActiviteAvecFichiers(@Param("idSousActivite") Integer idSousActivite);

}
