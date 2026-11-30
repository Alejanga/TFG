package com.uniovi.tfg.validators;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BeanPropertyBindingResult;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.services.AcademicYearsService;
import com.uniovi.tfg.services.SubjectsService;

@SpringBootTest
@Transactional
class AcademicYearFormValidatorTests {

    @Autowired
    private AcademicYearFormValidator academicYearFormValidator;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private AcademicYearsService academicYearsService;

    private Subject subject;

    // Se comprueban los años y las fechas de un curso académico

    @BeforeEach
    void createSubject() {
        subject = subjectsService.addSubject(new Subject("PRUEBA-03", "Cursos", null));
    }

    @Test
    void validCourseHasNoErrors() {
        BeanPropertyBindingResult result = validate(validCourse());

        assertFalse(result.hasErrors());
    }

    @Test
    void nonConsecutiveYearsAreRejected() {
        AcademicYear course = validCourse();
        course.setEndYear(2028);
        BeanPropertyBindingResult result = validate(course);

        assertTrue(result.hasFieldErrors("endYear"));
    }

    @Test
    void yearWithThreeDigitsIsRejected() {
        AcademicYear course = validCourse();
        course.setStartYear(999);
        course.setEndYear(1000);
        BeanPropertyBindingResult result = validate(course);

        assertTrue(result.hasFieldErrors("startYear"));
    }

    @Test
    void endDateBeforeStartDateIsRejected() {
        AcademicYear course = validCourse();
        course.setStartDate(LocalDate.of(2027, 1, 10));
        course.setEndDate(LocalDate.of(2026, 12, 10));
        BeanPropertyBindingResult result = validate(course);

        assertTrue(result.hasFieldErrors("endDate"));
    }

    @Test
    void startDateOutsideTheYearsIsRejected() {
        AcademicYear course = validCourse();
        course.setStartDate(LocalDate.of(2025, 9, 7));
        BeanPropertyBindingResult result = validate(course);

        assertTrue(result.hasFieldErrors("startDate"));
    }

    @Test
    void repeatedYearsInTheSameSubjectAreRejected() {
        academicYearsService.addAcademicYear(validCourse());
        BeanPropertyBindingResult result = validate(validCourse());

        assertTrue(result.hasFieldErrors("startYear"));
    }

    @Test
    void savedCourseIsNotADuplicateOfItself() {
        AcademicYear saved = academicYearsService.addAcademicYear(validCourse());
        BeanPropertyBindingResult result = validate(saved);

        assertFalse(result.hasErrors());
    }

    private AcademicYear validCourse() {
        return new AcademicYear(subject, 2026, 2027, LocalDate.of(2026, 9, 7),
                LocalDate.of(2027, 7, 9));
    }

    private BeanPropertyBindingResult validate(AcademicYear course) {
        BeanPropertyBindingResult result = new BeanPropertyBindingResult(course, "academicYear");
        academicYearFormValidator.validate(course, result);
        return result;
    }

}
