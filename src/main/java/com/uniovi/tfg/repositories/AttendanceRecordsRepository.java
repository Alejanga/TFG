package com.uniovi.tfg.repositories;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.AttendanceRecord;
import com.uniovi.tfg.entities.AttendanceSession;
import com.uniovi.tfg.entities.AttendanceStatus;
import com.uniovi.tfg.entities.Enrollment;

@Repository
public interface AttendanceRecordsRepository extends CrudRepository<AttendanceRecord, Long> {

    @Query("SELECT r FROM AttendanceRecord r WHERE r.session = ?1 ORDER BY r.enrollment.student.lastName ASC, r.enrollment.student.name ASC")
    List<AttendanceRecord> findBySession(AttendanceSession session);

    @Query("SELECT r FROM AttendanceRecord r WHERE r.session.academicYear = ?1 AND r.session.date >= ?4 AND r.session.date <= ?5 AND (?2 IS NULL OR r.enrollment.id = ?2) AND (?3 IS NULL OR r.session.group.id = ?3) ORDER BY r.session.date DESC, r.session.startTime DESC, r.enrollment.student.lastName ASC, r.enrollment.student.name ASC")
    List<AttendanceRecord> findHistory(AcademicYear academicYear, Long enrollmentId, Long groupId,
            LocalDate from, LocalDate to);

    @Query("SELECT r FROM AttendanceRecord r WHERE r.enrollment = ?1 ORDER BY r.session.date DESC, r.session.startTime DESC")
    List<AttendanceRecord> findByEnrollment(Enrollment enrollment);

    @Modifying
    @Query("DELETE FROM AttendanceRecord r WHERE r.session = ?1")
    void deleteBySession(AttendanceSession session);

    long countByEnrollment(Enrollment enrollment);

    long countBySessionAndStatus(AttendanceSession session, AttendanceStatus status);

    long countBySessionAndStatusNot(AttendanceSession session, AttendanceStatus status);

}
