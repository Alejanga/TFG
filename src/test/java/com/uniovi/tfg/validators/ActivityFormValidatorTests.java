package com.uniovi.tfg.validators;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BeanPropertyBindingResult;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.services.AcademicYearsService;
import com.uniovi.tfg.services.ActivitiesService;
import com.uniovi.tfg.services.SubjectsService;

@SpringBootTest
@Transactional
class ActivityFormValidatorTests {

    @Autowired
    private ActivityFormValidator activityFormValidator;

    @Autowired
    private ActivitiesService activitiesService;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private AcademicYearsService academicYearsService;

    private AcademicYear course;

    // Se comprueban las reglas del formulario de actividades de evaluación

    @BeforeEach
    void createCourse() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-24", "Actividades",
                null));
        course = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
    }

    @Test
    void emptyNameIsRejected() {
        BeanPropertyBindingResult result = validate(
                new Activity(course, "   ", ExamCall.ORDINARY, new BigDecimal("10")));

        assertTrue(result.hasFieldErrors("name"));
    }

    @Test
    void nameWithOneHundredFiftyOneCharactersIsRejected() {
        BeanPropertyBindingResult result = validate(new Activity(course, "A".repeat(151),
                ExamCall.ORDINARY, new BigDecimal("10")));

        assertTrue(result.hasFieldErrors("name"));
    }

    @Test
    void nullExamCallIsRejected() {
        BeanPropertyBindingResult result = validate(
                new Activity(course, "Examen final", null, new BigDecimal("10")));

        assertTrue(result.hasFieldErrors("examCall"));
    }

    @Test
    void scoreOfZeroIsRejected() {
        BeanPropertyBindingResult result = validate(
                new Activity(course, "Examen final", ExamCall.ORDINARY, BigDecimal.ZERO));

        assertTrue(result.hasFieldErrors("maxScore"));
    }

    @Test
    void scoreOverOneThousandIsRejected() {
        BeanPropertyBindingResult result = validate(new Activity(course, "Examen final",
                ExamCall.ORDINARY, new BigDecimal("1000.01")));

        assertTrue(result.hasFieldErrors("maxScore"));
    }

    @Test
    void scoreWithThreeDecimalsIsRejected() {
        BeanPropertyBindingResult result = validate(new Activity(course, "Examen final",
                ExamCall.ORDINARY, new BigDecimal("7.125")));

        assertTrue(result.hasFieldErrors("maxScore"));
    }

    @Test
    void existingNameInSameCallInAnotherCaseIsRejected() {
        save("Examen final", ExamCall.ORDINARY);
        BeanPropertyBindingResult result = validate(
                new Activity(course, " examen final ", ExamCall.ORDINARY, new BigDecimal("10")));

        assertTrue(result.hasFieldErrors("name"));
    }

    @Test
    void sameNameInAnotherCallIsAccepted() {
        save("Examen final", ExamCall.ORDINARY);
        BeanPropertyBindingResult result = validate(new Activity(course, "Examen final",
                ExamCall.EXTRAORDINARY, new BigDecimal("10")));

        assertFalse(result.hasErrors());
    }

    @Test
    void scoreWithTwoDecimalsIsAccepted() {
        BeanPropertyBindingResult result = validate(
                new Activity(course, "Examen final", ExamCall.ORDINARY, new BigDecimal("7.5")));

        assertFalse(result.hasErrors());
    }

    private void save(String name, ExamCall examCall) {
        activitiesService.addActivity(new Activity(course, name, examCall,
                new BigDecimal("10")), course);
    }

    private BeanPropertyBindingResult validate(Activity activity) {
        BeanPropertyBindingResult result = new BeanPropertyBindingResult(activity, "activity");
        activityFormValidator.validate(activity, result);
        return result;
    }

}
