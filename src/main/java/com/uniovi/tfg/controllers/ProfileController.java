package com.uniovi.tfg.controllers;

import java.security.Principal;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.CookieClearingLogoutHandler;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.ValidationUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.forms.PasswordForm;
import com.uniovi.tfg.services.RolesService;
import com.uniovi.tfg.services.UsersService;
import com.uniovi.tfg.validators.EditUserFormValidator;
import com.uniovi.tfg.validators.PasswordFormValidator;

@Controller
public class ProfileController {

    private final UsersService usersService;
    private final RolesService rolesService;
    private final EditUserFormValidator editUserFormValidator;
    private final PasswordFormValidator passwordFormValidator;

    public ProfileController(UsersService usersService, RolesService rolesService,
            EditUserFormValidator editUserFormValidator,
            PasswordFormValidator passwordFormValidator) {
        this.usersService = usersService;
        this.rolesService = rolesService;
        this.editUserFormValidator = editUserFormValidator;
        this.passwordFormValidator = passwordFormValidator;
    }

    @GetMapping("/profile")
    public String details(Principal principal, Model model) {
        User user = usersService.getUserByUsername(principal.getName());
        model.addAttribute("user", user);
        model.addAttribute("rolesService", rolesService);
        return "profile/details";
    }

    @GetMapping("/profile/edit")
    public String edit(Principal principal, Model model) {
        model.addAttribute("user", usersService.getUserByUsername(principal.getName()));
        return "profile/edit";
    }

    @PostMapping("/profile/edit")
    public String edit(Principal principal, @ModelAttribute("user") User user,
            BindingResult result, RedirectAttributes redirectAttributes) {
        User stored = usersService.getUserByUsername(principal.getName());
        user.setId(stored.getId());
        // El identificador y el rol son los de la cuenta de la sesión
        user.setUsername(stored.getUsername());
        editUserFormValidator.validate(user, result);
        if (result.hasErrors()) {
            return "profile/edit";
        }
        if (!usersService.updateUserData(stored.getId(), user)) {
            redirectAttributes.addFlashAttribute("error",
                    "Tus datos se han modificado desde otra sesión. Revisa los datos actuales y vuelve a guardar.");
            return "redirect:/profile/edit";
        }
        redirectAttributes.addFlashAttribute("message", "Datos actualizados correctamente.");
        return "redirect:/profile";
    }

    @GetMapping("/profile/password")
    public String password(Model model) {
        model.addAttribute("passwordForm", new PasswordForm());
        return "profile/password";
    }

    @PostMapping("/profile/password")
    public String password(Principal principal,
            @ModelAttribute("passwordForm") PasswordForm passwordForm,
            BindingResult result, HttpServletRequest request, HttpServletResponse response) {
        User user = usersService.getUserByUsername(principal.getName());
        ValidationUtils.rejectIfEmpty(result, "currentPassword", "Error.empty");
        passwordFormValidator.validate(passwordForm, result);
        if (!result.hasFieldErrors("currentPassword")
                && !usersService.checkPassword(user, passwordForm.getCurrentPassword())) {
            result.rejectValue("currentPassword", "Error.user.currentPassword.wrong");
        }
        if (!result.hasFieldErrors("password")
                && usersService.checkPassword(user, passwordForm.getPassword())) {
            result.rejectValue("password", "Error.user.password.same");
        }
        if (result.hasErrors()) {
            passwordForm.setCurrentPassword(null);
            passwordForm.setPassword(null);
            passwordForm.setPasswordConfirm(null);
            return "profile/password";
        }
        usersService.setPassword(user, passwordForm.getPassword());
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        new SecurityContextLogoutHandler().logout(request, response, authentication);
        // Se borra la cookie para que el login no aparezca como sesión caducada
        new CookieClearingLogoutHandler("JSESSIONID").logout(request, response, authentication);
        return "redirect:/login?passwordChanged";
    }

}
