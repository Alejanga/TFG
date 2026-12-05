package com.uniovi.tfg.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.EvaluationResult;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.User;

@Repository
public interface EvaluationResultsRepository extends CrudRepository<EvaluationResult, Long> {

    EvaluationResult findByEnrollmentAndExamCall(Enrollment enrollment, ExamCall examCall);

    List<EvaluationResult> findByEnrollment(Enrollment enrollment);

    long countByCalculatedBy(User user);

    @Query("SELECT r FROM EvaluationResult r WHERE r.enrollment.academicYear = ?1 AND r.examCall = ?2")
    List<EvaluationResult> findByAcademicYearAndExamCall(AcademicYear academicYear,
            ExamCall examCall);

}
