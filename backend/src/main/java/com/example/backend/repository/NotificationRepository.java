package com.example.backend.repository;

import com.example.backend.model.Notification;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, Integer> {

	List<Notification> findTop20ByUtilisateurMatriculeOrderByIdDesc(String matricule);

	long countByUtilisateurMatriculeAndDateLectureIsNull(String matricule);

	@Modifying
	@Query("""
			update Notification n set n.dateLecture = current_timestamp
			where n.dateLecture is null and (:id is null or n.id = :id)
			and n.utilisateur.id = (select u.id from Utilisateur u where u.matricule = :matricule)
			""")
	void marquerLues(@Param("matricule") String matricule, @Param("id") Integer id);

}
