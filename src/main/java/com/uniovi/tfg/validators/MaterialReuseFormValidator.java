package com.uniovi.tfg.validators;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.ValidationUtils;
import org.springframework.validation.Validator;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.forms.MaterialReuseForm;
import com.uniovi.tfg.services.AcademicYearsService;
import com.uniovi.tfg.services.MaterialsService;

@Component
public class MaterialReuseFormValidator implements Validator {

    private final MaterialsService materialsService;
    private final AcademicYearsService academicYearsService;

    public MaterialReuseFormValidator(MaterialsService materialsService,
            AcademicYearsService academicYearsService) {
        this.materialsService = materialsService;
        this.academicYearsService = academicYearsService;
    }

    @Override
    public boolean supports(Class<?> clazz) {
        return MaterialReuseForm.class.equals(clazz);
    }

    @Override
    public void validate(Object target, Errors errors) {
        MaterialReuseForm form = (MaterialReuseForm) target;

        if (form.getTargetCourseId() == null) {
            errors.rejectValue("targetCourseId", "Error.material.target.empty");
        }

        ValidationUtils.rejectIfEmptyOrWhitespace(errors, "title", "Error.empty");
        if (!errors.hasFieldErrors("title")) {
            String title = form.getTitle().trim();
            if (title.length() > 200) {
                errors.rejectValue("title", "Error.material.title.length");
            } else if (form.getTargetCourseId() != null
                    && !errors.hasFieldErrors("targetCourseId")) {
                AcademicYear targetCourse = academicYearsService
                        .getAcademicYear(form.getTargetCourseId());
                if (targetCourse != null
                        && materialsService.getMaterialByTitle(targetCourse, title) != null) {
                    errors.rejectValue("title", "Error.material.title.duplicate.target");
                }
            }
        }
        if (form.getType() == null) {
            errors.rejectValue("type", "Error.material.type.empty");
        }
        if (form.getDescription() != null
                && form.getDescription().trim().length() > 2000) {
            errors.rejectValue("description", "Error.material.description.length");
        }
    }

}
