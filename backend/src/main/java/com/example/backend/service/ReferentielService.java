package com.example.backend.service;

import com.example.backend.dto.ReferentielsResponse;
import com.example.backend.dto.ReferentielsResponse.Option;
import com.example.backend.dto.ReferentielsResponse.OptionService;
import com.example.backend.repository.DepartementRepository;
import com.example.backend.repository.PosteRepository;
import com.example.backend.repository.ServiceDepartementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReferentielService {

	private final PosteRepository posteRepository;

	private final DepartementRepository departementRepository;

	private final ServiceDepartementRepository serviceDepartementRepository;

	@Transactional(readOnly = true)
	public ReferentielsResponse lister() {
		return new ReferentielsResponse(
				posteRepository.findByActifTrueOrderByNom()
					.stream()
					.map(poste -> new Option(poste.getId(), poste.getNom()))
					.toList(),
				departementRepository.findByActifTrueOrderByNom()
					.stream()
					.map(departement -> new Option(departement.getId(), departement.getNom()))
					.toList(),
				serviceDepartementRepository.findByActifTrueOrderByNom()
					.stream()
					.map(service -> new OptionService(service.getId(), service.getNom(),
							service.getDepartement().getId()))
					.toList());
	}

}
