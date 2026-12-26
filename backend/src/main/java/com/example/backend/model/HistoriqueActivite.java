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

/**
 * Changements de statut d'une activité : la première ligne désigne son créateur, la dernière
 * son statut actuel.
 */
@Entity
@Table(name = "historique_activite")
@Getter
@Setter
public class HistoriqueActivite {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_historique_activite")
	private Integer id;

	@Column(name = "commentaire")
	private String commentaire;

	@Column(name = "date_changement", nullable = false, updatable = false)
	private LocalDateTime dateChangement = LocalDateTime.now();

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_utilisateur", nullable = false)
	private Utilisateur utilisateur;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_statut", nullable = false)
	private Statut statut;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_activite", nullable = false)
	private Activite activite;

}
