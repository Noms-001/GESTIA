package com.example.backend.service;

import com.example.backend.dto.ActiviteResponse;
import com.example.backend.dto.SignalementActiviteOption;
import com.example.backend.dto.SignalementActiviteLieeResponse;
import com.example.backend.dto.SignalementDetailResponse;
import com.example.backend.dto.SignalementListeResponse;
import com.example.backend.dto.SignalementOption;
import com.example.backend.dto.SignalementRequest;
import com.example.backend.dto.SignalementResponse;
import com.example.backend.exception.ConflitException;
import com.example.backend.exception.DonneesInvalidesException;
import com.example.backend.exception.RessourceIntrouvableException;
import com.example.backend.model.ServiceDepartement;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.ActiviteRepository;
import com.example.backend.repository.OrigineRepository;
import com.example.backend.repository.OrigineRepository.SignalementDetailLigne;
import com.example.backend.repository.OrigineRepository.SignalementLigne;
import java.time.Year;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Déclarations de signalements stockées dans les origines liées à une activité. */
@Service
@RequiredArgsConstructor
public class SignalementService {

	private static final int TAILLE_RECHERCHE_MAX = 100;
	private static final int TAILLE_PAGE_SIGNALEMENTS = 20;

	private static final List<String> STATUTS_ACTIVITES = List.of(
			CircuitService.VALIDEE, "NON_COMMENCEE", "EN_COURS", "TERMINEE",
			"ANNULEE", "SUSPENDUE", "REPORTEE");

	private static final Map<String, String> PREFIXES = Map.of(
			"INCIDENT", "INC",
			"RISQUE", "RSQ",
			"AUTRE", "AUT");

	private final ActiviteRepository activiteRepository;

	private final OrigineRepository origineRepository;

	private final PerimetreService perimetreService;

	private final ActiviteService activiteService;

	@Transactional(readOnly = true)
	public String prochainCode(String type) {
		int annee = Year.now().getValue();
		String prefixe = prefixe(type);
		return code(prefixe, annee, origineRepository.prochainNumero(prefixe, annee));
	}

	@Transactional(readOnly = true)
	public SignalementResponse.ListeActivites rechercherActivites(String recherche, String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		List<Integer> services = perimetreService.servicesAutorises(utilisateur).stream()
				.map(ServiceDepartement::getId)
				.toList();
		if (services.isEmpty()) {
			return new SignalementResponse.ListeActivites(List.of());
		}
		String terme = recherche == null ? "" : recherche.trim();
		if (terme.length() > TAILLE_RECHERCHE_MAX) {
			terme = terme.substring(0, TAILLE_RECHERCHE_MAX);
		}
		List<SignalementActiviteOption> activites = activiteRepository.rechercherPourSignalement(
				services, STATUTS_ACTIVITES, matricule, terme, PageRequest.of(0, 10));
		return new SignalementResponse.ListeActivites(activites);
	}

	@Transactional(readOnly = true)
	public SignalementResponse.ListeSignalements rechercherExistants(String recherche, String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		List<Integer> services = perimetreService.servicesAutorises(utilisateur).stream()
				.map(ServiceDepartement::getId)
				.toList();
		String terme = recherche == null ? "" : recherche.trim();
		if (terme.length() > TAILLE_RECHERCHE_MAX) {
			terme = terme.substring(0, TAILLE_RECHERCHE_MAX);
		}
		return new SignalementResponse.ListeSignalements(
				origineRepository.rechercher(services.isEmpty() ? List.of(-1) : services,
						utilisateur.getId(), terme));
	}

	@Transactional(readOnly = true)
	public SignalementListeResponse lister(String recherche, int pageDemandee, String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		List<Integer> services = perimetreService.servicesAutorises(utilisateur).stream()
				.map(ServiceDepartement::getId)
				.toList();
		List<Integer> servicesPourRecherche = services.isEmpty() ? List.of(-1) : services;
		String terme = recherche == null ? "" : recherche.trim();
		if (terme.length() > TAILLE_RECHERCHE_MAX) {
			terme = terme.substring(0, TAILLE_RECHERCHE_MAX);
		}
		long total = origineRepository.compter(servicesPourRecherche, utilisateur.getId(), terme);
		int pages = (int) ((total + TAILLE_PAGE_SIGNALEMENTS - 1) / TAILLE_PAGE_SIGNALEMENTS);
		int page = pages == 0 ? 0 : Math.min(Math.max(pageDemandee, 0), pages - 1);
		List<SignalementOption> signalements = origineRepository.lister(servicesPourRecherche,
				utilisateur.getId(), terme, TAILLE_PAGE_SIGNALEMENTS, (long) page * TAILLE_PAGE_SIGNALEMENTS);
		return new SignalementListeResponse(signalements, page, pages, total);
	}

	@Transactional(readOnly = true)
	public SignalementDetailResponse consulter(Integer idOrigine, String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		List<Integer> services = perimetreService.servicesAutorises(utilisateur).stream()
				.map(ServiceDepartement::getId)
				.toList();
		SignalementDetailLigne signalement = origineRepository.consulterAccessible(idOrigine,
				services.isEmpty() ? List.of(-1) : services, utilisateur.getId())
				.orElseThrow(() -> new RessourceIntrouvableException("Ce signalement n'est pas disponible."));
		List<SignalementActiviteLieeResponse> activites = origineRepository.activitesLiees(idOrigine).stream()
				.map(activite -> consulterActiviteAccessible(activite, matricule))
				.flatMap(Optional::stream)
				.toList();
		return new SignalementDetailResponse(signalement.id(), signalement.code(), signalement.type(),
				signalement.designation(), activites);
	}

	private Optional<SignalementActiviteLieeResponse> consulterActiviteAccessible(
			SignalementActiviteLieeResponse activiteLiee, String matricule) {
		try {
			ActiviteResponse activite = activiteService.consulter(activiteLiee.id(), matricule);
			return Optional.of(new SignalementActiviteLieeResponse(
					activite.id(), activite.code(), activite.designation(), activiteLiee.dateSignalement(),
					activiteLiee.description(), activiteLiee.nomDeclarant(), activiteLiee.prenomDeclarant()));
		} catch (RessourceIntrouvableException ignored) {
			return Optional.empty();
		}
	}

	@Transactional(readOnly = true)
	public SignalementActiviteOption consulterActivite(Integer id, String matricule) {
		ActiviteResponse activite = activiteService.consulter(id, matricule);
		return new SignalementActiviteOption(activite.id(), activite.code(), activite.designation());
	}

	@Transactional
	public SignalementResponse lierExistant(Integer idOrigine, Integer idActivite, String description,
			String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		activiteService.consulter(idActivite, matricule);
		List<Integer> services = perimetreService.servicesAutorises(utilisateur).stream()
				.map(ServiceDepartement::getId)
				.toList();
		if (!origineRepository.estAccessible(idOrigine, services.isEmpty() ? List.of(-1) : services,
				utilisateur.getId())) {
			throw new RessourceIntrouvableException("Ce signalement n'est pas disponible.");
		}
		if (origineRepository.lier(idOrigine, idActivite, utilisateur.getId(), nettoyerDescription(description)) == 0) {
			throw new ConflitException("Ce signalement est déjà lié à cette activité.");
		}
		SignalementLigne signalement = origineRepository.consulter(idOrigine, idActivite)
				.orElseThrow(() -> new IllegalStateException("Le signalement lié est introuvable."));
		return reponse(signalement);
	}

	@Transactional
	public SignalementResponse declarer(SignalementRequest requete, String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		String prefixe = prefixe(requete.type());
		if (requete.designation() == null || requete.designation().isBlank()
				|| requete.designation().trim().length() > 255) {
			throw new DonneesInvalidesException("La désignation est obligatoire et ne peut pas dépasser 255 caractères.");
		}
		activiteService.consulter(requete.idActivite(), matricule);
		int annee = Year.now().getValue();
		origineRepository.verrouillerSequence(prefixe, annee);
		String code = code(prefixe, annee, origineRepository.prochainNumero(prefixe, annee));
		SignalementLigne signalement = origineRepository.enregistrer(code, requete.type(),
				requete.designation().trim(), nettoyerDescription(requete.description()),
				utilisateur.getId(), requete.idActivite());
		return reponse(signalement);
	}

	private String nettoyerDescription(String description) {
		return description == null || description.isBlank() ? null : description.trim();
	}

	private String prefixe(String type) {
		String prefixe = type == null ? null : PREFIXES.get(type);
		if (prefixe == null) {
			throw new DonneesInvalidesException("Le type doit être Incident, Risque ou Autre.");
		}
		return prefixe;
	}

	private String code(String prefixe, int annee, int sequence) {
		return String.format(Locale.ROOT, "%s-%d-%03d", prefixe, annee, sequence);
	}

	private SignalementResponse reponse(SignalementLigne signalement) {
		return new SignalementResponse(signalement.id(), signalement.code(), signalement.type(),
				signalement.designation(), signalement.dateSignalement(), signalement.description(),
				signalement.idActivite(),
				signalement.codeActivite(), signalement.designationActivite());
	}

}
