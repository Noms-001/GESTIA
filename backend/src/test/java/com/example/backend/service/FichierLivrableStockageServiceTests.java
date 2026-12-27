package com.example.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

class FichierLivrableStockageServiceTests {

	@TempDir
	Path dossierTemporaire;

	@Test
	void stockeAvecUnNomGenereEtConserveLeNomOriginal() throws Exception {
		FichierLivrableStockageService stockage = new FichierLivrableStockageService(dossierTemporaire.toString());
		MockMultipartFile fichier = new MockMultipartFile(
				"fichiers", "../rapport final.txt", "text/plain", "contenu".getBytes(StandardCharsets.UTF_8));

		var stocke = stockage.stocker(fichier);

		assertThat(stocke.nomOriginal()).isEqualTo("rapport final.txt");
		assertThat(stocke.nomStockage()).doesNotContain("rapport");
		assertThat(stockage.charger(stocke.nomStockage()).getInputStream().readAllBytes())
				.containsExactly("contenu".getBytes(StandardCharsets.UTF_8));
	}

	@Test
	void refuseUnCheminDeFichierEnDehorsDuDepot() {
		FichierLivrableStockageService stockage = new FichierLivrableStockageService(dossierTemporaire.toString());

		assertThatThrownBy(() -> stockage.charger("../fichier.txt"))
				.isInstanceOf(IllegalStateException.class);
	}

}
