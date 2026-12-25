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
@Table(name = "departement")
@Getter
@Setter
public class Departement {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_departement")
	private Integer id;

	@Column(name = "code", nullable = false, unique = true, length = 20)
	private String code;

	@Column(name = "nom", nullable = false, length = 100)
	private String nom;

	@Column(name = "actif", nullable = false)
	private boolean actif = true;

}
