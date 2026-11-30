package com.uniovi.tfg.repositories;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.Student;

@Repository
public interface EnrollmentsRepository extends CrudRepository<Enrollment, Long> {

    Enrollment findByStudentAndAcademicYear(Student student, AcademicYear academicYear);

    List<Enrollment> findByAcademicYear(AcademicYear academicYear);

    long countByAcademicYear(AcademicYear academicYear);

    @Query("SELECT e FROM Enrollment e WHERE e.academicYear = ?1 AND (LOWER(e.student.uo) LIKE ?2 OR LOWER(e.student.name) LIKE ?2 OR LOWER(e.student.lastName) LIKE ?2)")
    Page<Enrollment> searchEnrollments(AcademicYear academicYear, String text, Pageable pageable);

    @Query("SELECT e FROM Enrollment e JOIN e.groups g WHERE e.academicYear = ?1 AND (LOWER(e.student.uo) LIKE ?2 OR LOWER(e.student.name) LIKE ?2 OR LOWER(e.student.lastName) LIKE ?2) AND g = ?3")
    Page<Enrollment> searchEnrollmentsOfGroup(AcademicYear academicYear, String text, ClassGroup group, Pageable pageable);

    @Query("SELECT COUNT(e) FROM Enrollment e JOIN e.groups g WHERE g = ?1")
    long countByGroup(ClassGroup group);

    @Query("SELECT e FROM Enrollment e JOIN e.groups g WHERE g = ?1")
    List<Enrollment> findByGroup(ClassGroup group);

}
