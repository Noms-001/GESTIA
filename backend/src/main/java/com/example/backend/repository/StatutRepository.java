package com.example.backend.repository;

import com.example.backend.model.Statut;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StatutRepository extends JpaRepository<Statut, Integer> {

	Optional<Statut> findByCode(String code);

}
