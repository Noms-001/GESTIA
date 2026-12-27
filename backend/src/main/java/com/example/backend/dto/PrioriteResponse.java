package com.example.backend.dto;

import com.example.backend.model.Priorite;

public record PrioriteResponse(Integer id, String code, String nom) {

	public static PrioriteResponse depuis(Priorite priorite) {
		return new PrioriteResponse(priorite.getId(), priorite.getCode(), priorite.getLibelle());
	}

}
