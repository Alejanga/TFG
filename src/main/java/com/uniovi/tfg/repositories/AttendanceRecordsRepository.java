package com.uniovi.tfg.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.AttendanceRecord;
import com.uniovi.tfg.entities.AttendanceSession;
import com.uniovi.tfg.entities.AttendanceStatus;

@Repository
public interface AttendanceRecordsRepository extends CrudRepository<AttendanceRecord, Long> {

    @Query("SELECT r FROM AttendanceRecord r WHERE r.session = ?1 ORDER BY r.enrollment.student.lastName ASC, r.enrollment.student.name ASC")
    List<AttendanceRecord> findBySession(AttendanceSession session);

    @Modifying
    @Query("DELETE FROM AttendanceRecord r WHERE r.session = ?1")
    void deleteBySession(AttendanceSession session);

    long countBySessionAndStatus(AttendanceSession session, AttendanceStatus status);

    long countBySessionAndStatusNot(AttendanceSession session, AttendanceStatus status);

}
