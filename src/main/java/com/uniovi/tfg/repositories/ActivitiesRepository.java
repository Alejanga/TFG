package com.uniovi.tfg.repositories;

import java.util.List;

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

}
