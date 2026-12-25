package com.example.backend.exception;

/** Les données sont bien formées mais incohérentes. */
public class DonneesInvalidesException extends RuntimeException {

	public DonneesInvalidesException(String message) {
		super(message);
	}

}
