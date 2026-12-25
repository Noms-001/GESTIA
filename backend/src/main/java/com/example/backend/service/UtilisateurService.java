package com.example.backend.service;

import com.example.backend.dto.CreationUtilisateurRequest;
import com.example.backend.dto.UtilisateurResponse;
import com.example.backend.exception.ConflitException;
import com.example.backend.exception.DonneesInvalidesException;
import com.example.backend.exception.EnvoiEmailException;
import com.example.backend.exception.RessourceIntrouvableException;
import com.example.backend.model.Departement;
import com.example.backend.model.Poste;
import com.example.backend.model.ServiceDepartement;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.DepartementRepository;
import com.example.backend.repository.PosteRepository;
import com.example.backend.repository.ServiceDepartementRepository;
import com.example.backend.repository.UtilisateurRepository;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UtilisateurService {

	private final UtilisateurRepository utilisateurRepository;

	private final PosteRepository posteRepository;

	private final DepartementRepository departementRepository;

	private final ServiceDepartementRepository serviceDepartementRepository;

	private final TentativeConnexionService tentativeConnexionService;

	private final TokenAuthService tokenAuthService;

	private final EmailService emailService;

	private final GenerateurMotDePasse generateurMotDePasse;

	private final PasswordEncoder passwordEncoder;

	@Transactional(readOnly = true)
	public List<UtilisateurResponse> lister() {
		return utilisateurRepository.findAllByOrderByNomAscPrenomAsc()
			.stream()
			.map(UtilisateurResponse::depuis)
			.toList();
	}

	/** Le compte est créé inactif et sans mot de passe : celui-ci est généré à l'activation. */
	@Transactional
	public UtilisateurResponse creer(CreationUtilisateurRequest requete) {
		String matricule = requete.matricule().trim();
		String email = requete.email().trim();
		if (utilisateurRepository.existsByMatricule(matricule)) {
			throw new ConflitException("Ce matricule est déjà utilisé.");
		}
		if (utilisateurRepository.existsByEmailIgnoreCase(email)) {
			throw new ConflitException("Cet email est déjà utilisé.");
		}

		Utilisateur utilisateur = new Utilisateur();
		utilisateur.setMatricule(matricule);
		utilisateur.setNom(requete.nom().trim());
		utilisateur.setPrenom(requete.prenom().trim());
		utilisateur.setEmail(email);
		utilisateur.setTelephone(
				requete.telephone() == null || requete.telephone().isBlank() ? null : requete.telephone().trim());
		utilisateur.setActif(false);
		utilisateur.setPoste(posteRepository.findById(requete.idPoste())
			.filter(Poste::isActif)
			.orElseThrow(() -> new DonneesInvalidesException("Le poste sélectionné n'est pas disponible.")));
		affecterOrganisation(utilisateur, requete.idDepartement(), requete.idService());
		return UtilisateurResponse.depuis(utilisateurRepository.save(utilisateur));
	}

	/**
	 * Active le compte et envoie ses identifiants par email. Un nouveau mot de passe est généré
	 * à chaque activation, l'ancien n'étant connu que par son hash. Si l'envoi échoue,
	 * l'activation est annulée.
	 */
	@Transactional
	public UtilisateurResponse activer(Integer id) {
		Utilisateur utilisateur = trouverPourModification(id);
		if (utilisateur.isActif()) {
			throw new ConflitException("Ce compte est déjà actif.");
		}

		String motDePasse = generateurMotDePasse.generer();
		utilisateur.setMotDePasse(passwordEncoder.encode(motDePasse));
		utilisateur.setActif(true);
		utilisateur.setDateDesactivation(null);
		utilisateur.setDateModification(LocalDateTime.now());
		tentativeConnexionService.reinitialiser(utilisateur);
		// L'email ne part que si la base accepte la modification.
		utilisateurRepository.flush();

		try {
			emailService.envoyerIdentifiants(utilisateur, motDePasse);
		}
		catch (MailException exception) {
			throw new EnvoiEmailException("L'email n'a pas pu être envoyé : le compte reste inactif.", exception);
		}
		return UtilisateurResponse.depuis(utilisateur);
	}

	@Transactional
	public UtilisateurResponse desactiver(Integer id, String matriculeConnecte) {
		Utilisateur utilisateur = trouverPourModification(id);
		if (utilisateur.getMatricule().equals(matriculeConnecte)) {
			throw new ConflitException("Vous ne pouvez pas désactiver votre propre compte.");
		}
		if (!utilisateur.isActif()) {
			throw new ConflitException("Ce compte est déjà inactif.");
		}

		LocalDateTime maintenant = LocalDateTime.now();
		utilisateur.setActif(false);
		utilisateur.setDateDesactivation(maintenant);
		utilisateur.setDateModification(maintenant);
		tokenAuthService.revoquerTousLesAcces(utilisateur);
		return UtilisateurResponse.depuis(utilisateur);
	}

	private Utilisateur trouverPourModification(Integer id) {
		return utilisateurRepository.findByIdPourModification(id)
			.orElseThrow(() -> new RessourceIntrouvableException("Cet utilisateur n'existe pas."));
	}

	/** Le service, s'il est fourni, doit appartenir au département choisi. */
	private void affecterOrganisation(Utilisateur utilisateur, Integer idDepartement, Integer idService) {
		if (idDepartement != null) {
			utilisateur.setDepartement(departementRepository.findById(idDepartement)
				.filter(Departement::isActif)
				.orElseThrow(() -> new DonneesInvalidesException("Le département sélectionné n'est pas disponible.")));
		}
		if (idService != null) {
			utilisateur.setService(serviceDepartementRepository.findById(idService)
				.filter(ServiceDepartement::isActif)
				.filter(service -> service.getDepartement().getId().equals(idDepartement))
				.orElseThrow(() -> new DonneesInvalidesException(
						"Le service sélectionné n'est pas disponible dans ce département.")));
		}
	}

}
