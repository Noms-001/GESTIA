package com.example.backend.service;

import com.example.backend.dto.AjouterLivrablesRequest;
import com.example.backend.dto.SousActiviteDetailResponse;
import com.example.backend.dto.SousActiviteDetailResponse.Fichier;
import com.example.backend.dto.SousActiviteDetailResponse.Livrable;
import com.example.backend.exception.ConflitException;
import com.example.backend.exception.DonneesInvalidesException;
import com.example.backend.exception.RessourceIntrouvableException;
import com.example.backend.model.Activite;
import com.example.backend.model.AvancementActivite;
import com.example.backend.model.FichierLivrable;
import com.example.backend.model.Statut;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.AffectationRepository;
import com.example.backend.repository.ActiviteRepository;
import com.example.backend.repository.AvancementActiviteRepository;
import com.example.backend.repository.FichierLivrableRepository;
import com.example.backend.repository.LivrableRepository;
import com.example.backend.repository.StatutRepository;
import com.example.backend.repository.AffectationRepository.AffectationLigne;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** Détail et livrables d'une sous-activité, réservés à ses participants affectés. */
@Service
@RequiredArgsConstructor
public class LivrableService {

	private static final String NON_COMMENCEE = "NON_COMMENCEE";

	private static final String EN_COURS = "EN_COURS";

	private static final String TERMINEE = "TERMINEE";

	private static final String PARTICIPANT = "PARTICIPANT";

	private static final BigDecimal CENT = BigDecimal.valueOf(100);

	private final ActiviteRepository activiteRepository;

	private final AvancementActiviteRepository avancementRepository;

	private final AffectationRepository affectationRepository;

	private final FichierLivrableRepository fichierRepository;

	private final LivrableRepository livrableRepository;

	private final StatutRepository statutRepository;

	private final PerimetreService perimetreService;

	private final FichierLivrableStockageService stockageService;

	@Value("${app.depot.livrables.taille-max:10485760}")
	private long tailleMaxFichier;

	@Value("${app.depot.livrables.nombre-max:10}")
	private int nombreMaxFichiers;

	@Transactional(readOnly = true)
	public SousActiviteDetailResponse consulter(Integer idActivite, Integer idSousActivite, String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		Activite sousActivite = trouverSousActivite(idActivite, idSousActivite, false);
		autoriserService(sousActivite, utilisateur);
		return reponse(sousActivite);
	}

	@Transactional
	public SousActiviteDetailResponse ajouter(Integer idActivite, Integer idSousActivite,
			AjouterLivrablesRequest requete, List<MultipartFile> fichiers, String matricule) {
		if (requete == null) {
			throw new DonneesInvalidesException("Les données des livrables sont obligatoires.");
		}
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		activiteRepository.findByIdPourModification(idActivite)
				.filter(activite -> activite.getParent() == null)
				.orElseThrow(this::introuvable);
		Activite sousActivite = trouverSousActivite(idActivite, idSousActivite, true);
		autoriserParticipant(sousActivite, utilisateur);
		if (sousActivite.isLivrablesFinalises()) {
			throw new ConflitException("Les livrables de cette sous-activité ont déjà été finalisés.");
		}

		AvancementActivite avancement = dernierAvancement(sousActivite.getId());
		String codeStatut = codeStatut(avancement);
		boolean terminee = TERMINEE.equals(codeStatut);
		if (terminee != requete.finaliser()) {
			throw new ConflitException(terminee
					? "Ajoutez les livrables finaux en une seule fois pour clôturer le dépôt."
					: "Les livrables ne peuvent être ajoutés que lorsque la sous-activité est en cours.");
		}
		if (!terminee && !EN_COURS.equals(codeStatut)) {
			throw new ConflitException("Les livrables ne peuvent être ajoutés que lorsque la sous-activité est en cours.");
		}
		if (requete.livrables() == null || requete.livrables().isEmpty()) {
			throw new DonneesInvalidesException("Ajoutez au moins un livrable.");
		}
		List<MultipartFile> fichiersRecus = fichiers == null ? List.of() : fichiers;
		validerFichiers(requete, fichiersRecus);

		List<String> cheminsCrees = new ArrayList<>();
		try {
			for (AjouterLivrablesRequest.Livrable demande : requete.livrables()) {
				com.example.backend.model.Livrable livrable = new com.example.backend.model.Livrable();
				livrable.setActivite(sousActivite);
				livrable.setDesignation(demande.designation().trim());
				livrable.setDescription(demande.description() == null ? null : demande.description().trim());
				livrable = livrableRepository.save(livrable);

				int version = 1;
				for (Integer indice : demande.indicesFichiers()) {
					MultipartFile fichierRecu = fichiersRecus.get(indice);
					FichierLivrableStockageService.FichierStocke stocke = stockageService.stocker(fichierRecu);
					cheminsCrees.add(stocke.nomStockage());
					FichierLivrable fichier = new FichierLivrable();
					fichier.setLivrable(livrable);
					fichier.setUtilisateur(utilisateur);
					fichier.setNomFichier(stocke.nomStockage());
					fichier.setNomOriginal(stocke.nomOriginal());
					fichier.setCheminFichier(stocke.nomStockage());
					fichier.setVersion(version++);
					fichier.setExtension(stocke.extension());
					String typeMime = fichierRecu.getContentType();
					fichier.setTypeMime(typeMime != null && typeMime.length() <= 150 ? typeMime : null);
					fichier.setTaille(fichierRecu.getSize());
					fichierRepository.save(fichier);
				}
			}
			if (requete.finaliser()) {
				sousActivite.setLivrablesFinalises(true);
			}
			fichierRepository.flush();
			livrableRepository.flush();
			return reponse(sousActivite);
		} catch (RuntimeException exception) {
			try {
				cheminsCrees.forEach(stockageService::supprimer);
			} catch (RuntimeException nettoyage) {
				exception.addSuppressed(nettoyage);
			}
			throw exception;
		}
	}

	@Transactional(readOnly = true)
	public FichierTelechargement telecharger(Integer idActivite, Integer idSousActivite,
			Integer idFichier, String matricule) {
		Utilisateur utilisateur = perimetreService.utilisateur(matricule);
		Activite sousActivite = trouverSousActivite(idActivite, idSousActivite, false);
		autoriserService(sousActivite, utilisateur);
		FichierLivrable fichier = fichierRepository.findPourTelechargement(
				idActivite, idSousActivite, idFichier).orElseThrow(this::introuvable);
		return new FichierTelechargement(stockageService.charger(fichier.getCheminFichier()),
				fichier.getNomOriginal(), fichier.getTaille() == null ? 0 : fichier.getTaille());
	}

	private void validerFichiers(AjouterLivrablesRequest requete, List<MultipartFile> fichiers) {
		Set<Integer> indicesUtilises = new HashSet<>();
		for (AjouterLivrablesRequest.Livrable livrable : requete.livrables()) {
			if (livrable == null || livrable.indicesFichiers() == null) {
				throw new DonneesInvalidesException("Chaque livrable doit contenir sa liste de fichiers.");
			}
			if (livrable.designation() == null || livrable.designation().isBlank()
					|| livrable.designation().length() > 250) {
				throw new DonneesInvalidesException("La désignation du livrable est obligatoire et limitée à 250 caractères.");
			}
			if (livrable.indicesFichiers().size() > nombreMaxFichiers) {
				throw new DonneesInvalidesException(
						"Un livrable ne peut pas contenir plus de " + nombreMaxFichiers + " fichiers.");
			}
			for (Integer indice : livrable.indicesFichiers()) {
				if (indice == null || indice < 0 || indice >= fichiers.size() || !indicesUtilises.add(indice)) {
					throw new DonneesInvalidesException("La liste des fichiers du livrable est invalide.");
				}
			}
		}
		if (indicesUtilises.size() != fichiers.size()) {
			throw new DonneesInvalidesException("Chaque fichier envoyé doit être associé à un livrable.");
		}
		for (MultipartFile fichier : fichiers) {
			if (fichier == null || fichier.isEmpty()) {
				throw new DonneesInvalidesException("Un fichier vide ne peut pas être ajouté.");
			}
			if (fichier.getSize() > tailleMaxFichier) {
				throw new DonneesInvalidesException("Un fichier dépasse la taille maximale autorisée.");
			}
		}
	}

	private SousActiviteDetailResponse reponse(Activite sousActivite) {
		AvancementActivite avancement = dernierAvancement(sousActivite.getId());
		String codeStatut = codeStatut(avancement);
		Statut statut = statutRepository.findByCode(codeStatut)
				.orElseThrow(() -> new IllegalStateException("Statut absent de la base : " + codeStatut));
		List<String> participants = affectationRepository.lignesAffectation(List.of(sousActivite.getId()))
				.stream()
				.filter(ligne -> PARTICIPANT.equals(ligne.codeRole()))
				.map(AffectationLigne::nomComplet)
				.distinct()
				.toList();
		List<Livrable> livrables = livrableRepository
				.findParSousActiviteAvecFichiers(sousActivite.getId())
				.stream()
				.map(livrable -> new Livrable(livrable.getId(), livrable.getDesignation(),
						livrable.getDescription(), livrable.getFichiers().stream()
								.map(fichier -> new Fichier(fichier.getId(), fichier.getNomOriginal(),
										fichier.getVersion(), fichier.getExtension(), fichier.getTypeMime(),
										fichier.getTaille() == null ? 0 : fichier.getTaille(),
										fichier.getDateDepot(), fichier.getUtilisateur().nomComplet()))
								.toList()))
				.toList();
		return new SousActiviteDetailResponse(sousActivite.getParent().getId(),
				sousActivite.getParent().getCode(), sousActivite.getParent().getDesignation(),
				sousActivite.getId(), sousActivite.getCode(), sousActivite.getDesignation(),
				sousActivite.getDateDebutPrevue(), sousActivite.getDateFinPrevue(),
				sousActivite.getDateDebutReelle(), sousActivite.getDateFinReelle(),
				avancement == null ? BigDecimal.ZERO : avancement.getValeurPourcentage(),
				codeStatut, statut.getLibelle(), avancement == null ? null : avancement.getCommentaire(),
				avancement == null ? null : avancement.getDateChangement(),
				avancement == null ? null : avancement.getUtilisateur().nomComplet(),
				participants, !sousActivite.isLivrablesFinalises()
						&& (EN_COURS.equals(codeStatut) || TERMINEE.equals(codeStatut)),
				sousActivite.isLivrablesFinalises(), livrables);
	}

	private AvancementActivite dernierAvancement(Integer idSousActivite) {
		return avancementRepository.findDerniersParActivites(List.of(idSousActivite))
				.stream()
				.findFirst()
				.orElse(null);
	}

	private String codeStatut(AvancementActivite avancement) {
		if (avancement == null || avancement.getValeurPourcentage().signum() == 0) {
			return NON_COMMENCEE;
		}
		return avancement.getValeurPourcentage().compareTo(CENT) == 0 ? TERMINEE : EN_COURS;
	}

	private Activite trouverSousActivite(Integer idActivite, Integer idSousActivite, boolean verrouiller) {
		Activite sousActivite = (verrouiller
				? activiteRepository.findByIdPourModification(idSousActivite)
				: activiteRepository.findById(idSousActivite))
				.filter(activite -> activite.getParent() != null
						&& idActivite.equals(activite.getParent().getId()))
				.orElseThrow(this::introuvable);
		return sousActivite;
	}

	private void autoriserService(Activite sousActivite, Utilisateur utilisateur) {
		perimetreService.serviceAutorise(utilisateur, sousActivite.getService().getId());
	}

	private void autoriserParticipant(Activite sousActivite, Utilisateur utilisateur) {
		autoriserService(sousActivite, utilisateur);
		if (!affectationRepository.estParticipant(sousActivite.getId(), utilisateur.getId())) {
			throw new ConflitException("Seul un participant affecté à cette sous-activité peut consulter ses livrables.");
		}
	}

	private RessourceIntrouvableException introuvable() {
		return new RessourceIntrouvableException("Cette sous-activité ou ce fichier n'existe pas.");
	}

	public record FichierTelechargement(Resource contenu, String nomOriginal, long taille) {
	}

}
