package com.example.backend.repository;

import com.example.backend.dto.ActiviteSuiviResponse;
import com.example.backend.dto.FiltreActivites;
import com.example.backend.dto.SignalementActiviteOption;
import com.example.backend.model.Activite;
import com.example.backend.model.ObjectifSpecifique;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ActiviteRepository extends JpaRepository<Activite, Integer> {

	/** Activités principales des services et statuts demandés, avec leur statut actuel. */
	String FILTRE = """

			from HistoriqueActivite h
			join h.activite a
			join h.statut s
			left join a.type t
			left join a.priorite p
			where a.parent is null
			and h.id = (select max(d.id) from HistoriqueActivite d where d.activite = a)
			and a.pta = :#{#filtre.pta}
			and a.service.id in :services
			and s.code in :statuts
			and (:#{#filtre.idPriorite} is null or p.id = :#{#filtre.idPriorite})
			and (:#{#filtre.idType} is null or t.id = :#{#filtre.idType})
			and (:#{#filtre.idService} is null or a.service.id = :#{#filtre.idService})
			and (:#{#filtre.idObjectif} is null or a.objectif.id = :#{#filtre.idObjectif})
			and (:#{#filtre.avecPeriode()} = false or (a.dateDebutPrevue <= :#{#filtre.finPeriode()}
				and a.dateFinPrevue >= :#{#filtre.debutPeriode()}))
			and locate(:#{#filtre.debutCode()}, a.code) = 1
			and locate(lower(:#{#filtre.recherche}), lower(concat(a.code, ' ', coalesce(a.reference, ''), ' ', a.designation))) > 0
			""";

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from Activite a where a.id = :id")
	Optional<Activite> findByIdPourModification(@Param("id") Integer id);

	@Query("""
			select new com.example.backend.dto.SignalementActiviteOption(
				a.id, a.code, a.designation)
			from Activite a
			where a.parent is null
			and a.service.id in :services
			and (exists (
				select 1 from HistoriqueActivite h
				where h.activite = a and h.statut.code in :statuts
				and h.id = (select max(h2.id) from HistoriqueActivite h2 where h2.activite = a))
				or exists (
					select 1 from HistoriqueActivite creation
					where creation.activite = a and creation.utilisateur.matricule = :matricule
					and creation.id = (select min(h3.id) from HistoriqueActivite h3 where h3.activite = a)))
			and (:recherche = '' or lower(concat(a.code, ' ', a.designation))
				like lower(concat('%', :recherche, '%')))
			order by a.code, a.id
			""")
	List<SignalementActiviteOption> rechercherPourSignalement(@Param("services") Collection<Integer> services,
			@Param("statuts") Collection<String> statuts, @Param("matricule") String matricule,
			@Param("recherche") String recherche, Pageable pageable);

	/** Activités principales créées par l'utilisateur et dont le statut actuel est l'un de ceux demandés. */
	@Query("""
			select a from Activite a
			join fetch a.service
			left join fetch a.type
			where a.parent is null
			and exists (
				select 1 from HistoriqueActivite creation
				where creation.activite = a and creation.utilisateur.matricule = :matricule
				and creation.id = (select min(h.id) from HistoriqueActivite h where h.activite = a))
			and exists (
				select 1 from HistoriqueActivite actuel
				where actuel.activite = a and actuel.statut.code in :statuts
				and actuel.id = (select max(h.id) from HistoriqueActivite h where h.activite = a))
			order by a.id desc
			""")
	List<Activite> findParCreateurEtStatuts(@Param("matricule") String matricule,
			@Param("statuts") Collection<String> statuts);

	/** Activités principales validées dans les services demandés, avec leurs sous-activités. */
	@Query("""
			select distinct a from Activite a
			join fetch a.service
			left join fetch a.sousActivites
			where a.parent is null
			and a.service.id in :services
			and exists (
				select 1 from HistoriqueActivite h
				where h.activite = a and h.statut.code = :statut
				and h.id = (select max(h2.id) from HistoriqueActivite h2 where h2.activite = a))
			order by a.id desc
			""")
	List<Activite> findValideesPourAffectation(@Param("services") Collection<Integer> services,
			@Param("statut") String statut);

	/** Activités validées ou démarrées dans les services demandés, avec leurs sous-activités. */
	@Query("""
			select distinct a from Activite a
			join fetch a.service
			left join fetch a.sousActivites
			where a.parent is null
			and a.service.id in :services
			and exists (
				select 1 from HistoriqueActivite h
				where h.activite = a and h.statut.code in :statuts
				and h.id = (select max(h2.id) from HistoriqueActivite h2 where h2.activite = a))
			order by a.id desc
			""")
	List<Activite> findPourDemarrage(@Param("services") Collection<Integer> services,
			@Param("statuts") Collection<String> statuts);

	/** Activités principales de suivi, avec leurs sous-activités et priorités. */
	@Query("""
			select distinct a from Activite a
			join fetch a.service
			left join fetch a.priorite
			left join fetch a.sousActivites
			where a.parent is null
			and a.service.id in :services
			and exists (
				select 1 from HistoriqueActivite h
				where h.activite = a and h.statut.code in :statuts
				and h.id = (select max(h2.id) from HistoriqueActivite h2 where h2.activite = a))
			order by a.id
			""")
	List<Activite> findPourSuivi(@Param("services") Collection<Integer> services,
			@Param("statuts") Collection<String> statuts);

	/** Les plus prioritaires d'abord, puis les plus récentes. */
	@Query(value = """
			select new com.example.backend.dto.ActiviteSuiviResponse(a.id, a.code, a.reference, a.designation,
				t.designation, a.service.nom, p.id, s.code, s.libelle, a.dateDebutPrevue, a.dateFinPrevue)
			""" + FILTRE + " order by coalesce(p.ordre, 99), a.id desc", countQuery = "select count(a) " + FILTRE)
	Page<ActiviteSuiviResponse> findSuivi(@Param("filtre") FiltreActivites filtre,
			@Param("services") Collection<Integer> services, @Param("statuts") Collection<String> statuts,
			Pageable page);

	@Query("select s.code as code, count(a) as nombre " + FILTRE + " group by s.code")
	List<NombreStatut> compterParStatut(@Param("filtre") FiltreActivites filtre,
			@Param("services") Collection<Integer> services, @Param("statuts") Collection<String> statuts);

	@Query("""
			select distinct substring(a.code, 3, 4) from Activite a
			where a.parent is null and a.pta = :pta and a.service.id in :services
			order by 1 desc
			""")
	List<String> findAnnees(@Param("pta") boolean pta, @Param("services") Collection<Integer> services);

	@Query("""
			select distinct o from Activite a join a.objectif o
			where a.parent is null and a.pta = :pta and a.service.id in :services
			order by o.annee desc, o.id
			""")
	List<ObjectifSpecifique> findObjectifs(@Param("pta") boolean pta, @Param("services") Collection<Integer> services);

	interface NombreStatut {

		String getCode();

		long getNombre();

	}

}
