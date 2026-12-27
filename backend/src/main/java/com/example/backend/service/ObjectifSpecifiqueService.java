package com.example.backend.service;

import com.example.backend.dto.CreationObjectifRequest;
import com.example.backend.dto.NumeroResponse;
import com.example.backend.dto.ObjectifResponse;
import com.example.backend.exception.RessourceIntrouvableException;
import com.example.backend.model.Departement;
import com.example.backend.model.ObjectifSpecifique;
import com.example.backend.repository.ObjectifSpecifiqueRepository;
import com.example.backend.repository.ServiceDepartementRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Objectifs spécifiques, propres à un département et à une année. */
@Service
@RequiredArgsConstructor
public class ObjectifSpecifiqueService {

	private final ObjectifSpecifiqueRepository objectifRepository;

	private final ServiceDepartementRepository serviceDepartementRepository;

	private final PerimetreService perimetreService;

	private final NumerotationService numerotationService;

	@Transactional(readOnly = true)
	public List<ObjectifResponse> lister(Integer idService, int annee) {
		return objectifRepository.findByDepartementIdAndAnneeOrderById(departement(idService).getId(), annee)
			.stream()
			.map(ObjectifResponse::depuis)
			.toList();
	}

	@Transactional(readOnly = true)
	public NumeroResponse prochainCode(Integer idService, int annee) {
		return new NumeroResponse(numerotationService.prevoirObjectif(departement(idService), annee), null);
	}

	@Transactional
	public ObjectifResponse creer(CreationObjectifRequest requete, String matricule) {
		perimetreService.verifierAnnee(requete.annee());
		Departement departement = perimetreService
			.serviceAutorise(perimetreService.utilisateur(matricule), requete.idService())
			.getDepartement();

		ObjectifSpecifique objectif = new ObjectifSpecifique();
		objectif.setDepartement(departement);
		objectif.setAnnee(requete.annee());
		objectif.setDesignation(requete.designation().trim());
		objectif.setCode(numerotationService.attribuerObjectif(departement, requete.annee()));
		return ObjectifResponse.depuis(objectifRepository.save(objectif));
	}

	private Departement departement(Integer idService) {
		return serviceDepartementRepository.findById(idService)
			.orElseThrow(() -> new RessourceIntrouvableException("Ce service n'existe pas."))
			.getDepartement();
	}

}
