package com.uniovi.tfg.repositories;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.ScannedExam;

import jakarta.persistence.LockModeType;

@Repository
public interface ScannedExamsRepository extends CrudRepository<ScannedExam, Long> {

    ScannedExam findByActivityAndEnrollment(Activity activity, Enrollment enrollment);

    @Query("SELECT e FROM ScannedExam e WHERE e.enrollment = ?1 ORDER BY e.activity.examCall, e.activity.name")
    List<ScannedExam> findByEnrollment(Enrollment enrollment);

    @Query("SELECT e FROM ScannedExam e WHERE e.activity = ?1 ORDER BY e.enrollment.student.lastName, e.enrollment.student.name")
    List<ScannedExam> findByActivity(Activity activity);

    long countByActivity(Activity activity);

    long countByEnrollment(Enrollment enrollment);

    @Query("SELECT e FROM ScannedExam e WHERE e.activity.academicYear = ?1 ORDER BY e.activity.examCall, e.activity.name, e.enrollment.student.lastName, e.enrollment.student.name")
    List<ScannedExam> findByAcademicYear(AcademicYear academicYear);

    @Query(value = "SELECT e FROM ScannedExam e WHERE e.activity.academicYear = ?1 ORDER BY e.activity.examCall, e.activity.name, e.enrollment.student.lastName, e.enrollment.student.name", countQuery = "SELECT COUNT(e) FROM ScannedExam e WHERE e.activity.academicYear = ?1")
    Page<ScannedExam> searchScannedExams(AcademicYear academicYear, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM ScannedExam e WHERE e.id = ?1")
    ScannedExam findByIdForUpdate(Long id);

}
