package com.uniovi.tfg.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.ActivityPart;
import com.uniovi.tfg.entities.ActivityType;
import com.uniovi.tfg.entities.ExamCall;

@Repository
public interface ActivitiesRepository extends CrudRepository<Activity, Long> {

    List<Activity> findByAcademicYearOrderByExamCallAscNameAsc(AcademicYear academicYear);

    Activity findFirstByAcademicYearAndExamCallAndNameIgnoreCase(AcademicYear academicYear,
            ExamCall examCall, String name);

    long countByAcademicYear(AcademicYear academicYear);

    @Modifying
    @Query("update Activity a set a.part = ?1 where a.part is null and a.type = ?2")
    int fillMissingParts(ActivityPart part, ActivityType type);

}
