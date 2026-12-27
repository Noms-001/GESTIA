package com.example.backend.dto;

import java.time.LocalDate;
import java.util.List;

/** Activités affectées que l'utilisateur peut lancer ou suivre. */
public record DemarragesResponse(List<ActiviteDemarrage> activites) {

	public record ActiviteDemarrage(Integer id, String code, String designation, String codeStatut,
			String statut, LocalDate dateDebutReelle, String responsable, String suppleant,
			List<String> participants, boolean peutGerer, boolean peutDemarrer, String raisonDemarrage,
			List<SousActiviteDemarrage> sousActivites) {
	}

	public record SousActiviteDemarrage(Integer id, String code, String designation, LocalDate dateDebutPrevue,
			LocalDate dateDebutReelle, List<String> participants, boolean peutDemarrer) {
	}

}
