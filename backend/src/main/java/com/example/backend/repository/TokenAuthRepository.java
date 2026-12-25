package com.example.backend.repository;

import com.example.backend.model.TokenAuth;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TokenAuthRepository extends JpaRepository<TokenAuth, Integer> {

	Optional<TokenAuth> findByTokenAndTypeTokenCode(String token, String codeTypeToken);

}
