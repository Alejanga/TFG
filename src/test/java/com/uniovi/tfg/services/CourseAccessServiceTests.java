package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.TeacherAssignment;
import com.uniovi.tfg.entities.User;

@SpringBootTest
@Transactional
class CourseAccessServiceTests {

    @Autowired
    private CourseAccessService courseAccessService;

    @Autowired
    private UsersService usersService;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private AcademicYearsService academicYearsService;

    @Autowired
    private TeacherAssignmentsService teacherAssignmentsService;

    private Subject subject;
    private AcademicYear course2025;
    private AcademicYear course2026;
    private User professor;

    // Se prueba a qué cursos puede entrar cada usuario. Cada prueba deshace sus cambios.

    @BeforeEach
    void createData() {
        subject = subjectsService.addSubject(new Subject("PRUEBA-01", "Asignatura de prueba", null));
        course2025 = academicYearsService.addAcademicYear(new AcademicYear(subject, 2025, 2026,
                LocalDate.of(2025, 9, 8), LocalDate.of(2026, 7, 10)));
        course2026 = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
        User user = new User("profesor.acceso", "Profesor", "Acceso", "profesor.acceso@uniovi.es");
        user.setPassword("ClaveProfesorAcceso2026");
        professor = usersService.createProfessor(user);
    }

    @Test
    void assignedProfessorCanAccessCourseAndSubject() {
        teacherAssignmentsService.assignProfessor(professor, course2026);

        assertTrue(courseAccessService.canAccessCourse(professor, course2026));
        assertTrue(courseAccessService.canAccessSubject(professor, subject));
    }

    @Test
    void professorWithoutAssignmentCannotAccess() {
        assertFalse(courseAccessService.canAccessCourse(professor, course2026));
        assertFalse(courseAccessService.canAccessSubject(professor, subject));
    }

    @Test
    void assignmentToOneCourseDoesNotGiveAccessToAnother() {
        teacherAssignmentsService.assignProfessor(professor, course2026);

        assertFalse(courseAccessService.canAccessCourse(professor, course2025));
    }

    @Test
    void adminCanAccessAnyCourse() {
        User admin = usersService.getUserByUsername("admin");

        assertTrue(courseAccessService.canAccessCourse(admin, course2025));
        assertTrue(courseAccessService.canAccessSubject(admin, subject));
    }

    @Test
    void deactivatedProfessorCannotAccess() {
        teacherAssignmentsService.assignProfessor(professor, course2026);
        usersService.setActive(professor, false);

        assertFalse(courseAccessService.canAccessCourse(professor, course2026));
    }

    @Test
    void professorAssignedToAnotherCourseCanViewMaterials() {
        teacherAssignmentsService.assignProfessor(professor, course2026);

        assertTrue(courseAccessService.canViewMaterials(professor, course2025));
    }

    @Test
    void professorOfAnotherSubjectCannotViewMaterials() {
        Subject otherSubject = subjectsService
                .addSubject(new Subject("PRUEBA-02", "Otra asignatura", null));
        AcademicYear otherCourse = academicYearsService.addAcademicYear(
                new AcademicYear(otherSubject, 2026, 2027, LocalDate.of(2026, 9, 7),
                        LocalDate.of(2027, 7, 9)));
        teacherAssignmentsService.assignProfessor(professor, otherCourse);

        assertFalse(courseAccessService.canViewMaterials(professor, course2026));
    }

    @Test
    void deactivatedProfessorCannotViewMaterials() {
        teacherAssignmentsService.assignProfessor(professor, course2026);
        usersService.setActive(professor, false);

        assertFalse(courseAccessService.canViewMaterials(professor, course2025));
    }

    @Test
    void adminCanViewMaterialsOfAnyCourse() {
        User admin = usersService.getUserByUsername("admin");

        assertTrue(courseAccessService.canViewMaterials(admin, course2025));
    }

    @Test
    void removedAssignmentNoLongerGivesAccess() {
        teacherAssignmentsService.assignProfessor(professor, course2026);
        TeacherAssignment assignment = teacherAssignmentsService
                .getAssignmentsOfAcademicYear(course2026).get(0);

        teacherAssignmentsService.removeAssignment(assignment);

        assertFalse(courseAccessService.canAccessCourse(professor, course2026));
    }

    @Test
    void activeCourseIsDroppedWhenAssignmentIsRemoved() {
        MockHttpSession session = new MockHttpSession();
        teacherAssignmentsService.assignProfessor(professor, course2026);
        courseAccessService.setActiveCourse(session, course2026);

        assertEquals(course2026, courseAccessService.getActiveCourse(session, professor));

        // La sesión sigue abierta, pero el acceso se vuelve a comprobar
        teacherAssignmentsService.removeAssignment(teacherAssignmentsService
                .getAssignmentsOfAcademicYear(course2026).get(0));

        assertNull(courseAccessService.getActiveCourse(session, professor));
        assertNull(session.getAttribute("activeCourseId"));
    }

}
