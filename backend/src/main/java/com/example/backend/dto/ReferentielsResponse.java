package com.example.backend.dto;

import java.util.List;

/** Listes de choix du formulaire de création d'un utilisateur. */
public record ReferentielsResponse(List<Option> postes, List<Option> departements, List<OptionService> services) {

	public record Option(Integer id, String nom) {
	}

	public record OptionService(Integer id, String nom, Integer idDepartement) {
	}

}
