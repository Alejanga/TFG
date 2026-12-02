package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertFalse;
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
import com.uniovi.tfg.entities.Subject;

@SpringBootTest
@Transactional
class SubjectsServiceTests {

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private AcademicYearsService academicYearsService;

    private Subject subject;

    // Se prueba el borrado de asignaturas. Cada prueba deshace sus cambios.

    @BeforeEach
    void createData() {
        subject = subjectsService.addSubject(new Subject("PRUEBA-02", "Asignatura de prueba",
                null));
    }

    @Test
    void subjectWithCourseIsNotDeleted() {
        academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));

        assertTrue(subjectsService.hasAcademicYears(subject));
        assertFalse(subjectsService.deleteSubject(subject));
        assertNotNull(subjectsService.getSubject(subject.getId()));
    }

    @Test
    void subjectWithoutCoursesIsDeleted() {
        assertFalse(subjectsService.hasAcademicYears(subject));
        assertTrue(subjectsService.deleteSubject(subject));
        assertNull(subjectsService.getSubject(subject.getId()));
    }

}
