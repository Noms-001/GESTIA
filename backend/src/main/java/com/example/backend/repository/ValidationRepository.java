package com.example.backend.repository;

import com.example.backend.model.DecisionValidation;
import com.example.backend.model.Validation;
import com.example.backend.dto.ActiviteRejeteeResponse;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ValidationRepository extends JpaRepository<Validation, Integer> {

	/** Activités en attente à une étape décidée par ce poste, les plus prioritaires d'abord. */
	@Query("""
			select v from Validation v
			join fetch v.activite a
			join fetch v.etape e
			left join a.priorite pr
			where v.decision = :decision
			and a.service.id in :services
			and exists (select 1 from EtapeValidation ed join ed.decideurs p where ed = e and p.id = :idPoste)
			order by coalesce(pr.ordre, 99), v.dateDemande, v.id
			""")
	List<Validation> findPourPoste(@Param("decision") DecisionValidation decision, @Param("idPoste") Integer idPoste,
			@Param("services") Collection<Integer> services);

	/** Dernières activités rejetées, visibles uniquement par le demandeur de l'étape rejetée. */
	@Query("""
			select new com.example.backend.dto.ActiviteRejeteeResponse(a.id, a.code, a.reference, a.designation,
				t.designation, s.nom, pr.id, pr.code, pr.libelle, e.designation, v.decideur.prenom,
				v.decideur.nom, v.dateDecision, v.commentaire)
			from Validation v
			join v.activite a
			join v.etape e
			join a.service s
			left join a.type t
			left join a.priorite pr
			where v.decision = :decision
			and v.demandeur.matricule = :matricule
			and v.id = (select max(v2.id) from Validation v2 where v2.activite = a)
			and exists (
				select 1 from HistoriqueActivite h
				where h.activite = a and h.statut.code = :statutCode
				and h.id = (select max(h2.id) from HistoriqueActivite h2 where h2.activite = a))
			order by v.dateDecision desc, v.id desc
			""")
	List<ActiviteRejeteeResponse> findByStatusPourDemandeur(@Param("matricule") String matricule, @Param("decision") DecisionValidation decision, @Param("statutCode") String statutCode);

}
