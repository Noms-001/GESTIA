package com.example.backend.repository;

import com.example.backend.model.Indicateur;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IndicateurRepository extends JpaRepository<Indicateur, Integer> {

	List<Indicateur> findByActifTrueOrderByCode();

}
