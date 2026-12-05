package com.uniovi.tfg.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Subject;

import jakarta.persistence.LockModeType;

@Repository
public interface AcademicYearsRepository extends CrudRepository<AcademicYear, Long> {

    List<AcademicYear> findBySubjectOrderByStartYearDesc(Subject subject);

    long countBySubject(Subject subject);

    List<AcademicYear> findBySubjectInOrderByStartYearDesc(List<Subject> subjects);

    AcademicYear findBySubjectAndStartYear(Subject subject, Integer startYear);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM AcademicYear a WHERE a.id = ?1")
    AcademicYear findByIdForUpdate(Long id);

}
