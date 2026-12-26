package com.example.backend.repository;

import com.example.backend.model.EtapeValidation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EtapeValidationRepository extends JpaRepository<EtapeValidation, Integer> {

	@Query("""
			select count(e) > 0 from EtapeValidation e join e.decideurs p
			where p.id = :idPoste and e.actif = true and e.procedure.actif = true
			""")
	boolean existsPourPoste(@Param("idPoste") Integer idPoste);

}
