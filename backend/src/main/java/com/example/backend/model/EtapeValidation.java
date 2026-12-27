package com.example.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** Étape d'un circuit de validation. */
@Entity
@Table(name = "etape_validation")
@Getter
@Setter
public class EtapeValidation {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_etape_validation")
	private Integer id;

	@Column(name = "designation", nullable = false)
	private String designation;

	@Column(name = "niveau", nullable = false)
	private int niveau;

	/** Une étape facultative est sautée si personne ne peut décider. */
	@Column(name = "obligatoire", nullable = false)
	private boolean obligatoire = true;

	/** Le décideur peut renvoyer l'activité à l'étape précédente. */
	@Column(name = "retour", nullable = false)
	private boolean retour;

	@Column(name = "actif", nullable = false)
	private boolean actif = true;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_procedure", nullable = false)
	private ProcedureValidation procedure;

	/** Postes dont les titulaires peuvent décider. */
	@ManyToMany
	@JoinTable(name = "etape_validation_decideur", joinColumns = @JoinColumn(name = "id_etape_validation"),
			inverseJoinColumns = @JoinColumn(name = "id_poste"))
	private List<Poste> decideurs = new ArrayList<>();

}
