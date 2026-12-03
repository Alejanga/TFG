package com.uniovi.tfg.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.ExamReassignment;
import com.uniovi.tfg.entities.ScannedExam;
import com.uniovi.tfg.entities.User;

@Repository
public interface ExamReassignmentsRepository extends CrudRepository<ExamReassignment, Long> {

    List<ExamReassignment> findByScannedExamOrderByChangeDateDesc(ScannedExam scannedExam);

    @Query("SELECT COUNT(r) FROM ExamReassignment r WHERE r.previousEnrollment = ?1 OR r.newEnrollment = ?1")
    long countByEnrollment(Enrollment enrollment);

    @Query("SELECT COUNT(r) FROM ExamReassignment r WHERE r.previousActivity = ?1 OR r.newActivity = ?1")
    long countByActivity(Activity activity);

    long countByChangedBy(User changedBy);

}
