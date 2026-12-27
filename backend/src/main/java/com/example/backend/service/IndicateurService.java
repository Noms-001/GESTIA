package com.example.backend.service;

import com.example.backend.dto.IndicateurResponse;
import com.example.backend.repository.IndicateurRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class IndicateurService {

	private final IndicateurRepository indicateurRepository;

	@Transactional(readOnly = true)
	public List<IndicateurResponse> lister() {
		return indicateurRepository.findByActifTrueOrderByCode().stream().map(IndicateurResponse::depuis).toList();
	}

}
