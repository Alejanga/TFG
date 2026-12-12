package com.uniovi.tfg.services;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.EvaluationCriteria;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.repositories.AcademicYearsRepository;
import com.uniovi.tfg.repositories.ActivitiesRepository;
import com.uniovi.tfg.repositories.AttendanceSessionsRepository;
import com.uniovi.tfg.repositories.ClassGroupsRepository;
import com.uniovi.tfg.repositories.EnrollmentsRepository;
import com.uniovi.tfg.repositories.EvaluationCriteriaRepository;
import com.uniovi.tfg.repositories.ExamStatementsRepository;
import com.uniovi.tfg.repositories.ImportRecordsRepository;
import com.uniovi.tfg.repositories.MaterialsRepository;
import com.uniovi.tfg.repositories.TeacherAssignmentsRepository;

@Service
public class AcademicYearsService {

    private final AcademicYearsRepository academicYearsRepository;
    private final TeacherAssignmentsRepository teacherAssignmentsRepository;
    private final EnrollmentsRepository enrollmentsRepository;
    private final AttendanceSessionsRepository attendanceSessionsRepository;
    private final ClassGroupsRepository classGroupsRepository;
    private final ImportRecordsRepository importRecordsRepository;
    private final MaterialsRepository materialsRepository;
    private final ActivitiesRepository activitiesRepository;
    private final ExamStatementsRepository examStatementsRepository;
    private final EvaluationCriteriaRepository evaluationCriteriaRepository;

    public AcademicYearsService(AcademicYearsRepository academicYearsRepository,
            TeacherAssignmentsRepository teacherAssignmentsRepository,
            EnrollmentsRepository enrollmentsRepository,
            AttendanceSessionsRepository attendanceSessionsRepository,
            ClassGroupsRepository classGroupsRepository,
            ImportRecordsRepository importRecordsRepository,
            MaterialsRepository materialsRepository,
            ActivitiesRepository activitiesRepository,
            ExamStatementsRepository examStatementsRepository,
            EvaluationCriteriaRepository evaluationCriteriaRepository) {
        this.academicYearsRepository = academicYearsRepository;
        this.teacherAssignmentsRepository = teacherAssignmentsRepository;
        this.enrollmentsRepository = enrollmentsRepository;
        this.attendanceSessionsRepository = attendanceSessionsRepository;
        this.classGroupsRepository = classGroupsRepository;
        this.importRecordsRepository = importRecordsRepository;
        this.materialsRepository = materialsRepository;
        this.activitiesRepository = activitiesRepository;
        this.examStatementsRepository = examStatementsRepository;
        this.evaluationCriteriaRepository = evaluationCriteriaRepository;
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

    public List<AcademicYear> getCurrentAcademicYears(User user) {
        List<AcademicYear> result = new ArrayList<>();
        if (user == null || RolesService.ADMIN.equals(user.getRole())) {
            return result;
        }
        for (AcademicYear academicYear : teacherAssignmentsRepository.findAcademicYearsOfProfessor(user)) {
            if (!academicYear.isFinished()) {
                result.add(academicYear);
            }
        }
        result.sort(Comparator.comparing((AcademicYear academicYear) -> academicYear.getSubject().getName())
                .thenComparing(AcademicYear::getStartYear));
        return result;
    }

    public List<AcademicYear> getOtherAcademicYears(AcademicYear academicYear) {
        List<AcademicYear> result = new ArrayList<>();
        for (AcademicYear other : academicYearsRepository
                .findBySubjectOrderByStartYearDesc(academicYear.getSubject())) {
            if (!other.getId().equals(academicYear.getId())) {
                result.add(other);
            }
        }
        return result;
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

    public long countEnrollments(AcademicYear academicYear) {
        return enrollmentsRepository.countByAcademicYear(academicYear);
    }

    public long countSessions(AcademicYear academicYear) {
        return attendanceSessionsRepository.countByAcademicYear(academicYear);
    }

    public long countMaterials(AcademicYear academicYear) {
        return materialsRepository.countByAcademicYear(academicYear);
    }

    public long countStatements(AcademicYear academicYear) {
        return examStatementsRepository.countByActivityAcademicYear(academicYear);
    }

    public long countActivities(AcademicYear academicYear) {
        return activitiesRepository.countByAcademicYear(academicYear);
    }

    public long countGroups(AcademicYear academicYear) {
        return classGroupsRepository.countByAcademicYear(academicYear);
    }

    public long countAssignments(AcademicYear academicYear) {
        return teacherAssignmentsRepository.countByAcademicYear(academicYear);
    }

    public long countSessionsOutside(AcademicYear academicYear, LocalDate from, LocalDate to) {
        return attendanceSessionsRepository.countSessionsOutside(academicYear, from, to);
    }

    public long countActivitiesOutside(AcademicYear academicYear, LocalDate from, LocalDate to) {
        return activitiesRepository.countActivitiesOutside(academicYear, from, to);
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

    @Transactional
    public boolean deleteAcademicYear(AcademicYear academicYear) {
        if (countEnrollments(academicYear) > 0 || countSessions(academicYear) > 0
                || countMaterials(academicYear) > 0 || countStatements(academicYear) > 0) {
            return false;
        }
        importRecordsRepository.deleteAll(importRecordsRepository.findByAcademicYear(academicYear));
        teacherAssignmentsRepository
                .deleteAll(teacherAssignmentsRepository.findByAcademicYear(academicYear));
        for (EvaluationCriteria criteria : evaluationCriteriaRepository
                .findByAcademicYear(academicYear)) {
            evaluationCriteriaRepository.delete(criteria);
        }
        activitiesRepository.deleteAll(
                activitiesRepository.findByAcademicYearOrderByExamCallAscNameAsc(academicYear));
        classGroupsRepository.deleteAll(
                classGroupsRepository.findByAcademicYearOrderByCodeAsc(academicYear));
        academicYearsRepository.delete(academicYear);
        return true;
    }

}
