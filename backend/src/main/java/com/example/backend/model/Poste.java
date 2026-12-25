package com.example.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "poste")
@Getter
@Setter
public class Poste {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_poste")
	private Integer id;

	@Column(name = "nom", nullable = false, length = 150)
	private String nom;

	@Column(name = "actif", nullable = false)
	private boolean actif = true;

}
