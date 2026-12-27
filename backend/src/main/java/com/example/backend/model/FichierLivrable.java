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
@Table(name = "fichier_livrable")
@Getter
@Setter
public class FichierLivrable {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_fichier_livrable")
	private Integer id;

	@Column(name = "nom_fichier", nullable = false, length = 255)
	private String nomFichier;

	@Column(name = "nom_original", nullable = false, length = 255)
	private String nomOriginal;

	@Column(name = "chemin_fichier", nullable = false, length = 255)
	private String cheminFichier;

	@Column(name = "version", nullable = false)
	private int version;

	@Column(name = "extension", length = 20)
	private String extension;

	@Column(name = "type_mime", length = 150)
	private String typeMime;

	@Column(name = "taille")
	private Long taille;

	@Column(name = "date_depot", nullable = false, updatable = false)
	private LocalDateTime dateDepot = LocalDateTime.now();

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_utilisateur", nullable = false)
	private Utilisateur utilisateur;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_livrable", nullable = false)
	private Livrable livrable;

}
