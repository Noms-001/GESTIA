package com.example.backend.repository;

import com.example.backend.model.TypeActivite;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TypeActiviteRepository extends JpaRepository<TypeActivite, Integer> {

	List<TypeActivite> findByActifTrueOrderByDesignation();

}
