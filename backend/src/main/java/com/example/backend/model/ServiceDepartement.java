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
import lombok.Getter;
import lombok.Setter;

/** Table {@code service}, nommée ainsi pour ne pas être confondue avec {@code @Service}. */
@Entity
@Table(name = "service")
@Getter
@Setter
public class ServiceDepartement {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_service")
	private Integer id;

	@Column(name = "nom", nullable = false, length = 250)
	private String nom;

	@Column(name = "actif", nullable = false)
	private boolean actif = true;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_departement", nullable = false)
	private Departement departement;

}
