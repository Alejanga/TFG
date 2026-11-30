package com.uniovi.tfg.validators;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.ValidationUtils;
import org.springframework.validation.Validator;

import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.services.SubjectsService;

@Component
public class SubjectFormValidator implements Validator {

    private final SubjectsService subjectsService;

    public SubjectFormValidator(SubjectsService subjectsService) {
        this.subjectsService = subjectsService;
    }

    @Override
    public boolean supports(Class<?> clazz) {
        return Subject.class.equals(clazz);
    }

    @Override
    public void validate(Object target, Errors errors) {
        Subject subject = (Subject) target;

        ValidationUtils.rejectIfEmptyOrWhitespace(errors, "code", "Error.empty");
        ValidationUtils.rejectIfEmptyOrWhitespace(errors, "name", "Error.empty");

        if (!errors.hasFieldErrors("code")) {
            String code = subject.getCode().trim();
            if (code.length() > 30) {
                errors.rejectValue("code", "Error.subject.code.length");
            } else {
                // El código puede ser el de la propia asignatura
                Subject other = subjectsService.getSubjectByCode(code);
                if (other != null && !other.getId().equals(subject.getId())) {
                    errors.rejectValue("code", "Error.subject.code.duplicate");
                }
            }
        }
        if (!errors.hasFieldErrors("name")) {
            String name = subject.getName().trim();
            if (name.length() > 200) {
                errors.rejectValue("name", "Error.subject.name.length");
            }
        }
        if (subject.getDescription() != null
                && subject.getDescription().trim().length() > 2000) {
            errors.rejectValue("description", "Error.subject.description.length");
        }
    }

}
