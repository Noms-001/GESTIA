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
@Table(name = "type_token")
@Getter
@Setter
public class TypeToken {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_type_token")
	private Integer id;

	@Column(name = "code", nullable = false, unique = true, length = 100)
	private String code;

	@Column(name = "libelle", nullable = false, length = 150)
	private String libelle;

	@Column(name = "description", columnDefinition = "text")
	private String description;

}
