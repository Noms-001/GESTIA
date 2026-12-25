package com.example.backend.dto;

import com.example.backend.model.Departement;
import com.example.backend.model.ServiceDepartement;
import com.example.backend.model.Utilisateur;

public record UtilisateurResponse(Integer id, String matricule, String nom, String prenom, String email,
		String telephone, boolean actif, String poste, String departement, String service) {

	public static UtilisateurResponse depuis(Utilisateur utilisateur) {
		Departement departement = utilisateur.getDepartement();
		ServiceDepartement service = utilisateur.getService();
		return new UtilisateurResponse(utilisateur.getId(), utilisateur.getMatricule(), utilisateur.getNom(),
				utilisateur.getPrenom(), utilisateur.getEmail(), utilisateur.getTelephone(), utilisateur.isActif(),
				utilisateur.getPoste().getNom(), departement != null ? departement.getNom() : null,
				service != null ? service.getNom() : null);
	}

}
