package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.Student;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.repositories.EnrollmentsRepository;
import com.uniovi.tfg.repositories.StudentsRepository;
import com.uniovi.tfg.util.SearchText;

@SpringBootTest
@Transactional
class SearchTextTests {

    @Autowired
    private UsersService usersService;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private AcademicYearsService academicYearsService;

    @Autowired
    private EnrollmentsService enrollmentsService;

    @Autowired
    private StudentsRepository studentsRepository;

    @Autowired
    private EnrollmentsRepository enrollmentsRepository;

    // Se prueba que las búsquedas no distinguen tildes ni mayúsculas

    @Test
    void likePatternLowercasesAndRemovesAccents() {
        assertEquals("%garcia%", SearchText.likePattern("  García  "));
        assertEquals("%", SearchText.likePattern(null));
    }

    @Test
    void normalizeLowercasesTrimsAndRemovesAccents() {
        assertEquals("garcia", SearchText.normalize("  García  "));
        assertEquals("", SearchText.normalize(null));
    }

    @Test
    void searchUsersFindsLastNamesWithAccents() {
        User user = new User("profesor.tildes", "Marta", "García Núñez",
                "profesor.tildes@uniovi.es");
        user.setPassword("ClaveProfesor2026");
        usersService.createProfessor(user);

        assertTrue(usersService.searchUsers("garcia", null, null, PageRequest.of(0, 10))
                .getContent().stream()
                .anyMatch(found -> "profesor.tildes".equals(found.getUsername())));
        assertTrue(usersService.searchUsers("GARCÍA", null, null, PageRequest.of(0, 10))
                .getContent().stream()
                .anyMatch(found -> "profesor.tildes".equals(found.getUsername())));
        assertTrue(usersService.searchUsers("nunez", null, null, PageRequest.of(0, 10))
                .getContent().stream()
                .anyMatch(found -> "profesor.tildes".equals(found.getUsername())));
    }

    @Test
    void searchSubjectsFindsNamesWithAccents() {
        subjectsService.addSubject(new Subject("PRUEBA-30", "Diseño de Interfaces", null));
        User admin = usersService.getUserByUsername("admin");

        Page<Subject> page = subjectsService.searchSubjects("diseno", admin,
                PageRequest.of(0, 10));

        assertTrue(page.getContent().stream()
                .anyMatch(subject -> "PRUEBA-30".equals(subject.getCode())));
    }

    @Test
    void searchEnrollmentsFindsStudentLastNamesWithAccents() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-30", "Diseño de Interfaces",
                null));
        AcademicYear course = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026,
                2027, LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
        Student student = studentsRepository.save(new Student("UO300001", "DNI3001", "Lucía",
                "Pérez Álvarez", "uo300001@uniovi.es"));
        enrollmentsRepository.save(new Enrollment(student, course));

        assertTrue(enrollmentsService.searchEnrollments(course, "perez", null, null,
                PageRequest.of(0, 10)).getContent().stream()
                .anyMatch(enrollment -> "UO300001".equals(enrollment.getStudent().getUo())));
        assertTrue(enrollmentsService.searchEnrollments(course, "alvarez", null, null,
                PageRequest.of(0, 10)).getContent().stream()
                .anyMatch(enrollment -> "UO300001".equals(enrollment.getStudent().getUo())));
    }

}
