package com.uniovi.tfg.services;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.AttendanceRecord;
import com.uniovi.tfg.entities.AttendanceSession;
import com.uniovi.tfg.entities.AttendanceStatus;
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.repositories.AttendanceRecordsRepository;
import com.uniovi.tfg.repositories.AttendanceSessionsRepository;
import com.uniovi.tfg.repositories.EnrollmentsRepository;

@Service
public class AttendanceSessionsService {

    private final AttendanceSessionsRepository attendanceSessionsRepository;
    private final AttendanceRecordsRepository attendanceRecordsRepository;
    private final EnrollmentsRepository enrollmentsRepository;

    public AttendanceSessionsService(AttendanceSessionsRepository attendanceSessionsRepository,
            AttendanceRecordsRepository attendanceRecordsRepository,
            EnrollmentsRepository enrollmentsRepository) {
        this.attendanceSessionsRepository = attendanceSessionsRepository;
        this.attendanceRecordsRepository = attendanceRecordsRepository;
        this.enrollmentsRepository = enrollmentsRepository;
    }

    public AttendanceSession getSession(Long id) {
        return attendanceSessionsRepository.findById(id).orElse(null);
    }

    public List<AttendanceSession> getSessions(AcademicYear academicYear, ClassGroup group) {
        if (group == null) {
            return attendanceSessionsRepository.findByAcademicYearOrderByDateDescStartTimeDesc(academicYear);
        }
        return attendanceSessionsRepository.findByGroupOrderByDateDescStartTimeDesc(group);
    }

    public AttendanceSession getSessionAt(ClassGroup group, LocalDate date, LocalTime startTime) {
        return attendanceSessionsRepository.findByGroupAndDateAndStartTime(group, date, startTime);
    }

    public boolean hasRegisteredAttendance(AttendanceSession session) {
        return attendanceRecordsRepository.countBySessionAndStatusNot(session, AttendanceStatus.PENDING) > 0;
    }

    @Transactional
    public AttendanceSession addSession(AttendanceSession session) {
        session.setDescription(normalizeDescription(session.getDescription()));
        session.setLastModified(LocalDateTime.now());
        attendanceSessionsRepository.save(session);
        createPendingRecords(session);
        return session;
    }

    @Transactional
    public boolean updateSession(Long id, AttendanceSession form) {
        AttendanceSession stored = attendanceSessionsRepository.findById(id).orElse(null);
        if (stored == null || form.getVersion() == null
                || !form.getVersion().equals(stored.getVersion())) {
            return false;
        }
        boolean groupChanged = !stored.getGroup().getId().equals(form.getGroup().getId());
        stored.setDate(form.getDate());
        stored.setStartTime(form.getStartTime());
        stored.setDescription(normalizeDescription(form.getDescription()));
        stored.setLastModified(LocalDateTime.now());
        if (groupChanged) {
            // La lista de alumnos se rehace con las matrículas del grupo nuevo
            attendanceRecordsRepository.deleteBySession(stored);
            stored.setGroup(form.getGroup());
        }
        attendanceSessionsRepository.save(stored);
        if (groupChanged) {
            createPendingRecords(stored);
        }
        return true;
    }

    @Transactional
    public boolean deleteSession(AttendanceSession session) {
        if (hasRegisteredAttendance(session)) {
            return false;
        }
        attendanceRecordsRepository.deleteBySession(session);
        attendanceSessionsRepository.delete(session);
        return true;
    }

    public long countByStatus(AttendanceSession session, AttendanceStatus status) {
        return attendanceRecordsRepository.countBySessionAndStatus(session, status);
    }

    private void createPendingRecords(AttendanceSession session) {
        for (Enrollment enrollment : enrollmentsRepository.findByGroup(session.getGroup())) {
            attendanceRecordsRepository.save(
                    new AttendanceRecord(session, enrollment, AttendanceStatus.PENDING));
        }
    }

    private String normalizeDescription(String description) {
        if (description == null) {
            return null;
        }
        String trimmed = description.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

}
