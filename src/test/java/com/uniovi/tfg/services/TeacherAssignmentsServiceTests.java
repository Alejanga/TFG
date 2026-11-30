package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.TeacherAssignment;
import com.uniovi.tfg.entities.User;

@SpringBootTest
@Transactional
class TeacherAssignmentsServiceTests {

    @Autowired
    private TeacherAssignmentsService teacherAssignmentsService;

    @Autowired
    private UsersService usersService;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private AcademicYearsService academicYearsService;

    private AcademicYear course;

    // Se prueban las asignaciones de profesores a un curso

    @BeforeEach
    void createCourse() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-02", "Asignaciones", null));
        course = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
    }

    @Test
    void activeProfessorIsAssigned() {
        User professor = createProfessor("profesor.uno");

        assertTrue(teacherAssignmentsService.assignProfessor(professor, course));

        List<TeacherAssignment> assignments = teacherAssignmentsService
                .getAssignmentsOfAcademicYear(course);
        assertEquals(1, assignments.size());
        assertEquals(professor, assignments.get(0).getProfessor());
    }

    @Test
    void sameProfessorIsNotAssignedTwice() {
        User professor = createProfessor("profesor.dos");
        teacherAssignmentsService.assignProfessor(professor, course);

        assertFalse(teacherAssignmentsService.assignProfessor(professor, course));
        assertEquals(1, teacherAssignmentsService.getAssignmentsOfAcademicYear(course).size());
    }

    @Test
    void deactivatedAccountAndAdminCannotBeAssigned() {
        User professor = createProfessor("profesor.tres");
        usersService.setActive(professor, false);
        User admin = usersService.getUserByUsername("admin");

        assertFalse(teacherAssignmentsService.assignProfessor(professor, course));
        assertFalse(teacherAssignmentsService.assignProfessor(admin, course));
        assertTrue(teacherAssignmentsService.getAssignmentsOfAcademicYear(course).isEmpty());
    }

    @Test
    void availableProfessorsExcludeAssignedAndDeactivated() {
        User assigned = createProfessor("profesor.asignado");
        User available = createProfessor("profesor.libre");
        User deactivated = createProfessor("profesor.baja");
        teacherAssignmentsService.assignProfessor(assigned, course);
        usersService.setActive(deactivated, false);

        List<User> professors = teacherAssignmentsService.getAvailableProfessors(course);

        assertTrue(professors.contains(available));
        assertFalse(professors.contains(assigned));
        assertFalse(professors.contains(deactivated));
    }

    private User createProfessor(String username) {
        User user = new User(username, "Profesor", "De Prueba", username + "@uniovi.es");
        user.setPassword("ClaveProfesorPrueba2026");
        return usersService.createProfessor(user);
    }

}
