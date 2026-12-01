package com.uniovi.tfg.services;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.AttendanceRecord;
import com.uniovi.tfg.entities.AttendanceStatus;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.repositories.AttendanceRecordsRepository;

@Service
public class AttendanceRecordsService {

    private final AttendanceRecordsRepository attendanceRecordsRepository;

    public AttendanceRecordsService(AttendanceRecordsRepository attendanceRecordsRepository) {
        this.attendanceRecordsRepository = attendanceRecordsRepository;
    }

    public List<AttendanceRecord> getHistory(AcademicYear academicYear, Long enrollmentId, Long groupId,
            LocalDate from, LocalDate to) {
        return attendanceRecordsRepository.findHistory(academicYear, enrollmentId, groupId, from, to);
    }

    public List<AttendanceRecord> getRecordsOfEnrollment(Enrollment enrollment) {
        return attendanceRecordsRepository.findByEnrollment(enrollment);
    }

    public long count(List<AttendanceRecord> records, AttendanceStatus status) {
        long total = 0;
        for (AttendanceRecord record : records) {
            if (record.getStatus() == status) {
                total++;
            }
        }
        return total;
    }

}
