package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.Student;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.repositories.EnrollmentsRepository;
import com.uniovi.tfg.repositories.StudentsRepository;

@SpringBootTest
@Transactional
class EnrollmentsServiceTests {

    @Autowired
    private EnrollmentsService enrollmentsService;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private AcademicYearsService academicYearsService;

    @Autowired
    private StudentsRepository studentsRepository;

    @Autowired
    private EnrollmentsRepository enrollmentsRepository;

    private AcademicYear firstCourse;
    private AcademicYear secondCourse;

    // Se prueba quitar a un alumno de un curso

    @BeforeEach
    void createCourses() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-21", "Matrículas", null));
        firstCourse = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
        secondCourse = academicYearsService.addAcademicYear(new AcademicYear(subject, 2027, 2028,
                LocalDate.of(2027, 9, 6), LocalDate.of(2028, 7, 7)));
    }

    @Test
    void deletingOneEnrollmentKeepsTheStudent() {
        Student student = studentsRepository.save(new Student("UO280002", "DNI8002", "Lucía",
                "García Fernández", "uo280002@uniovi.es"));
        Enrollment enrollment = enrollmentsRepository.save(new Enrollment(student, firstCourse));
        enrollmentsRepository.save(new Enrollment(student, secondCourse));

        assertTrue(enrollmentsService.deleteEnrollment(enrollment));

        assertNull(enrollmentsService.getEnrollment(enrollment.getId()));
        assertNotNull(studentsRepository.findByUo("UO280002"));
        assertNotNull(enrollmentsRepository.findByStudentAndAcademicYear(student, secondCourse));
    }

    @Test
    void deletingTheOnlyEnrollmentDeletesTheStudent() {
        Student student = studentsRepository.save(new Student("UO280003", "DNI8003", "Marta",
                "Pérez Alonso", "uo280003@uniovi.es"));
        Enrollment enrollment = enrollmentsRepository.save(new Enrollment(student, firstCourse));

        assertTrue(enrollmentsService.deleteEnrollment(enrollment));

        assertNull(enrollmentsService.getEnrollment(enrollment.getId()));
        assertNull(studentsRepository.findByUo("UO280003"));
    }

}
