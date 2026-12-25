package com.example.backend.repository;

import com.example.backend.model.TypeToken;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TypeTokenRepository extends JpaRepository<TypeToken, Integer> {

	Optional<TypeToken> findByCode(String code);

}
