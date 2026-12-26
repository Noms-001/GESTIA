package com.example.backend.repository;

import com.example.backend.model.ProcedureValidation;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcedureValidationRepository extends JpaRepository<ProcedureValidation, Integer> {

	Optional<ProcedureValidation> findFirstByActifTrueOrderById();

}
