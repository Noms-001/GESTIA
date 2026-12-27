package com.example.backend.repository;

import com.example.backend.model.ServiceDepartement;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceDepartementRepository extends JpaRepository<ServiceDepartement, Integer> {

	List<ServiceDepartement> findByActifTrueOrderByNom();

	List<ServiceDepartement> findByDepartementIdAndActifTrueOrderByNom(Integer idDepartement);

}
