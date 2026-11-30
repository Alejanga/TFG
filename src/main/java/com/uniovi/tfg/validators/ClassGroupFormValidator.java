package com.uniovi.tfg.validators;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.ValidationUtils;
import org.springframework.validation.Validator;

import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.services.ClassGroupsService;

@Component
public class ClassGroupFormValidator implements Validator {

    private final ClassGroupsService classGroupsService;

    public ClassGroupFormValidator(ClassGroupsService classGroupsService) {
        this.classGroupsService = classGroupsService;
    }

    @Override
    public boolean supports(Class<?> clazz) {
        return ClassGroup.class.equals(clazz);
    }

    @Override
    public void validate(Object target, Errors errors) {
        ClassGroup group = (ClassGroup) target;

        ValidationUtils.rejectIfEmptyOrWhitespace(errors, "code", "Error.empty");
        ValidationUtils.rejectIfEmptyOrWhitespace(errors, "name", "Error.empty");

        if (!errors.hasFieldErrors("code")) {
            String code = group.getCode().trim();
            if (code.length() > 30) {
                errors.rejectValue("code", "Error.group.code.length");
            } else {
                // Puede ser el grupo que se está editando
                ClassGroup other = classGroupsService.getGroupByCode(group.getAcademicYear(), code);
                if (other != null && !other.getId().equals(group.getId())) {
                    errors.rejectValue("code", "Error.group.code.duplicate");
                }
            }
        }
        if (!errors.hasFieldErrors("name")) {
            String name = group.getName().trim();
            if (name.length() > 100) {
                errors.rejectValue("name", "Error.group.name.length");
            }
        }
        if (group.getType() == null && !errors.hasFieldErrors("type")) {
            errors.rejectValue("type", "Error.empty");
        }
    }

}
