package com.example.backend.service;

import com.example.backend.model.Utilisateur;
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

	public void envoyerNouveauMotDePasse(Utilisateur utilisateur, String motDePasse, int validiteMinutes) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(expediteur);
		message.setTo(utilisateur.getEmail().trim());
		message.setSubject("GESTIA : votre nouveau mot de passe");
		message.setText("""
				Bonjour %s %s,

				Voici votre nouveau mot de passe GESTIA :

				%s

				Connectez-vous avant %d minutes pour l'activer : %s/connexion
				Il remplacera alors votre ancien mot de passe.

				Si vous n'êtes pas à l'origine de cette demande, ignorez cet email :
				votre mot de passe actuel reste valable.
				""".formatted(utilisateur.getPrenom(), utilisateur.getNom(), motDePasse, validiteMinutes, urlFrontend));
		mailSender.send(message);
	}

}
