package com.uniovi.tfg.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.ExamStatement;

import jakarta.persistence.LockModeType;

@Repository
public interface ExamStatementsRepository extends CrudRepository<ExamStatement, Long> {

    List<ExamStatement> findByActivityOrderByTitleAsc(Activity activity);

    ExamStatement findFirstByActivityAndTitleIgnoreCase(Activity activity, String title);

    long countByActivity(Activity activity);

    @Query("SELECT s FROM ExamStatement s WHERE s.activity.academicYear = ?1 ORDER BY s.activity.examCall, s.activity.name, s.title")
    List<ExamStatement> findByAcademicYear(AcademicYear academicYear);

    long countByActivityAcademicYear(AcademicYear academicYear);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM ExamStatement s WHERE s.id = ?1")
    ExamStatement findByIdForUpdate(Long id);

}
