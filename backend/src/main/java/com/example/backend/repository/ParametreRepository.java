package com.example.backend.repository;

import com.example.backend.model.Parametre;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParametreRepository extends JpaRepository<Parametre, Integer> {

	Optional<Parametre> findByCodeAndActifTrue(String code);

}
