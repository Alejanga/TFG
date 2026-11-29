package com.uniovi.tfg.validators;

import java.util.regex.Pattern;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.ValidationUtils;
import org.springframework.validation.Validator;

import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.services.UsersService;

@Component
public class AddUserFormValidator implements Validator {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9._-]+$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final UsersService usersService;

    public AddUserFormValidator(UsersService usersService) {
        this.usersService = usersService;
    }

    @Override
    public boolean supports(Class<?> clazz) {
        return User.class.equals(clazz);
    }

    @Override
    public void validate(Object target, Errors errors) {
        User user = (User) target;

        ValidationUtils.rejectIfEmptyOrWhitespace(errors, "name", "Error.empty");
        ValidationUtils.rejectIfEmptyOrWhitespace(errors, "lastName", "Error.empty");
        ValidationUtils.rejectIfEmptyOrWhitespace(errors, "username", "Error.empty");
        ValidationUtils.rejectIfEmptyOrWhitespace(errors, "email", "Error.empty");
        ValidationUtils.rejectIfEmpty(errors, "password", "Error.empty");

        if (!errors.hasFieldErrors("name")) {
            String name = user.getName().trim();
            if (name.length() > 100) {
                errors.rejectValue("name", "Error.user.name.length");
            }
        }
        if (!errors.hasFieldErrors("lastName")) {
            String lastName = user.getLastName().trim();
            if (lastName.length() > 100) {
                errors.rejectValue("lastName", "Error.user.lastName.length");
            }
        }
        if (!errors.hasFieldErrors("username")) {
            String username = user.getUsername().trim();
            if (username.length() < 3 || username.length() > 50) {
                errors.rejectValue("username", "Error.user.username.length");
            } else if (!USERNAME_PATTERN.matcher(username).matches()) {
                errors.rejectValue("username", "Error.user.username.format");
            } else if (usersService.existsUsername(username)) {
                errors.rejectValue("username", "Error.user.username.duplicate");
            }
        }
        if (!errors.hasFieldErrors("email")) {
            String email = user.getEmail().trim();
            if (email.length() > 254) {
                errors.rejectValue("email", "Error.user.email.length");
            } else if (!EMAIL_PATTERN.matcher(email).matches()) {
                errors.rejectValue("email", "Error.user.email.format");
            } else if (usersService.existsEmail(email)) {
                errors.rejectValue("email", "Error.user.email.duplicate");
            }
        }
        if (!errors.hasFieldErrors("password")) {
            String password = user.getPassword();
            if (password.length() < 15 || password.length() > 128) {
                errors.rejectValue("password", "Error.user.password.length");
            }
        }
        if (user.getPasswordConfirm() == null || user.getPasswordConfirm().isEmpty()
                || !user.getPasswordConfirm().equals(user.getPassword())) {
            errors.rejectValue("passwordConfirm", "Error.user.passwordConfirm.coincidence");
        }
    }

}
