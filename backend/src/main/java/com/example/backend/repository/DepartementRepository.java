package com.example.backend.repository;

import com.example.backend.model.Departement;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartementRepository extends JpaRepository<Departement, Integer> {

	List<Departement> findByActifTrueOrderByNom();

}
