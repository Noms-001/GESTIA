package com.example.backend.dto;

/** Responsable et suppléant à mettre à jour sur une activité déjà affectée. */
public record ModifierResponsablesRequest(Integer idResponsable, Integer idSuppleant) {

}
