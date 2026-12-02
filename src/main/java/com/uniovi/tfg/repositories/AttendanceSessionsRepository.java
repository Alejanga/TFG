package com.uniovi.tfg.repositories;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.AttendanceSession;
import com.uniovi.tfg.entities.ClassGroup;

@Repository
public interface AttendanceSessionsRepository extends CrudRepository<AttendanceSession, Long> {

    List<AttendanceSession> findByAcademicYearOrderByDateDescStartTimeDesc(AcademicYear academicYear);

    List<AttendanceSession> findByGroupOrderByDateDescStartTimeDesc(ClassGroup group);

    AttendanceSession findByGroupAndDateAndStartTime(ClassGroup group, LocalDate date, LocalTime startTime);

    long countByGroup(ClassGroup group);

    long countByAcademicYear(AcademicYear academicYear);

    @Query("SELECT COUNT(s) FROM AttendanceSession s WHERE s.academicYear = ?1 AND (s.date < ?2 OR s.date > ?3)")
    long countSessionsOutside(AcademicYear academicYear, LocalDate from, LocalDate to);

}
