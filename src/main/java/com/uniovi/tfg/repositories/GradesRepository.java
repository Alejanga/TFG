package com.uniovi.tfg.repositories;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.Grade;
import com.uniovi.tfg.entities.User;

@Repository
public interface GradesRepository extends CrudRepository<Grade, Long> {

    Grade findByEnrollmentAndActivity(Enrollment enrollment, Activity activity);

    List<Grade> findByActivity(Activity activity);

    List<Grade> findByEnrollment(Enrollment enrollment);

    @Query("SELECT g FROM Grade g WHERE g.activity.academicYear = ?1 AND g.activity.examCall = ?2")
    List<Grade> findByAcademicYearAndExamCall(AcademicYear academicYear, ExamCall examCall);

    @Query("SELECT g FROM Grade g WHERE g.enrollment = ?1 ORDER BY g.activity.examCall, g.activity.name")
    List<Grade> findByEnrollmentOrdered(Enrollment enrollment);

    long countByActivity(Activity activity);

    long countByEnrollment(Enrollment enrollment);

    long countByUpdatedBy(User user);

    @Query("SELECT MAX(g.score) FROM Grade g WHERE g.activity = ?1")
    BigDecimal findHighestScore(Activity activity);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM Grade g WHERE g.activity = ?1")
    int deleteByActivity(Activity activity);

}
