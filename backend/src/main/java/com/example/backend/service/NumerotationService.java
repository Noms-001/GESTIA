package com.example.backend.service;

import com.example.backend.dto.NumeroResponse;
import com.example.backend.exception.DonneesInvalidesException;
import com.example.backend.model.Activite;
import com.example.backend.model.Departement;
import com.example.backend.model.ObjectifSpecifique;
import com.example.backend.model.ServiceDepartement;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Codes des activités, sous-activités et objectifs. Les méthodes {@code prevoir}
 * proposent le prochain code sans le réserver ; les méthodes {@code attribuer} le consomment.
 */
@Service
@RequiredArgsConstructor
public class NumerotationService {

	/** Longueur des colonnes de code et de référence. */
	private static final int LONGUEUR_MAX = 20;

	private final JdbcTemplate jdbcTemplate;

	public NumeroResponse prevoirActivite(ServiceDepartement service, int annee, ObjectifSpecifique objectif) {
		return numeroActivite(annee, objectif, prochain(cleActivite(service, annee, objectif)));
	}

	/** Sans objectif, l'activité est hors PTA. Le code est unique dans le service. */
	@Transactional(propagation = Propagation.MANDATORY)
	public NumeroResponse attribuerActivite(ServiceDepartement service, int annee, ObjectifSpecifique objectif) {
		return numeroActivite(annee, objectif, consommer(cleActivite(service, annee, objectif)));
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public String attribuerSousActivite(Activite parent) {
		return codeSousActivite(parent.getCode(), consommer(cleSousActivite(parent)));
	}

	/** Code d'une sous-activité existante après un changement de code de son activité. */
	public String renommerSousActivite(Activite sousActivite, String codeParent) {
		return codeSousActivite(codeParent, dernierNumero(sousActivite.getCode(), '-'));
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void oublierSousActivites(Activite parent) {
		jdbcTemplate.update("DELETE FROM code_sequence WHERE cle = ?", cleSousActivite(parent));
	}

	public String prevoirObjectif(Departement departement, int annee) {
		return codeObjectif(departement, prochain(cleObjectif(departement, annee)));
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public String attribuerObjectif(Departement departement, int annee) {
		return codeObjectif(departement, consommer(cleObjectif(departement, annee)));
	}

	/** L'année n'est pas enregistrée à part : elle fait partie du code (A-2026-001). */
	public int annee(Activite activite) {
		return Integer.parseInt(activite.getCode().split("-")[1]);
	}

	private NumeroResponse numeroActivite(int annee, ObjectifSpecifique objectif, int numero) {
		if (objectif == null) {
			return new NumeroResponse(verifier("A-%d-%03d".formatted(annee, numero)), null);
		}
		int numeroObjectif = dernierNumero(objectif.getCode(), '/');
		return new NumeroResponse(verifier("A-%d-%03d-%03d".formatted(annee, numeroObjectif, numero)),
				verifier(objectif.getCode() + "_" + numero));
	}

	private String codeSousActivite(String codeParent, int numero) {
		return verifier("S%s-%03d".formatted(codeParent, numero));
	}

	private String codeObjectif(Departement departement, int numero) {
		return verifier("DTS" + departement.getCode() + "/" + numero);
	}

	private String cleActivite(ServiceDepartement service, int annee, ObjectifSpecifique objectif) {
		return objectif == null ? "ACTIVITE-%d-%d".formatted(service.getId(), annee)
				: "ACTIVITE-PTA-%d-%d".formatted(service.getId(), objectif.getId());
	}

	private String cleSousActivite(Activite parent) {
		return "SOUS-ACTIVITE-" + parent.getId();
	}

	private String cleObjectif(Departement departement, int annee) {
		return "OBJECTIF-%d-%d".formatted(departement.getId(), annee);
	}

	private int dernierNumero(String code, char separateur) {
		return Integer.parseInt(code.substring(code.lastIndexOf(separateur) + 1));
	}

	private String verifier(String code) {
		if (code.length() > LONGUEUR_MAX) {
			throw new DonneesInvalidesException("Le code %s dépasse %d caractères.".formatted(code, LONGUEUR_MAX));
		}
		return code;
	}

	private int prochain(String cle) {
		List<Integer> numeros = jdbcTemplate.queryForList("SELECT dernier_numero FROM code_sequence WHERE cle = ?",
				Integer.class, cle);
		return numeros.isEmpty() ? 1 : numeros.getFirst() + 1;
	}

	/** La ligne reste verrouillée jusqu'à la fin de la transaction : pas de doublon possible. */
	private int consommer(String cle) {
		return jdbcTemplate.queryForObject("""
				INSERT INTO code_sequence (cle, dernier_numero) VALUES (?, 1)
				ON CONFLICT (cle) DO UPDATE SET dernier_numero = code_sequence.dernier_numero + 1
				RETURNING dernier_numero
				""", Integer.class, cle);
	}

}
