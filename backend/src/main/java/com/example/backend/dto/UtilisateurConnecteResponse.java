package com.example.backend.dto;

import com.example.backend.model.Utilisateur;

public record UtilisateurConnecteResponse(Integer id, String matricule, String nom, String prenom, String email) {

	public static UtilisateurConnecteResponse depuis(Utilisateur utilisateur) {
		return new UtilisateurConnecteResponse(utilisateur.getId(), utilisateur.getMatricule(), utilisateur.getNom(),
				utilisateur.getPrenom(), utilisateur.getEmail());
	}

}
