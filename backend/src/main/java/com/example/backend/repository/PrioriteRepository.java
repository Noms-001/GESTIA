package com.example.backend.repository;

import com.example.backend.model.Priorite;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PrioriteRepository extends JpaRepository<Priorite, Integer> {

	List<Priorite> findByActifTrueOrderByOrdre();

}
