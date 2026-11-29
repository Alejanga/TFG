package com.uniovi.tfg.validators;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.validation.BeanPropertyBindingResult;

import com.uniovi.tfg.entities.User;

@SpringBootTest
class AddUserFormValidatorTests {

    @Autowired
    private AddUserFormValidator addUserFormValidator;

    // Se comprueban las reglas del formulario de alta de usuarios

    @Test
    void validUserHasNoErrors() {
        User user = validUser();
        BeanPropertyBindingResult result = validate(user);

        assertFalse(result.hasErrors());
    }

    @Test
    void passwordWithFourteenCharactersIsRejected() {
        User user = validUser();
        user.setPassword("ClaveCatorce14");
        user.setPasswordConfirm("ClaveCatorce14");
        BeanPropertyBindingResult result = validate(user);

        assertTrue(result.hasFieldErrors("password"));
    }

    @Test
    void usernameWithAccentIsRejected() {
        User user = validUser();
        user.setUsername("josé");
        BeanPropertyBindingResult result = validate(user);

        assertTrue(result.hasFieldErrors("username"));
    }

    @Test
    void existingUsernameInAnotherCaseIsRejected() {
        User user = validUser();
        user.setUsername("ADMIN");
        BeanPropertyBindingResult result = validate(user);

        assertTrue(result.hasFieldErrors("username"));
    }

    @Test
    void emailWithoutAtSignIsRejected() {
        User user = validUser();
        user.setEmail("correo.uniovi.es");
        BeanPropertyBindingResult result = validate(user);

        assertTrue(result.hasFieldErrors("email"));
    }

    @Test
    void differentPasswordConfirmationIsRejected() {
        User user = validUser();
        user.setPasswordConfirm("OtraClaveDistinta2026");
        BeanPropertyBindingResult result = validate(user);

        assertTrue(result.hasFieldErrors("passwordConfirm"));
    }

    private User validUser() {
        User user = new User("nuevo.profesor", "Nuevo", "Profesor",
                "nuevo.profesor@uniovi.es");
        user.setPassword("ClaveValida2026X");
        user.setPasswordConfirm("ClaveValida2026X");
        return user;
    }

    private BeanPropertyBindingResult validate(User user) {
        BeanPropertyBindingResult result = new BeanPropertyBindingResult(user, "user");
        addUserFormValidator.validate(user, result);
        return result;
    }

}
