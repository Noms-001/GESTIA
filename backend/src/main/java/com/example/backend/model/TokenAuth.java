package com.example.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "token_auth")
@Getter
@Setter
public class TokenAuth {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_token_auth")
	private Integer id;

	/** Jamais en clair : empreinte SHA-256 d'un jeton de session, ou hash BCrypt d'un mot de passe. */
	@Column(name = "token", nullable = false, unique = true)
	private String token;

	@Column(name = "date_creation", nullable = false, updatable = false)
	private LocalDateTime dateCreation;

	@Column(name = "date_expiration")
	private LocalDateTime dateExpiration;

	/** Date d'utilisation ou de révocation : le jeton n'est alors plus accepté. */
	@Column(name = "date_utilisation")
	private LocalDateTime dateUtilisation;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_type_token", nullable = false)
	private TypeToken typeToken;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_utilisateur", nullable = false)
	private Utilisateur utilisateur;

}
