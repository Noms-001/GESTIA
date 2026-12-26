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
@Table(name = "priorite")
@Getter
@Setter
public class Priorite {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_priorite")
	private Integer id;

	@Column(name = "code", nullable = false, unique = true, length = 50)
	private String code;

	@Column(name = "libelle", nullable = false, length = 100)
	private String libelle;

	/** Rang dans les listes : 1 pour la plus urgente. */
	@Column(name = "ordre", nullable = false, unique = true)
	private int ordre;

	@Column(name = "actif", nullable = false)
	private boolean actif = true;

}
