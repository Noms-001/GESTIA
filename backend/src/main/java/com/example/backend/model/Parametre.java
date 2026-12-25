package com.example.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "parametre")
@Getter
@Setter
public class Parametre {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_parametre")
	private Integer id;

	@Column(name = "code", nullable = false, unique = true, length = 100)
	private String code;

	@Column(name = "designation", nullable = false)
	private String designation;

	@Column(name = "valeur", nullable = false, columnDefinition = "text")
	private String valeur;

	@Column(name = "type_valeur", nullable = false, length = 30)
	private String typeValeur;

	@Column(name = "description", columnDefinition = "text")
	private String description;

	@Column(name = "categorie", length = 100)
	private String categorie;

	@Column(name = "modifiable", nullable = false)
	private boolean modifiable = true;

	@Column(name = "actif", nullable = false)
	private boolean actif = true;

	@Column(name = "date_creation", nullable = false, updatable = false)
	private LocalDateTime dateCreation = LocalDateTime.now();

	@Column(name = "date_modification")
	private LocalDateTime dateModification;

	@Column(name = "date_desactivation")
	private LocalDateTime dateDesactivation;

	@Column(name = "id_utilisateur_modification")
	private Integer idUtilisateurModification;

}
