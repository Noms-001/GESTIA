package com.example.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** Circuit de validation : une suite d'étapes ordonnées par niveau. */
@Entity
@Table(name = "procedure")
@Getter
@Setter
public class ProcedureValidation {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_procedure")
	private Integer id;

	@Column(name = "designation", nullable = false)
	private String designation;

	@Column(name = "actif", nullable = false)
	private boolean actif = true;

	@OneToMany(mappedBy = "procedure")
	@OrderBy("niveau")
	private List<EtapeValidation> etapes = new ArrayList<>();

}
