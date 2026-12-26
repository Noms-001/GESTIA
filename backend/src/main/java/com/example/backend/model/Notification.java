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

/** Message affiché dans l'application et envoyé par email. */
@Entity
@Table(name = "notification")
@Getter
@Setter
public class Notification {

	/** Valeur de {@code resource} pour une activité. */
	public static final String ACTIVITE = "ACTIVITE";

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_notification")
	private Integer id;

	@Column(name = "titre", nullable = false)
	private String titre;

	@Column(name = "message", nullable = false)
	private String message;

	@Column(name = "date_creation", nullable = false, updatable = false)
	private LocalDateTime dateCreation = LocalDateTime.now();

	@Column(name = "date_lecture")
	private LocalDateTime dateLecture;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "id_priorite")
	private Priorite priorite;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_utilisateur", nullable = false)
	private Utilisateur utilisateur;

	/** Identifiant de l'élément concerné, dont la nature est donnée par {@code resource}. */
	@Column(name = "id_reference")
	private Integer idReference;

	@Column(name = "resource", length = 100)
	private String resource;

}
