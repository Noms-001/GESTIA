package com.example.backend.service;

import com.example.backend.exception.DonneesInvalidesException;
import com.example.backend.exception.RessourceIntrouvableException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FichierLivrableStockageService {

	private final Path racine;

	public FichierLivrableStockageService(
			@Value("${app.depot.livrables:/data/saga/livrables}") String racine) {
		this.racine = Path.of(racine).toAbsolutePath().normalize();
	}

	public FichierStocke stocker(MultipartFile fichier) {
		String nomOriginal = nomOriginal(fichier.getOriginalFilename());
		String extension = extension(nomOriginal);
		String nomStockage = UUID.randomUUID() + (extension == null ? "" : "." + extension);
		Path chemin = cheminSecurise(nomStockage);
		boolean cree = false;
		try {
			Files.createDirectories(racine);
			Files.createFile(chemin);
			cree = true;
			try (InputStream contenu = fichier.getInputStream();
					OutputStream destination = Files.newOutputStream(chemin, StandardOpenOption.WRITE)) {
				contenu.transferTo(destination);
			}
		} catch (IOException exception) {
			if (cree) {
				try {
					Files.deleteIfExists(chemin);
				} catch (IOException nettoyage) {
					exception.addSuppressed(nettoyage);
				}
			}
			throw new UncheckedIOException("Impossible d'enregistrer le fichier du livrable.", exception);
		}
		return new FichierStocke(nomStockage, nomOriginal, extension);
	}

	public Resource charger(String cheminRelatif) {
		Path chemin = cheminSecurise(cheminRelatif);
		if (!Files.isRegularFile(chemin) || !Files.isReadable(chemin)) {
			throw new RessourceIntrouvableException("Le fichier du livrable est introuvable.");
		}
		return new FileSystemResource(chemin);
	}

	public void supprimer(String cheminRelatif) {
		try {
			Files.deleteIfExists(cheminSecurise(cheminRelatif));
		} catch (IOException exception) {
			throw new UncheckedIOException("Impossible de supprimer un fichier temporaire du livrable.", exception);
		}
	}

	private Path cheminSecurise(String cheminRelatif) {
		Path relatif = Path.of(cheminRelatif);
		Path chemin = racine.resolve(relatif).normalize();
		if (relatif.isAbsolute() || relatif.getNameCount() != 1 || !chemin.startsWith(racine)) {
			throw new IllegalStateException("Le chemin du fichier de livrable est invalide.");
		}
		return chemin;
	}

	private String nomOriginal(String fourni) {
		if (fourni == null || fourni.isBlank()) {
			throw new DonneesInvalidesException("Chaque fichier doit avoir un nom valide.");
		}
		String basename = fourni.replace('\\', '/');
		basename = basename.substring(basename.lastIndexOf('/') + 1).trim();
		if (basename.isBlank() || basename.length() > 255
				|| basename.chars().anyMatch(Character::isISOControl)) {
			throw new DonneesInvalidesException("Le nom de fichier est invalide ou trop long.");
		}
		return basename;
	}

	private String extension(String nomOriginal) {
		int point = nomOriginal.lastIndexOf('.');
		if (point < 1 || point == nomOriginal.length() - 1) {
			return null;
		}
		String extension = nomOriginal.substring(point + 1);
		return extension.matches("[A-Za-z0-9]{1,20}") ? extension.toLowerCase(Locale.ROOT) : null;
	}

	public record FichierStocke(String nomStockage, String nomOriginal, String extension) {
	}

}
