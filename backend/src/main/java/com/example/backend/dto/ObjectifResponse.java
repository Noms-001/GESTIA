package com.example.backend.dto;

import com.example.backend.model.ObjectifSpecifique;

public record ObjectifResponse(Integer id, String code, String designation, int annee) {

	public static ObjectifResponse depuis(ObjectifSpecifique objectif) {
		return new ObjectifResponse(objectif.getId(), objectif.getCode(), objectif.getDesignation(),
				objectif.getAnnee());
	}

}
