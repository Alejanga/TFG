package com.uniovi.tfg.controllers;

import java.security.Principal;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.forms.PasswordForm;
import com.uniovi.tfg.services.RolesService;
import com.uniovi.tfg.services.UsersService;
import com.uniovi.tfg.validators.AddUserFormValidator;
import com.uniovi.tfg.validators.EditUserFormValidator;
import com.uniovi.tfg.validators.PasswordFormValidator;

@Controller
public class UsersController {

    private final UsersService usersService;
    private final RolesService rolesService;
    private final AddUserFormValidator addUserFormValidator;
    private final EditUserFormValidator editUserFormValidator;
    private final PasswordFormValidator passwordFormValidator;

    public UsersController(UsersService usersService, RolesService rolesService,
            AddUserFormValidator addUserFormValidator,
            EditUserFormValidator editUserFormValidator,
            PasswordFormValidator passwordFormValidator) {
        this.usersService = usersService;
        this.rolesService = rolesService;
        this.addUserFormValidator = addUserFormValidator;
        this.editUserFormValidator = editUserFormValidator;
        this.passwordFormValidator = passwordFormValidator;
    }

    @GetMapping("/user/list")
    public String list(@RequestParam(required = false) String searchText,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status, Pageable pageable, Model model) {
        Page<User> page = usersService.searchUsers(searchText, role, status, pageable);
        model.addAttribute("usersList", page.getContent());
        model.addAttribute("page", page);
        model.addAttribute("roles", rolesService.getRoles());
        model.addAttribute("rolesService", rolesService);
        model.addAttribute("searchText", searchText);
        model.addAttribute("role", role);
        model.addAttribute("status", status);
        return "user/list";
    }

    @GetMapping("/user/details/{id}")
    public String details(@PathVariable Long id, Model model) {
        User user = usersService.getUser(id);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("user", user);
        model.addAttribute("rolesService", rolesService);
        return "user/details";
    }

    @GetMapping("/user/add")
    public String add(Model model) {
        model.addAttribute("user", new User());
        return "user/add";
    }

    @PostMapping("/user/add")
    public String add(@ModelAttribute User user, BindingResult result, Model model,
            RedirectAttributes redirectAttributes) {
        addUserFormValidator.validate(user, result);
        if (result.hasErrors()) {
            user.setPassword(null);
            user.setPasswordConfirm(null);
            return "user/add";
        }
        try {
            User saved = usersService.createProfessor(user);
            redirectAttributes.addFlashAttribute("message", "Cuenta creada correctamente.");
            return "redirect:/user/details/" + saved.getId();
        } catch (DataIntegrityViolationException e) {
            // Dos altas simultáneas con el mismo identificador o correo
            result.rejectValue("username", "Error.user.username.duplicate");
            user.setPassword(null);
            user.setPasswordConfirm(null);
            return "user/add";
        }
    }

    @GetMapping("/user/edit/{id}")
    public String edit(@PathVariable Long id, Model model) {
        User user = usersService.getUser(id);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("user", user);
        return "user/edit";
    }

    @PostMapping("/user/edit/{id}")
    public String edit(@PathVariable Long id, @ModelAttribute("user") User user,
            BindingResult result, RedirectAttributes redirectAttributes) {
        User stored = usersService.getUser(id);
        if (stored == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        user.setId(id);
        // El identificador se muestra pero no se puede cambiar
        user.setUsername(stored.getUsername());
        editUserFormValidator.validate(user, result);
        if (result.hasErrors()) {
            return "user/edit";
        }
        if (!usersService.updateUserData(id, user)) {
            redirectAttributes.addFlashAttribute("error",
                    "Otra persona ha modificado esta cuenta mientras la editabas. Revisa los datos actuales y vuelve a guardar.");
            return "redirect:/user/edit/" + id;
        }
        redirectAttributes.addFlashAttribute("message", "Datos actualizados correctamente.");
        return "redirect:/user/details/" + id;
    }

    @GetMapping("/user/status/{id}")
    public String status(@PathVariable Long id, Model model) {
        User user = usersService.getUser(id);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("user", user);
        return "user/status";
    }

    @PostMapping("/user/status/{id}")
    public String status(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        User user = usersService.getUser(id);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        boolean active = !user.isActive();
        if (!usersService.setActive(user, active)) {
            redirectAttributes.addFlashAttribute("error",
                    "No se puede desactivar al último administrador activo.");
        } else if (active) {
            redirectAttributes.addFlashAttribute("message", "Cuenta activada.");
        } else {
            redirectAttributes.addFlashAttribute("message",
                    "Cuenta desactivada. Sus sesiones abiertas se han cerrado.");
        }
        return "redirect:/user/details/" + id;
    }

    @GetMapping("/user/delete/{id}")
    public String delete(@PathVariable Long id, Principal principal, Model model) {
        User user = usersService.getUser(id);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        User currentUser = usersService.getUserByUsername(principal.getName());
        model.addAttribute("user", user);
        model.addAttribute("deleteError", usersService.getDeleteError(user, currentUser));
        return "user/delete";
    }

    @PostMapping("/user/delete/{id}")
    public String delete(@PathVariable Long id, Principal principal,
            RedirectAttributes redirectAttributes) {
        User user = usersService.getUser(id);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        User currentUser = usersService.getUserByUsername(principal.getName());
        if (!usersService.deleteUser(user, currentUser)) {
            redirectAttributes.addFlashAttribute("error",
                    usersService.getDeleteError(user, currentUser));
            return "redirect:/user/details/" + id;
        }
        redirectAttributes.addFlashAttribute("message", "Cuenta eliminada.");
        return "redirect:/user/list";
    }

    @GetMapping("/user/role/{id}")
    public String role(@PathVariable Long id, Model model) {
        User user = usersService.getUser(id);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("user", user);
        model.addAttribute("roles", rolesService.getRoles());
        model.addAttribute("rolesService", rolesService);
        return "user/role";
    }

    @PostMapping("/user/role/{id}")
    public String role(@PathVariable Long id, @RequestParam String role,
            RedirectAttributes redirectAttributes) {
        User user = usersService.getUser(id);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (!usersService.changeRole(user, role)) {
            redirectAttributes.addFlashAttribute("error",
                    "No se ha podido cambiar el rol. Debe quedar al menos un administrador activo.");
        } else {
            redirectAttributes.addFlashAttribute("message", "Rol actualizado.");
        }
        return "redirect:/user/details/" + id;
    }

    @GetMapping("/user/password/{id}")
    public String password(@PathVariable Long id, Model model) {
        User user = usersService.getUser(id);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("user", user);
        model.addAttribute("passwordForm", new PasswordForm());
        return "user/password";
    }

    @PostMapping("/user/password/{id}")
    public String password(@PathVariable Long id,
            @ModelAttribute("passwordForm") PasswordForm passwordForm,
            BindingResult result, Model model, RedirectAttributes redirectAttributes) {
        User user = usersService.getUser(id);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        passwordFormValidator.validate(passwordForm, result);
        if (result.hasErrors()) {
            passwordForm.setPassword(null);
            passwordForm.setPasswordConfirm(null);
            model.addAttribute("user", user);
            return "user/password";
        }
        usersService.setPassword(user, passwordForm.getPassword());
        redirectAttributes.addFlashAttribute("message",
                "Contraseña cambiada. Las sesiones abiertas de la cuenta se han cerrado.");
        return "redirect:/user/details/" + id;
    }

}
