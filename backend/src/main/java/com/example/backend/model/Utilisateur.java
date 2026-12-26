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
@Table(name = "utilisateur")
@Getter
@Setter
public class Utilisateur {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_utilisateur")
	private Integer id;

	@Column(name = "matricule", nullable = false, unique = true, length = 50)
	private String matricule;

	@Column(name = "nom", nullable = false, length = 250)
	private String nom;

	@Column(name = "prenom", nullable = false, length = 250)
	private String prenom;

	@Column(name = "email", nullable = false, length = 100)
	private String email;

	@Column(name = "telephone", length = 20)
	private String telephone;

	/** Hash BCrypt, jamais le mot de passe en clair. */
	@Column(name = "mot_de_passe")
	private String motDePasse;

	@Column(name = "actif", nullable = false)
	private boolean actif = true;

	@Column(name = "date_creation", nullable = false, updatable = false)
	private LocalDateTime dateCreation = LocalDateTime.now();

	@Column(name = "date_desactivation")
	private LocalDateTime dateDesactivation;

	@Column(name = "date_modification")
	private LocalDateTime dateModification;

	@Column(name = "date_derniere_connexion")
	private LocalDateTime dateDerniereConnexion;

	/** Échecs consécutifs depuis la dernière connexion réussie. */
	@Column(name = "nombre_tentatives_connexion", nullable = false)
	private int nombreTentativesConnexion;

	@Column(name = "date_fin_blocage")
	private LocalDateTime dateFinBlocage;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "id_departement")
	private Departement departement;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "id_service")
	private ServiceDepartement service;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_poste", nullable = false)
	private Poste poste;

	public String nomComplet() {
		return prenom + " " + nom;
	}

}
