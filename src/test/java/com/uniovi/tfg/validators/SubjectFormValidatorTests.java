package com.uniovi.tfg.validators;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BeanPropertyBindingResult;

import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.services.SubjectsService;

@SpringBootTest
@Transactional
class SubjectFormValidatorTests {

    @Autowired
    private SubjectFormValidator subjectFormValidator;

    @Autowired
    private SubjectsService subjectsService;

    // Se comprueban las reglas del formulario de asignaturas

    @Test
    void validSubjectHasNoErrors() {
        BeanPropertyBindingResult result = validate(new Subject("ABC-01", "Asignatura", null));

        assertFalse(result.hasErrors());
    }

    @Test
    void codeWithOnlySpacesIsRejected() {
        BeanPropertyBindingResult result = validate(new Subject("   ", "Asignatura", null));

        assertTrue(result.hasFieldErrors("code"));
    }

    @Test
    void codeWithThirtyOneCharactersIsRejected() {
        BeanPropertyBindingResult result = validate(new Subject("A".repeat(31), "Asignatura", null));

        assertTrue(result.hasFieldErrors("code"));
    }

    @Test
    void existingCodeInAnotherCaseIsRejected() {
        subjectsService.addSubject(new Subject("ABC-01", "Primera", null));
        BeanPropertyBindingResult result = validate(new Subject(" abc-01 ", "Segunda", null));

        assertTrue(result.hasFieldErrors("code"));
    }

    @Test
    void savedSubjectCanKeepItsCode() {
        Subject saved = subjectsService.addSubject(new Subject("ABC-01", "Primera", null));
        BeanPropertyBindingResult result = validate(saved);

        assertFalse(result.hasErrors());
    }

    @Test
    void emptyNameIsRejected() {
        BeanPropertyBindingResult result = validate(new Subject("ABC-01", "", null));

        assertTrue(result.hasFieldErrors("name"));
    }

    private BeanPropertyBindingResult validate(Subject subject) {
        BeanPropertyBindingResult result = new BeanPropertyBindingResult(subject, "subject");
        subjectFormValidator.validate(subject, result);
        return result;
    }

}
