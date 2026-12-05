package com.uniovi.tfg.repositories;

import java.util.List;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.EvaluationCriteria;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.User;

@Repository
public interface EvaluationCriteriaRepository extends CrudRepository<EvaluationCriteria, Long> {

    EvaluationCriteria findByAcademicYearAndExamCall(AcademicYear academicYear, ExamCall examCall);

    List<EvaluationCriteria> findByAcademicYear(AcademicYear academicYear);

    long countByUpdatedBy(User user);

}
