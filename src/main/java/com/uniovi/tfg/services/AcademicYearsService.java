package com.uniovi.tfg.services;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.repositories.AcademicYearsRepository;
import com.uniovi.tfg.repositories.AttendanceSessionsRepository;
import com.uniovi.tfg.repositories.EnrollmentsRepository;
import com.uniovi.tfg.repositories.TeacherAssignmentsRepository;

@Service
public class AcademicYearsService {

    private final AcademicYearsRepository academicYearsRepository;
    private final TeacherAssignmentsRepository teacherAssignmentsRepository;
    private final EnrollmentsRepository enrollmentsRepository;
    private final AttendanceSessionsRepository attendanceSessionsRepository;

    public AcademicYearsService(AcademicYearsRepository academicYearsRepository,
            TeacherAssignmentsRepository teacherAssignmentsRepository,
            EnrollmentsRepository enrollmentsRepository,
            AttendanceSessionsRepository attendanceSessionsRepository) {
        this.academicYearsRepository = academicYearsRepository;
        this.teacherAssignmentsRepository = teacherAssignmentsRepository;
        this.enrollmentsRepository = enrollmentsRepository;
        this.attendanceSessionsRepository = attendanceSessionsRepository;
    }

    public AcademicYear getAcademicYear(Long id) {
        return academicYearsRepository.findById(id).orElse(null);
    }

    public AcademicYear getAcademicYearOfSubject(Subject subject, Integer startYear) {
        return academicYearsRepository.findBySubjectAndStartYear(subject, startYear);
    }

    public List<AcademicYear> getAcademicYears(Subject subject, User user) {
        if (user != null && RolesService.ADMIN.equals(user.getRole())) {
            return academicYearsRepository.findBySubjectOrderByStartYearDesc(subject);
        }
        return teacherAssignmentsRepository.findAcademicYearsOfProfessorAndSubject(user, subject);
    }

    public Map<Long, List<AcademicYear>> getAcademicYearsBySubject(List<Subject> subjects, User user) {
        Map<Long, List<AcademicYear>> result = new LinkedHashMap<>();
        if (subjects == null || subjects.isEmpty() || user == null) {
            return result;
        }
        List<AcademicYear> academicYears;
        if (RolesService.ADMIN.equals(user.getRole())) {
            academicYears = academicYearsRepository.findBySubjectInOrderByStartYearDesc(subjects);
        } else {
            Set<Long> subjectIds = new HashSet<>();
            for (Subject subject : subjects) {
                subjectIds.add(subject.getId());
            }
            academicYears = new ArrayList<>();
            for (AcademicYear academicYear : teacherAssignmentsRepository.findAcademicYearsOfProfessor(user)) {
                if (subjectIds.contains(academicYear.getSubject().getId())) {
                    academicYears.add(academicYear);
                }
            }
        }
        for (AcademicYear academicYear : academicYears) {
            Long subjectId = academicYear.getSubject().getId();
            List<AcademicYear> years = result.get(subjectId);
            if (years == null) {
                years = new ArrayList<>();
                result.put(subjectId, years);
            }
            years.add(academicYear);
        }
        return result;
    }

    public AcademicYear addAcademicYear(AcademicYear academicYear) {
        return academicYearsRepository.save(academicYear);
    }

    public boolean hasEnrollments(AcademicYear academicYear) {
        return enrollmentsRepository.countByAcademicYear(academicYear) > 0;
    }

    public long countSessionsOutside(AcademicYear academicYear, LocalDate from, LocalDate to) {
        return attendanceSessionsRepository.countSessionsOutside(academicYear, from, to);
    }

    @Transactional
    public boolean updateAcademicYear(Long id, AcademicYear form) {
        AcademicYear stored = academicYearsRepository.findById(id).orElse(null);
        if (stored == null || form.getVersion() == null
                || !form.getVersion().equals(stored.getVersion())) {
            return false;
        }
        stored.setStartYear(form.getStartYear());
        stored.setEndYear(form.getEndYear());
        stored.setStartDate(form.getStartDate());
        stored.setEndDate(form.getEndDate());
        academicYearsRepository.save(stored);
        return true;
    }

}
