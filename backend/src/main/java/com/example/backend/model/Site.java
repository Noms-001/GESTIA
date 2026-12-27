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
@Table(name = "site")
@Getter
@Setter
public class Site {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_site")
	private Integer id;

	@Column(name = "nom", nullable = false, length = 100)
	private String nom;

	@Column(name = "actif", nullable = false)
	private boolean actif = true;

}
