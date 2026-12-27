package com.example.backend.repository;

import com.example.backend.model.FichierLivrable;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FichierLivrableRepository extends JpaRepository<FichierLivrable, Integer> {

	@Query("""
			select f from FichierLivrable f
			join fetch f.livrable l
			join fetch l.activite a
			join fetch a.parent p
			where f.id = :idFichier
			and l.activite.id = :idSousActivite
			and p.id = :idActivite
			""")
	Optional<FichierLivrable> findPourTelechargement(@Param("idActivite") Integer idActivite,
			@Param("idSousActivite") Integer idSousActivite, @Param("idFichier") Integer idFichier);

}
