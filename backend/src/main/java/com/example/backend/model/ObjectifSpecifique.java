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
@Table(name = "objectif_specifique")
@Getter
@Setter
public class ObjectifSpecifique {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_objectif_specifique")
	private Integer id;

	/** DTS + code du département + "/" + numéro, par exemple DTSTSS/1. */
	@Column(name = "code", nullable = false, length = 20)
	private String code;

	@Column(name = "designation", nullable = false)
	private String designation;

	@Column(name = "annee", nullable = false)
	private int annee;

	@Column(name = "date_creation", nullable = false, updatable = false)
	private LocalDateTime dateCreation = LocalDateTime.now();

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_departement", nullable = false)
	private Departement departement;

}
