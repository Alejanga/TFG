package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.GroupType;
import com.uniovi.tfg.entities.Material;
import com.uniovi.tfg.entities.MaterialType;
import com.uniovi.tfg.entities.Student;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.repositories.EnrollmentsRepository;
import com.uniovi.tfg.repositories.StudentsRepository;

@SpringBootTest
@Transactional
class AcademicYearsServiceTests {

    @Autowired
    private AcademicYearsService academicYearsService;

    @Autowired
    private ClassGroupsService classGroupsService;

    @Autowired
    private TeacherAssignmentsService teacherAssignmentsService;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private UsersService usersService;

    @Autowired
    private StudentsRepository studentsRepository;

    @Autowired
    private EnrollmentsRepository enrollmentsRepository;

    @Autowired
    private MaterialsService materialsService;

    private AcademicYear course;

    // Se prueba la eliminación de un curso académico

    @BeforeEach
    void createCourse() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-20", "Cursos", null));
        course = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
    }

    @Test
    void courseWithEnrollmentsIsNotDeleted() {
        Student student = studentsRepository.save(new Student("UO280001", "DNI8001", "Alumno",
                "De Prueba", "uo280001@uniovi.es"));
        enrollmentsRepository.save(new Enrollment(student, course));

        assertFalse(academicYearsService.deleteAcademicYear(course));
        assertNotNull(academicYearsService.getAcademicYear(course.getId()));
    }

    @Test
    void courseWithoutStudentsIsDeletedWithGroupsAndAssignments() {
        classGroupsService.addGroup(new ClassGroup(course, "T-01", "Teoría 1", GroupType.THEORY));
        classGroupsService.addGroup(new ClassGroup(course, "PL-01", "Prácticas 1",
                GroupType.PRACTICE));
        User professor = createProfessor("profesor.curso");
        teacherAssignmentsService.assignProfessor(professor, course);

        assertTrue(academicYearsService.deleteAcademicYear(course));

        assertNull(academicYearsService.getAcademicYear(course.getId()));
        assertTrue(classGroupsService.getGroupsOfAcademicYear(course).isEmpty());
        assertTrue(teacherAssignmentsService.getAssignmentsOfAcademicYear(course).isEmpty());
    }

    @Test
    void courseWithMaterialsIsNotDeleted() {
        User professor = createProfessor("profesor.curso.material");
        materialsService.addMaterial(new Material(course, "Tema 1", MaterialType.THEORY, null),
                course, new MockMultipartFile("file", "tema1.pdf", "application/pdf",
                        "%PDF-1.4\n%%EOF\n".getBytes(StandardCharsets.US_ASCII)),
                professor);

        assertFalse(academicYearsService.deleteAcademicYear(course));
        assertNotNull(academicYearsService.getAcademicYear(course.getId()));
    }

    @Test
    void otherAcademicYearsOnlyIncludeTheSubjectAndExcludeTheCourse() {
        AcademicYear previousCourse = academicYearsService.addAcademicYear(
                new AcademicYear(course.getSubject(), 2025, 2026, LocalDate.of(2025, 9, 8),
                        LocalDate.of(2026, 7, 10)));
        Subject otherSubject = subjectsService
                .addSubject(new Subject("PRUEBA-22", "Otra asignatura", null));
        academicYearsService.addAcademicYear(new AcademicYear(otherSubject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));

        List<AcademicYear> otherCourses = academicYearsService.getOtherAcademicYears(course);

        assertEquals(1, otherCourses.size());
        assertEquals(previousCourse.getId(), otherCourses.get(0).getId());
    }

    @Test
    void currentAcademicYearsDoNotIncludeFinishedCourses() {
        User professor = createProfessor("profesor.cursos.actuales");
        LocalDate today = LocalDate.now();
        Subject subject = subjectsService
                .addSubject(new Subject("PRUEBA-21", "Cursos actuales", null));
        AcademicYear ongoing = academicYearsService.addAcademicYear(new AcademicYear(subject,
                today.getYear(), today.getYear() + 1, today.minusMonths(1), today.plusMonths(1)));
        AcademicYear upcoming = academicYearsService.addAcademicYear(new AcademicYear(subject,
                today.getYear() + 1, today.getYear() + 2, today.plusMonths(2),
                today.plusMonths(10)));
        AcademicYear finished = academicYearsService.addAcademicYear(new AcademicYear(subject,
                today.getYear() - 1, today.getYear(), today.minusMonths(10),
                today.minusMonths(2)));
        teacherAssignmentsService.assignProfessor(professor, ongoing);
        teacherAssignmentsService.assignProfessor(professor, upcoming);
        teacherAssignmentsService.assignProfessor(professor, finished);

        List<AcademicYear> currentCourses = academicYearsService
                .getCurrentAcademicYears(professor);

        assertEquals(2, currentCourses.size());
        assertTrue(currentCourses.contains(ongoing));
        assertTrue(currentCourses.contains(upcoming));
        assertFalse(currentCourses.contains(finished));
    }

    @Test
    void adminHasNoCurrentAcademicYears() {
        User admin = new User("admin.cursos", "Administrador", "De Prueba",
                "admin.cursos@uniovi.es");
        admin.setPassword("ClaveAdminPrueba2026");
        admin.setRole(RolesService.ADMIN);
        admin.setActive(true);
        usersService.addUser(admin);

        assertTrue(academicYearsService.getCurrentAcademicYears(admin).isEmpty());
    }

    private User createProfessor(String username) {
        User user = new User(username, "Profesor", "De Prueba", username + "@uniovi.es");
        user.setPassword("ClaveProfesorPrueba2026");
        return usersService.createProfessor(user);
    }

}
