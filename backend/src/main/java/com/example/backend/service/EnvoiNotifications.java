package com.example.backend.service;

import com.example.backend.service.NotificationService.EmailNotification;
import com.example.backend.service.NotificationService.NotificationsCreees;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Envoie les emails des notifications une fois celles-ci enregistrées. */
@Component
@RequiredArgsConstructor
@Slf4j
public class EnvoiNotifications {

	private final EmailService emailService;

	private final JdbcTemplate jdbcTemplate;

	/** Un échec n'annule pas la décision : la notification reste visible dans l'application. */
	@Async
	@TransactionalEventListener
	public void envoyer(NotificationsCreees evenement) {
		for (EmailNotification email : evenement.emails()) {
			boolean envoye = false;
			try {
				emailService.envoyerNotification(email);
				envoye = true;
			}
			catch (MailException exception) {
				log.error("Échec de l'email de la notification {}", email.idNotification(), exception);
			}
			jdbcTemplate.update("""
					UPDATE notification SET nombre_tentatives_email = nombre_tentatives_email + 1,
						date_envoi_email = CASE WHEN ? THEN CURRENT_TIMESTAMP END
					WHERE id_notification = ?""", envoye, email.idNotification());
		}
	}

}
