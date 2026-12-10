package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.Grade;
import com.uniovi.tfg.entities.GroupType;
import com.uniovi.tfg.entities.Student;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.repositories.EnrollmentsRepository;
import com.uniovi.tfg.repositories.GradesRepository;
import com.uniovi.tfg.repositories.StudentsRepository;

import jakarta.persistence.EntityManager;

@SpringBootTest
@Transactional
class GradesServiceTests {

    @Autowired
    private GradesService gradesService;

    @Autowired
    private ActivitiesService activitiesService;

    @Autowired
    private EnrollmentsService enrollmentsService;

    @Autowired
    private ClassGroupsService classGroupsService;

    @Autowired
    private AcademicYearsService academicYearsService;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private UsersService usersService;

    @Autowired
    private StudentsRepository studentsRepository;

    @Autowired
    private EnrollmentsRepository enrollmentsRepository;

    @Autowired
    private GradesRepository gradesRepository;

    @Autowired
    private EntityManager entityManager;

    private AcademicYear course;
    private Activity activity;
    private User professor;
    private Enrollment first;
    private Enrollment second;
    private List<Enrollment> students;

    // Se prueban el registro y la corrección de notas de una actividad

    @BeforeEach
    void createData() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-27", "Notas", null));
        course = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
        activity = activitiesService.addActivity(new Activity(course, "Examen final",
                ExamCall.ORDINARY, new BigDecimal("10")), course);
        User user = new User("profesor.notas", "Profesor", "De Notas",
                "profesor.notas@uniovi.es");
        user.setPassword("ClaveNotas2026");
        professor = usersService.createProfessor(user);
        Student firstStudent = studentsRepository.save(new Student("UO280029", "DNI8029",
                "Lucía", "García Fernández", "uo280029@uniovi.es"));
        first = enrollmentsRepository.save(new Enrollment(firstStudent, course));
        Student secondStudent = studentsRepository.save(new Student("UO280030", "DNI8030",
                "Marta", "Pérez Alonso", "uo280030@uniovi.es"));
        second = enrollmentsRepository.save(new Enrollment(secondStudent, course));
        students = List.of(first, second);
    }

    @Test
    void saveGradesCreatesNumberAndAbsent() {
        Map<Long, String> values = new HashMap<>();
        values.put(first.getId(), "7,5");
        values.put(second.getId(), "NP");

        assertTrue(gradesService.saveGrades(activity, students, values,
                new HashMap<Long, Long>(), professor).isEmpty());
        entityManager.flush();

        Map<Long, Grade> grades = gradesService.getGradesByEnrollment(activity);
        Grade firstGrade = grades.get(first.getId());
        assertEquals(0, firstGrade.getScore().compareTo(new BigDecimal("7.5")));
        assertFalse(firstGrade.isAbsent());
        assertEquals("7,5", firstGrade.getScoreText());
        Grade secondGrade = grades.get(second.getId());
        assertTrue(secondGrade.isAbsent());
        assertNull(secondGrade.getScore());
        assertEquals("NP", secondGrade.getScoreText());
    }

    @Test
    void savingAgainWithVersionsChangesTheScore() {
        saveGrades("7,5", "NP");
        Map<Long, Grade> grades = gradesService.getGradesByEnrollment(activity);

        Map<Long, String> values = new HashMap<>();
        values.put(first.getId(), "8");
        values.put(second.getId(), "NP");
        Map<Long, Long> versions = versionsOf(grades);

        assertTrue(gradesService.saveGrades(activity, students, values, versions, professor)
                .isEmpty());
        entityManager.flush();

        assertEquals("8", gradesService.getGradesByEnrollment(activity)
                .get(first.getId()).getScoreText());
    }

    @Test
    void emptyBoxDeletesTheGrade() {
        saveGrades("7,5", "NP");
        Map<Long, Grade> grades = gradesService.getGradesByEnrollment(activity);

        Map<Long, String> values = new HashMap<>();
        values.put(first.getId(), "");
        values.put(second.getId(), "NP");

        assertTrue(gradesService.saveGrades(activity, students, values, versionsOf(grades),
                professor).isEmpty());
        entityManager.flush();

        assertNull(gradesRepository.findByEnrollmentAndActivity(first, activity));
        assertNotNull(gradesRepository.findByEnrollmentAndActivity(second, activity));
    }

    @Test
    void oldVersionReturnsConflictAndChangesNothing() {
        saveGrades("7,5", "NP");
        Map<Long, Grade> grades = gradesService.getGradesByEnrollment(activity);
        Long oldVersion = grades.get(first.getId()).getVersion();
        Grade stored = grades.get(first.getId());
        stored.setScore(new BigDecimal("9"));
        stored.setUpdatedAt(LocalDateTime.now());
        stored.setUpdatedBy(professor);
        gradesRepository.save(stored);
        entityManager.flush();

        Map<Long, String> values = new HashMap<>();
        values.put(first.getId(), "6");
        values.put(second.getId(), "NP");
        Map<Long, Long> versions = versionsOf(
                gradesService.getGradesByEnrollment(activity));
        versions.put(first.getId(), oldVersion);

        List<Enrollment> conflicts = gradesService.saveGrades(activity, students, values,
                versions, professor);

        assertEquals(1, conflicts.size());
        assertEquals(first.getId(), conflicts.get(0).getId());
        assertEquals("9", gradesRepository.findByEnrollmentAndActivity(first, activity)
                .getScoreText());
    }

    @Test
    void getRemovalsReturnsEnrollmentWithEmptyBox() {
        saveGrades("7,5", "NP");

        Map<Long, String> values = new HashMap<>();
        values.put(first.getId(), "");
        values.put(second.getId(), "NP");

        List<Enrollment> removals = gradesService.getRemovals(activity, students, values);

        assertEquals(1, removals.size());
        assertEquals(first.getId(), removals.get(0).getId());
    }

    @Test
    void activityWithGradesIsDeletedWithItsGrades() {
        saveGrades("7,5", "NP");

        assertNull(activitiesService.getDeleteError(activity));
        assertTrue(activitiesService.deleteActivity(activity));

        assertNull(activitiesService.getActivity(activity.getId()));
        assertEquals(0, gradesRepository.countByActivity(activity));
    }

    @Test
    void studentWithGradesCannotBeRemoved() {
        saveGrades("7,5", "NP");

        assertNotNull(enrollmentsService.getDeleteError(first));
        assertFalse(enrollmentsService.deleteEnrollment(first));
    }

    @Test
    void getGradesTableReturnsOnlyTheRequestedCall() {
        saveGrades("7,5", "NP");
        Activity extraordinary = activitiesService.addActivity(new Activity(course,
                "Examen extraordinario", ExamCall.EXTRAORDINARY_JUNE, new BigDecimal("10")), course);
        Map<Long, String> values = new HashMap<>();
        values.put(first.getId(), "9");
        assertTrue(gradesService.saveGrades(extraordinary, students, values,
                new HashMap<Long, Long>(), professor).isEmpty());
        entityManager.flush();

        Map<Long, Map<Long, Grade>> ordinaryTable = gradesService.getGradesTable(course,
                ExamCall.ORDINARY);
        assertEquals("7,5",
                ordinaryTable.get(first.getId()).get(activity.getId()).getScoreText());
        assertNull(ordinaryTable.get(first.getId()).get(extraordinary.getId()));

        Map<Long, Map<Long, Grade>> extraordinaryTable = gradesService.getGradesTable(course,
                ExamCall.EXTRAORDINARY_JUNE);
        assertNull(extraordinaryTable.get(first.getId()).get(activity.getId()));
        assertEquals("9",
                extraordinaryTable.get(first.getId()).get(extraordinary.getId()).getScoreText());
    }

    @Test
    void searchStudentsFiltersByGroupAndFindsAccents() {
        ClassGroup group = classGroupsService.addGroup(new ClassGroup(course, "PL-01",
                "Prácticas 1", GroupType.PRACTICE));
        first.getGroups().add(group);
        enrollmentsRepository.save(first);
        entityManager.flush();

        List<Enrollment> ofGroup = gradesService.searchStudents(course, group, null);
        assertEquals(1, ofGroup.size());
        assertEquals(first.getId(), ofGroup.get(0).getId());

        List<Enrollment> found = gradesService.searchStudents(course, null, "garcia");
        assertEquals(1, found.size());
        assertEquals(first.getId(), found.get(0).getId());
    }

    private void saveGrades(String firstText, String secondText) {
        Map<Long, String> values = new HashMap<>();
        values.put(first.getId(), firstText);
        values.put(second.getId(), secondText);
        assertTrue(gradesService.saveGrades(activity, students, values,
                new HashMap<Long, Long>(), professor).isEmpty());
        entityManager.flush();
    }

    private Map<Long, Long> versionsOf(Map<Long, Grade> grades) {
        Map<Long, Long> versions = new HashMap<>();
        for (Map.Entry<Long, Grade> entry : grades.entrySet()) {
            versions.put(entry.getKey(), entry.getValue().getVersion());
        }
        return versions;
    }

}
