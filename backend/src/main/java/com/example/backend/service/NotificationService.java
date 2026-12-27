package com.example.backend.service;

import com.example.backend.dto.NotificationsResponse;
import com.example.backend.model.Activite;
import com.example.backend.model.Notification;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.NotificationRepository;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Notifications de l'application, doublées d'un email. */
@Service
@RequiredArgsConstructor
public class NotificationService {

	private final NotificationRepository notificationRepository;

	private final ApplicationEventPublisher evenements;

	/** L'email part après l'enregistrement, sans faire attendre l'utilisateur (voir EnvoiNotifications). */
	@Transactional
	public void notifier(Collection<Utilisateur> destinataires, Activite activite, String titre, String message) {
		List<EmailNotification> emails = destinataires.stream().filter(Utilisateur::isActif).map(destinataire -> {
			Notification notification = new Notification();
			notification.setTitre(titre);
			notification.setMessage(message);
			notification.setPriorite(activite.getPriorite());
			notification.setUtilisateur(destinataire);
			notification.setResource(Notification.ACTIVITE);
			notification.setIdReference(activite.getId());
			notificationRepository.save(notification);
			return new EmailNotification(notification.getId(), destinataire.getEmail(), destinataire.nomComplet(),
					titre, message, activite.getId());
		}).toList();
		evenements.publishEvent(new NotificationsCreees(emails));
	}

	@Transactional(readOnly = true)
	public List<NotificationsResponse.Element> lister(String matricule) {
		return notificationRepository.findTop20ByUtilisateurMatriculeOrderByIdDesc(matricule)
			.stream()
			.map(NotificationsResponse.Element::depuis)
			.toList();
	}

	@Transactional(readOnly = true)
	public long compterNonLues(String matricule) {
		return notificationRepository.countByUtilisateurMatriculeAndDateLectureIsNull(matricule);
	}

	/** Sans identifiant, toutes les notifications de l'utilisateur sont marquées. */
	@Transactional
	public void marquerLues(String matricule, Integer id) {
		notificationRepository.marquerLues(matricule, id);
	}

	public record NotificationsCreees(List<EmailNotification> emails) {
	}

	public record EmailNotification(Integer idNotification, String email, String nom, String titre, String message,
			Integer idActivite) {
	}

}
