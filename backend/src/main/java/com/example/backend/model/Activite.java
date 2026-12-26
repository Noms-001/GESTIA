package com.example.backend.model;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "activite")
@Getter
@Setter
public class Activite {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_activite")
	private Integer id;

	@Column(name = "code", nullable = false, length = 20)
	private String code;

	/** Uniquement pour une activité du PTA. */
	@Column(name = "reference", length = 20)
	private String reference;

	@Column(name = "designation", nullable = false)
	private String designation;

	@Column(name = "pta")
	private boolean pta;

	/** Pour une activité principale, les dates prévues sont déduites de ses sous-activités. */
	@Column(name = "date_debut_prevue")
	private LocalDate dateDebutPrevue;

	@Column(name = "date_fin_prevue")
	private LocalDate dateFinPrevue;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "id_activite_parent")
	private Activite parent;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "id_objectif_specifique")
	private ObjectifSpecifique objectif;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "id_type_activite")
	private TypeActivite type;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "id_site")
	private Site site;

	/** Absente pour une sous-activité. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "id_priorite")
	private Priorite priorite;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_service", nullable = false)
	private ServiceDepartement service;

	@OneToMany(mappedBy = "parent", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("id")
	private List<Activite> sousActivites = new ArrayList<>();

	@OneToMany(mappedBy = "activite", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("id")
	private List<ResultatIntermediaire> resultats = new ArrayList<>();

	@OneToMany(mappedBy = "activite", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("id")
	private List<HistoriqueActivite> historiques = new ArrayList<>();

	@ManyToMany
	@JoinTable(name = "activite_indicateur", joinColumns = @JoinColumn(name = "id_activite"),
			inverseJoinColumns = @JoinColumn(name = "id_indicateur"))
	@OrderBy("code")
	private List<Indicateur> indicateurs = new ArrayList<>();

}
