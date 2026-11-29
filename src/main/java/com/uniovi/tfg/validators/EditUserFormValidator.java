package com.uniovi.tfg.validators;

import java.util.regex.Pattern;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.ValidationUtils;
import org.springframework.validation.Validator;

import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.services.UsersService;

@Component
public class EditUserFormValidator implements Validator {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final UsersService usersService;

    public EditUserFormValidator(UsersService usersService) {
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
        ValidationUtils.rejectIfEmptyOrWhitespace(errors, "email", "Error.empty");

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
        if (!errors.hasFieldErrors("email")) {
            String email = user.getEmail().trim();
            if (email.length() > 254) {
                errors.rejectValue("email", "Error.user.email.length");
            } else if (!EMAIL_PATTERN.matcher(email).matches()) {
                errors.rejectValue("email", "Error.user.email.format");
            } else {
                // El correo puede ser el de la propia cuenta
                User other = usersService.getUserByEmail(email);
                if (other != null && !other.getId().equals(user.getId())) {
                    errors.rejectValue("email", "Error.user.email.duplicate");
                }
            }
        }
    }

}
