package com.example.backend.repository;

import com.example.backend.model.ObjectifSpecifique;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ObjectifSpecifiqueRepository extends JpaRepository<ObjectifSpecifique, Integer> {

	List<ObjectifSpecifique> findByDepartementIdAndAnneeOrderById(Integer idDepartement, int annee);

}
