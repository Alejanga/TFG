package com.uniovi.tfg.repositories;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.Grade;
import com.uniovi.tfg.entities.User;

@Repository
public interface GradesRepository extends CrudRepository<Grade, Long> {

    Grade findByEnrollmentAndActivity(Enrollment enrollment, Activity activity);

    List<Grade> findByActivity(Activity activity);

    List<Grade> findByEnrollment(Enrollment enrollment);

    long countByActivity(Activity activity);

    long countByEnrollment(Enrollment enrollment);

    long countByUpdatedBy(User user);

    @Query("SELECT MAX(g.score) FROM Grade g WHERE g.activity = ?1")
    BigDecimal findHighestScore(Activity activity);

}
