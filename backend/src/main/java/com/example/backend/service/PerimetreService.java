package com.example.backend.service;

import com.example.backend.exception.DonneesInvalidesException;
import com.example.backend.exception.SessionInvalideException;
import com.example.backend.model.ServiceDepartement;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.ServiceDepartementRepository;
import com.example.backend.repository.UtilisateurRepository;
import java.time.Year;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Services et années sur lesquels l'utilisateur connecté peut créer des données. */
@Service
@RequiredArgsConstructor
public class PerimetreService {

	private final UtilisateurRepository utilisateurRepository;

	private final ServiceDepartementRepository serviceDepartementRepository;

	public Utilisateur utilisateur(String matricule) {
		return utilisateurRepository.findByMatricule(matricule).orElseThrow(SessionInvalideException::new);
	}

	/** Son service, sinon ceux de son département, sinon tous. */
	public List<ServiceDepartement> servicesAutorises(Utilisateur utilisateur) {
		if (utilisateur.getService() != null) {
			return List.of(utilisateur.getService());
		}
		if (utilisateur.getDepartement() != null) {
			return serviceDepartementRepository
				.findByDepartementIdAndActifTrueOrderByNom(utilisateur.getDepartement().getId());
		}
		return serviceDepartementRepository.findByActifTrueOrderByNom();
	}

	public ServiceDepartement serviceAutorise(Utilisateur utilisateur, Integer idService) {
		if (idService == null) {
			throw new DonneesInvalidesException("Le service est obligatoire.");
		}
		return servicesAutorises(utilisateur).stream()
			.filter(service -> service.getId().equals(idService))
			.findFirst()
			.orElseThrow(() -> new DonneesInvalidesException("Le service sélectionné n'est pas disponible."));
	}

	/** L'année suivante est ouverte pour préparer son PTA. */
	public List<Integer> anneesAutorisees() {
		int annee = Year.now().getValue();
		return List.of(annee, annee + 1);
	}

	public void verifierAnnee(int annee) {
		if (!anneesAutorisees().contains(annee)) {
			throw new DonneesInvalidesException("L'année sélectionnée n'est pas disponible.");
		}
	}

}
