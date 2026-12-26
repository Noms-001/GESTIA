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
@Table(name = "type_activite")
@Getter
@Setter
public class TypeActivite {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_type_activite")
	private Integer id;

	@Column(name = "designation", nullable = false, length = 100)
	private String designation;

	@Column(name = "actif", nullable = false)
	private boolean actif = true;

}
