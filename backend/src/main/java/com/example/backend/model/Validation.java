package com.example.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Passage d'une activité par une étape : en attente, puis décidée. */
@Entity
@Table(name = "validation")
@Getter
@Setter
public class Validation {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_validation")
	private Integer id;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.NAMED_ENUM)
	@Column(name = "decision", nullable = false, columnDefinition = "decision_validation")
	private DecisionValidation decision = DecisionValidation.EN_ATTENTE_VALIDATION;

	@Column(name = "commentaire")
	private String commentaire;

	@Column(name = "date_demande", nullable = false, updatable = false)
	private LocalDateTime dateDemande = LocalDateTime.now();

	@Column(name = "date_decision")
	private LocalDateTime dateDecision;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_activite", nullable = false)
	private Activite activite;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_etape_validation", nullable = false)
	private EtapeValidation etape;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_demandeur", nullable = false)
	private Utilisateur demandeur;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "id_decideur")
	private Utilisateur decideur;

}
