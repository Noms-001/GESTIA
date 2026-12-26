package com.example.backend.dto;

import com.example.backend.model.Notification;
import java.time.LocalDateTime;
import java.util.List;

/** Dernières notifications, et ce que le menu doit signaler à l'utilisateur. */
public record NotificationsResponse(List<Element> notifications, long nonLues, boolean decideur, int aValider) {

	/** {@code idActivite} est nul si la notification ne concerne pas une activité. */
	public record Element(Integer id, String titre, String message, LocalDateTime dateCreation, boolean lue,
			Integer idActivite) {

		public static Element depuis(Notification notification) {
			return new Element(notification.getId(), notification.getTitre(), notification.getMessage(),
					notification.getDateCreation(), notification.getDateLecture() != null,
					Notification.ACTIVITE.equals(notification.getResource()) ? notification.getIdReference() : null);
		}

	}

}
