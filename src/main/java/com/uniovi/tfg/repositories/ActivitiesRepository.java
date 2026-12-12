package com.uniovi.tfg.repositories;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.ExamCall;

@Repository
public interface ActivitiesRepository extends CrudRepository<Activity, Long> {

    List<Activity> findByAcademicYearOrderByExamCallAscNameAsc(AcademicYear academicYear);

    Activity findFirstByAcademicYearAndExamCallAndNameIgnoreCase(AcademicYear academicYear,
            ExamCall examCall, String name);

    long countByAcademicYear(AcademicYear academicYear);

    @Query("SELECT COUNT(a) FROM Activity a WHERE a.academicYear = ?1 AND a.date IS NOT NULL AND (a.date < ?2 OR a.date > ?3)")
    long countActivitiesOutside(AcademicYear academicYear, LocalDate from, LocalDate to);

}
