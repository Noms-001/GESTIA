package com.example.backend.dto;

import com.example.backend.model.Indicateur;
import com.example.backend.model.TypeIndicateur;

public record IndicateurResponse(Integer id, String code, String designation, TypeIndicateur type) {

	public static IndicateurResponse depuis(Indicateur indicateur) {
		return new IndicateurResponse(indicateur.getId(), indicateur.getCode(), indicateur.getDesignation(),
				indicateur.getType());
	}

}
