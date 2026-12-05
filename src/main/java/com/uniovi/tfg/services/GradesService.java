package com.uniovi.tfg.services;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.Grade;
import com.uniovi.tfg.entities.Student;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.repositories.AcademicYearsRepository;
import com.uniovi.tfg.repositories.EnrollmentsRepository;
import com.uniovi.tfg.repositories.GradesRepository;
import com.uniovi.tfg.util.GradeValue;
import com.uniovi.tfg.util.SearchText;

import jakarta.persistence.EntityManager;

@Service
public class GradesService {

    private final GradesRepository gradesRepository;
    private final EnrollmentsRepository enrollmentsRepository;
    private final AcademicYearsRepository academicYearsRepository;
    private final EvaluationResultsService evaluationResultsService;
    private final EntityManager entityManager;

    public GradesService(GradesRepository gradesRepository,
            EnrollmentsRepository enrollmentsRepository,
            AcademicYearsRepository academicYearsRepository,
            EvaluationResultsService evaluationResultsService, EntityManager entityManager) {
        this.gradesRepository = gradesRepository;
        this.enrollmentsRepository = enrollmentsRepository;
        this.academicYearsRepository = academicYearsRepository;
        this.evaluationResultsService = evaluationResultsService;
        this.entityManager = entityManager;
    }

    public Map<Long, Grade> getGradesByEnrollment(Activity activity) {
        Map<Long, Grade> grades = new HashMap<>();
        for (Grade grade : gradesRepository.findByActivity(activity)) {
            grades.put(grade.getEnrollment().getId(), grade);
        }
        return grades;
    }

    public Map<Long, Map<Long, Grade>> getGradesTable(AcademicYear academicYear,
            ExamCall examCall) {
        Map<Long, Map<Long, Grade>> table = new HashMap<>();
        for (Grade grade : gradesRepository.findByAcademicYearAndExamCall(academicYear,
                examCall)) {
            table.computeIfAbsent(grade.getEnrollment().getId(), id -> new HashMap<>())
                    .put(grade.getActivity().getId(), grade);
        }
        return table;
    }

    public List<Grade> getGradesOfEnrollment(Enrollment enrollment) {
        return gradesRepository.findByEnrollmentOrdered(enrollment);
    }

    public Map<Long, Grade> getGradesByActivity(Enrollment enrollment) {
        Map<Long, Grade> grades = new HashMap<>();
        for (Grade grade : gradesRepository.findByEnrollmentOrdered(enrollment)) {
            grades.put(grade.getActivity().getId(), grade);
        }
        return grades;
    }

    public List<Enrollment> searchStudents(AcademicYear academicYear, ClassGroup group,
            String searchText) {
        String text = SearchText.normalize(searchText);
        List<Enrollment> enrollments = new ArrayList<>();
        for (Enrollment enrollment : enrollmentsRepository.findByAcademicYear(academicYear)) {
            if (group != null && !enrollment.getGroups().contains(group)) {
                continue;
            }
            Student student = enrollment.getStudent();
            if (!text.isEmpty() && !SearchText.normalize(student.getUo()).contains(text)
                    && !SearchText.normalize(student.getName()).contains(text)
                    && !SearchText.normalize(student.getLastName()).contains(text)) {
                continue;
            }
            enrollments.add(enrollment);
        }
        enrollments.sort(Comparator
                .comparing((Enrollment enrollment) -> enrollment.getStudent().getLastName())
                .thenComparing(enrollment -> enrollment.getStudent().getName()));
        return enrollments;
    }

    public BigDecimal getHighestScore(Activity activity) {
        return gradesRepository.findHighestScore(activity);
    }

    public long countGrades(Activity activity) {
        return gradesRepository.countByActivity(activity);
    }

    public List<Enrollment> getStudents(Activity activity, ClassGroup group) {
        List<Enrollment> enrollments = new ArrayList<>();
        for (Enrollment enrollment : enrollmentsRepository
                .findByAcademicYear(activity.getAcademicYear())) {
            if (group == null || enrollment.getGroups().contains(group)) {
                enrollments.add(enrollment);
            }
        }
        enrollments.sort(Comparator
                .comparing((Enrollment enrollment) -> enrollment.getStudent().getLastName())
                .thenComparing(enrollment -> enrollment.getStudent().getName()));
        return enrollments;
    }

    public Map<Long, String> checkValues(Activity activity, List<Enrollment> enrollments,
            Map<Long, String> values) {
        Map<Long, String> errors = new LinkedHashMap<>();
        for (Enrollment enrollment : enrollments) {
            GradeValue value = GradeValue.parse(values.get(enrollment.getId()),
                    activity.getMaxScore());
            if (value.hasError()) {
                errors.put(enrollment.getId(), value.getError());
            }
        }
        return errors;
    }

    public List<Enrollment> getRemovals(Activity activity, List<Enrollment> enrollments,
            Map<Long, String> values) {
        List<Enrollment> removals = new ArrayList<>();
        Map<Long, Grade> grades = getGradesByEnrollment(activity);
        for (Enrollment enrollment : enrollments) {
            if (!grades.containsKey(enrollment.getId())) {
                continue;
            }
            GradeValue value = GradeValue.parse(values.get(enrollment.getId()),
                    activity.getMaxScore());
            if (value.isEmpty()) {
                removals.add(enrollment);
            }
        }
        return removals;
    }

    @Transactional
    public List<Enrollment> saveGrades(Activity activity, List<Enrollment> enrollments,
            Map<Long, String> values, Map<Long, Long> versions, User user) {
        // Se bloquea el curso para que no se crucen dos guardados de notas
        academicYearsRepository.findByIdForUpdate(activity.getAcademicYear().getId());
        List<Enrollment> conflicts = new ArrayList<>();
        Map<Long, Grade> grades = getGradesByEnrollment(activity);
        for (Enrollment enrollment : enrollments) {
            Grade stored = grades.get(enrollment.getId());
            if (stored != null) {
                entityManager.refresh(stored);
            }
            Long version = versions.get(enrollment.getId());
            if (version == null) {
                if (stored != null) {
                    conflicts.add(enrollment);
                }
            } else if (stored == null || !version.equals(stored.getVersion())) {
                conflicts.add(enrollment);
            }
        }
        if (!conflicts.isEmpty()) {
            return conflicts;
        }
        LocalDateTime now = LocalDateTime.now();
        List<Enrollment> changed = new ArrayList<>();
        for (Enrollment enrollment : enrollments) {
            Grade stored = grades.get(enrollment.getId());
            GradeValue value = GradeValue.parse(values.get(enrollment.getId()),
                    activity.getMaxScore());
            if (value.isEmpty()) {
                if (stored != null) {
                    gradesRepository.delete(stored);
                    changed.add(enrollment);
                }
            } else if (value.isAbsent()) {
                if (stored == null) {
                    gradesRepository.save(
                            new Grade(enrollment, activity, null, true, now, user));
                    changed.add(enrollment);
                } else if (!stored.isAbsent()) {
                    stored.setAbsent(true);
                    stored.setScore(null);
                    stored.setUpdatedAt(now);
                    stored.setUpdatedBy(user);
                    gradesRepository.save(stored);
                    changed.add(enrollment);
                }
            } else if (stored == null) {
                gradesRepository.save(new Grade(enrollment, activity, value.getScore(), false,
                        now, user));
                changed.add(enrollment);
            } else if (stored.isAbsent() || stored.getScore() == null
                    || stored.getScore().compareTo(value.getScore()) != 0) {
                stored.setAbsent(false);
                stored.setScore(value.getScore());
                stored.setUpdatedAt(now);
                stored.setUpdatedBy(user);
                gradesRepository.save(stored);
                changed.add(enrollment);
            }
        }
        for (Enrollment enrollment : changed) {
            evaluationResultsService.markOutdated(enrollment, activity.getExamCall());
        }
        return new ArrayList<Enrollment>();
    }

}
