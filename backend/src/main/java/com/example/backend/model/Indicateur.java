package com.example.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "indicateur")
@Getter
@Setter
public class Indicateur {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_indicateur")
	private Integer id;

	@Column(name = "code", nullable = false, unique = true, length = 50)
	private String code;

	@Column(name = "designation", nullable = false)
	private String designation;

	@Enumerated(EnumType.STRING)
	@Column(name = "type_indicateur", nullable = false, length = 20)
	private TypeIndicateur type;

	@Column(name = "actif", nullable = false)
	private boolean actif = true;

}
