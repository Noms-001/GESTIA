package com.example.backend.service;

import com.example.backend.model.Utilisateur;
import com.example.backend.security.Espace;
import com.example.backend.service.NotificationService.EmailNotification;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

	private final JavaMailSender mailSender;

	private final String expediteur;

	private final String urlFrontend;

	public EmailService(JavaMailSender mailSender, @Value("${app.mail.expediteur}") String expediteur,
			@Value("${app.frontend.url}") String urlFrontend) {
		this.mailSender = mailSender;
		this.expediteur = expediteur;
		this.urlFrontend = urlFrontend;
	}

	public void envoyerNouveauMotDePasse(Utilisateur utilisateur, String motDePasse, int validiteMinutes,
			Espace espace) {
		envoyer(utilisateur, "GESTIA : votre nouveau mot de passe", """
				Bonjour %s %s,

				Voici votre nouveau mot de passe GESTIA :

				%s

				Connectez-vous avant %d minutes pour l'activer : %s
				Il remplacera alors votre ancien mot de passe.

				Si vous n'êtes pas à l'origine de cette demande, ignorez cet email :
				votre mot de passe actuel reste valable.
				""".formatted(utilisateur.getPrenom(), utilisateur.getNom(), motDePasse, validiteMinutes,
				lienConnexion(espace)));
	}

	/** Envoyé à l'activation d'un compte. */
	public void envoyerIdentifiants(Utilisateur utilisateur, String motDePasse) {
		envoyer(utilisateur, "GESTIA : votre compte est activé", """
				Bonjour %s %s,

				Votre compte GESTIA est activé. Voici vos identifiants :

				Matricule : %s
				Mot de passe : %s

				Connectez-vous ici : %s
				""".formatted(utilisateur.getPrenom(), utilisateur.getNom(), utilisateur.getMatricule(), motDePasse,
				lienConnexion(Espace.PRO)));
	}

	public void envoyerNotification(EmailNotification notification) {
		envoyer(notification.email(), "GESTIA : " + notification.titre(), """
				Bonjour %s,

				%s

				Voir l'activité : %s/%s/activites/%d
				""".formatted(notification.nom(), notification.message(), urlFrontend, Espace.PRO.chemin(),
				notification.idActivite()));
	}

	private String lienConnexion(Espace espace) {
		return urlFrontend + "/" + espace.chemin() + "/connexion";
	}

	private void envoyer(Utilisateur destinataire, String sujet, String texte) {
		envoyer(destinataire.getEmail(), sujet, texte);
	}

	private void envoyer(String email, String sujet, String texte) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(expediteur);
		message.setTo(email.trim());
		message.setSubject(sujet);
		message.setText(texte);
		mailSender.send(message);
	}

}
