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
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.entities.GroupType;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.services.AcademicYearsService;
import com.uniovi.tfg.services.ClassGroupsService;
import com.uniovi.tfg.services.SubjectsService;

@SpringBootTest
@Transactional
class ClassGroupFormValidatorTests {

    @Autowired
    private ClassGroupFormValidator classGroupFormValidator;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private AcademicYearsService academicYearsService;

    @Autowired
    private ClassGroupsService classGroupsService;

    private AcademicYear course2025;
    private AcademicYear course2026;

    // Se comprueban las reglas de los grupos de un curso

    @BeforeEach
    void createCourses() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-04", "Grupos", null));
        course2025 = academicYearsService.addAcademicYear(new AcademicYear(subject, 2025, 2026,
                LocalDate.of(2025, 9, 8), LocalDate.of(2026, 7, 10)));
        course2026 = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
    }

    @Test
    void validGroupHasNoErrors() {
        BeanPropertyBindingResult result = validate(
                new ClassGroup(course2026, "PL-01", "Prácticas 1", GroupType.PRACTICE));

        assertFalse(result.hasErrors());
    }

    @Test
    void repeatedCodeInTheSameCourseIsRejected() {
        classGroupsService.addGroup(new ClassGroup(course2026, "PL-01", "Prácticas 1",
                GroupType.PRACTICE));
        BeanPropertyBindingResult result = validate(
                new ClassGroup(course2026, "pl-01", "Otro", GroupType.PRACTICE));

        assertTrue(result.hasFieldErrors("code"));
    }

    @Test
    void sameCodeInAnotherCourseIsAllowed() {
        classGroupsService.addGroup(new ClassGroup(course2025, "PL-01", "Prácticas 1",
                GroupType.PRACTICE));
        BeanPropertyBindingResult result = validate(
                new ClassGroup(course2026, "PL-01", "Prácticas 1", GroupType.PRACTICE));

        assertFalse(result.hasErrors());
    }

    @Test
    void missingTypeIsRejected() {
        BeanPropertyBindingResult result = validate(
                new ClassGroup(course2026, "T-01", "Teoría 1", null));

        assertTrue(result.hasFieldErrors("type"));
    }

    private BeanPropertyBindingResult validate(ClassGroup group) {
        BeanPropertyBindingResult result = new BeanPropertyBindingResult(group, "group");
        classGroupFormValidator.validate(group, result);
        return result;
    }

}
