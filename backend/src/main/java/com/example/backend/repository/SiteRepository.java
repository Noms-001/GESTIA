package com.example.backend.repository;

import com.example.backend.model.Site;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SiteRepository extends JpaRepository<Site, Integer> {

	List<Site> findByActifTrueOrderByNom();

}
