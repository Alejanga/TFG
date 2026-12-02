package com.uniovi.tfg.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.TeacherAssignment;
import com.uniovi.tfg.entities.User;

@Repository
public interface TeacherAssignmentsRepository extends CrudRepository<TeacherAssignment, Long> {

    @Query("SELECT a FROM TeacherAssignment a WHERE a.academicYear = ?1 ORDER BY a.professor.lastName, a.professor.name")
    List<TeacherAssignment> findByAcademicYear(AcademicYear academicYear);

    TeacherAssignment findByProfessorAndAcademicYear(User professor, AcademicYear academicYear);

    boolean existsByProfessorAndAcademicYear(User professor, AcademicYear academicYear);

    long countByAcademicYear(AcademicYear academicYear);

    long countByProfessor(User professor);

    @Query("SELECT a.academicYear FROM TeacherAssignment a WHERE a.professor = ?1 ORDER BY a.academicYear.startYear DESC")
    List<AcademicYear> findAcademicYearsOfProfessor(User professor);

    @Query("SELECT a.academicYear FROM TeacherAssignment a WHERE a.professor = ?1 AND a.academicYear.subject = ?2 ORDER BY a.academicYear.startYear DESC")
    List<AcademicYear> findAcademicYearsOfProfessorAndSubject(User professor, Subject subject);

}
