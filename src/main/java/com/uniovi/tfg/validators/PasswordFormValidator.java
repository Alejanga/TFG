package com.uniovi.tfg.validators;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.ValidationUtils;
import org.springframework.validation.Validator;

import com.uniovi.tfg.forms.PasswordForm;

@Component
public class PasswordFormValidator implements Validator {

    @Override
    public boolean supports(Class<?> clazz) {
        return PasswordForm.class.equals(clazz);
    }

    @Override
    public void validate(Object target, Errors errors) {
        PasswordForm passwordForm = (PasswordForm) target;

        ValidationUtils.rejectIfEmpty(errors, "password", "Error.empty");

        if (!errors.hasFieldErrors("password")) {
            String password = passwordForm.getPassword();
            if (password.length() < 15 || password.length() > 128) {
                errors.rejectValue("password", "Error.user.password.length");
            }
        }
        if (passwordForm.getPasswordConfirm() == null || passwordForm.getPasswordConfirm().isEmpty()
                || !passwordForm.getPasswordConfirm().equals(passwordForm.getPassword())) {
            errors.rejectValue("passwordConfirm", "Error.user.passwordConfirm.coincidence");
        }
    }

}
