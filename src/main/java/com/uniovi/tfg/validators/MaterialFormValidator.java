package com.uniovi.tfg.validators;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.ValidationUtils;
import org.springframework.validation.Validator;

import com.uniovi.tfg.entities.Material;
import com.uniovi.tfg.services.MaterialsService;

@Component
public class MaterialFormValidator implements Validator {

    private final MaterialsService materialsService;

    public MaterialFormValidator(MaterialsService materialsService) {
        this.materialsService = materialsService;
    }

    @Override
    public boolean supports(Class<?> clazz) {
        return Material.class.equals(clazz);
    }

    @Override
    public void validate(Object target, Errors errors) {
        Material material = (Material) target;

        ValidationUtils.rejectIfEmptyOrWhitespace(errors, "title", "Error.empty");

        if (!errors.hasFieldErrors("title")) {
            String title = material.getTitle().trim();
            if (title.length() > 200) {
                errors.rejectValue("title", "Error.material.title.length");
            } else if (material.getAcademicYear() != null) {
                // El propio material puede conservar su título
                Material other = materialsService.getMaterialByTitle(material.getAcademicYear(),
                        title);
                if (other != null && !other.getId().equals(material.getId())) {
                    errors.rejectValue("title", "Error.material.title.duplicate");
                }
            }
        }
        if (material.getType() == null) {
            errors.rejectValue("type", "Error.material.type.empty");
        }
        if (material.getDescription() != null
                && material.getDescription().trim().length() > 2000) {
            errors.rejectValue("description", "Error.material.description.length");
        }
    }

}
