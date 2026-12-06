package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.Grade;
import com.uniovi.tfg.entities.Student;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.repositories.EnrollmentsRepository;
import com.uniovi.tfg.repositories.GradesRepository;
import com.uniovi.tfg.repositories.StudentsRepository;

import jakarta.persistence.EntityManager;

@SpringBootTest
@Transactional
class ActivitiesServiceTests {

    @Autowired
    private ActivitiesService activitiesService;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private AcademicYearsService academicYearsService;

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

    // Se prueba el alta, la edición y la eliminación de actividades de evaluación

    @BeforeEach
    void createCourse() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-23", "Actividades",
                null));
        course = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
    }

    @Test
    void addedActivityIsStoredInTheCourse() {
        Activity activity = activitiesService.addActivity(new Activity(course, "  Examen final  ",
                ExamCall.ORDINARY, new BigDecimal("10")), course);

        Activity stored = activitiesService.getActivity(activity.getId());
        assertEquals(course.getId(), stored.getAcademicYear().getId());
        assertEquals("Examen final", stored.getName());
        assertEquals(ExamCall.ORDINARY, stored.getExamCall());
        assertEquals("10", stored.getMaxScoreText());
    }

    @Test
    void updateActivityDoesNotChangeTheCourse() {
        Activity activity = activitiesService.addActivity(new Activity(course, "Examen final",
                ExamCall.ORDINARY, new BigDecimal("10")), course);
        AcademicYear otherCourse = createCourse(2027);
        Activity form = new Activity(otherCourse, "Examen final corregido",
                ExamCall.EXTRAORDINARY, new BigDecimal("7.5"));
        form.setId(activity.getId());
        form.setVersion(activity.getVersion());

        assertTrue(activitiesService.updateActivity(activity.getId(), form));

        Activity stored = activitiesService.getActivity(activity.getId());
        assertEquals(course.getId(), stored.getAcademicYear().getId());
        assertEquals("Examen final corregido", stored.getName());
        assertEquals(ExamCall.EXTRAORDINARY, stored.getExamCall());
        assertEquals("7,5", stored.getMaxScoreText());
    }

    @Test
    void updateActivityWithOldVersionReturnsFalse() {
        Activity activity = activitiesService.addActivity(new Activity(course, "Examen parcial",
                ExamCall.ORDINARY, new BigDecimal("10")), course);
        Long oldVersion = activity.getVersion();
        Activity form = new Activity(course, "Examen parcial corregido", ExamCall.ORDINARY,
                new BigDecimal("9"));
        form.setId(activity.getId());
        form.setVersion(oldVersion);
        assertTrue(activitiesService.updateActivity(activity.getId(), form));
        // La versión de la entidad solo cambia al escribir en la base de datos
        entityManager.flush();

        Activity staleForm = new Activity(course, "Otro nombre", ExamCall.ORDINARY,
                new BigDecimal("8"));
        staleForm.setId(activity.getId());
        staleForm.setVersion(oldVersion);

        assertFalse(activitiesService.updateActivity(activity.getId(), staleForm));
        assertEquals("Examen parcial corregido",
                activitiesService.getActivity(activity.getId()).getName());
    }

    @Test
    void deleteActivityRemovesIt() {
        Activity activity = activitiesService.addActivity(new Activity(course, "Examen final",
                ExamCall.ORDINARY, new BigDecimal("10")), course);

        assertTrue(activitiesService.deleteActivity(activity));

        assertNull(activitiesService.getActivity(activity.getId()));
    }

    @Test
    void deleteErrorWithOneGradeUsesTheSingular() {
        Activity activity = activitiesService.addActivity(new Activity(course, "Examen final",
                ExamCall.ORDINARY, new BigDecimal("10")), course);
        Student student = studentsRepository.save(new Student("UO280044", "DNI8044", "Nuria",
                "Suárez Blanco", "uo280044@uniovi.es"));
        Enrollment enrollment = enrollmentsRepository.save(new Enrollment(student, course));
        User user = new User("profesor.actividades", "Profesor", "De Actividades",
                "profesor.actividades@uniovi.es");
        user.setPassword("ClaveActividades2026");
        User professor = usersService.createProfessor(user);
        gradesRepository.save(new Grade(enrollment, activity, new BigDecimal("7"), false,
                LocalDateTime.now(), professor));

        assertEquals("No se puede eliminar la actividad porque tiene 1 nota guardada.",
                activitiesService.getDeleteError(activity));
    }

    @Test
    void courseWithoutStudentsIsDeletedWithItsActivities() {
        Activity activity = activitiesService.addActivity(new Activity(course, "Examen final",
                ExamCall.ORDINARY, new BigDecimal("10")), course);

        assertTrue(academicYearsService.deleteAcademicYear(course));

        assertNull(academicYearsService.getAcademicYear(course.getId()));
        assertNull(activitiesService.getActivity(activity.getId()));
    }

    private AcademicYear createCourse(int startYear) {
        return academicYearsService.addAcademicYear(new AcademicYear(course.getSubject(),
                startYear, startYear + 1, LocalDate.of(startYear, 9, 7),
                LocalDate.of(startYear + 1, 7, 9)));
    }

}
