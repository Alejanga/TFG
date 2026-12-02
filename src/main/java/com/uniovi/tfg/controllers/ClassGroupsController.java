package com.uniovi.tfg.controllers;

import java.security.Principal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.entities.GroupType;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.services.ClassGroupsService;
import com.uniovi.tfg.services.CourseAccessService;
import com.uniovi.tfg.validators.ClassGroupFormValidator;

import jakarta.servlet.http.HttpSession;

@Controller
public class ClassGroupsController {

    private final ClassGroupsService classGroupsService;
    private final CourseAccessService courseAccessService;
    private final ClassGroupFormValidator classGroupFormValidator;
    private final boolean attendanceEnabled;

    public ClassGroupsController(ClassGroupsService classGroupsService,
            CourseAccessService courseAccessService,
            ClassGroupFormValidator classGroupFormValidator,
            @Value("${app.attendance.enabled:false}") boolean attendanceEnabled) {
        this.classGroupsService = classGroupsService;
        this.courseAccessService = courseAccessService;
        this.classGroupFormValidator = classGroupFormValidator;
        this.attendanceEnabled = attendanceEnabled;
    }

    @GetMapping("/group/list")
    public String list(HttpSession session, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        model.addAttribute("academicYear", academicYear);
        model.addAttribute("groupsList", classGroupsService.getGroupsOfAcademicYear(academicYear));
        return "group/list";
    }

    @GetMapping("/group/add")
    public String add(HttpSession session, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        model.addAttribute("group", new ClassGroup());
        model.addAttribute("types", GroupType.values());
        return "group/add";
    }

    @PostMapping("/group/add")
    public String add(@ModelAttribute("group") ClassGroup group, BindingResult result,
            HttpSession session, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        group.setAcademicYear(academicYear);
        classGroupFormValidator.validate(group, result);
        if (result.hasErrors()) {
            model.addAttribute("types", GroupType.values());
            return "group/add";
        }
        try {
            classGroupsService.addGroup(group);
        } catch (DataIntegrityViolationException e) {
            // Dos altas a la vez con el mismo código
            result.rejectValue("code", "Error.group.code.duplicate");
            model.addAttribute("types", GroupType.values());
            return "group/add";
        }
        redirectAttributes.addFlashAttribute("message", "Grupo creado correctamente.");
        return "redirect:/group/list";
    }

    @GetMapping("/group/edit/{id}")
    public String edit(@PathVariable Long id, HttpSession session, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        ClassGroup group = classGroupsService.getGroup(id);
        if (group == null
                || !group.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("group", group);
        model.addAttribute("types", GroupType.values());
        return "group/edit";
    }

    @PostMapping("/group/edit/{id}")
    public String edit(@PathVariable Long id, @ModelAttribute("group") ClassGroup group,
            BindingResult result, HttpSession session, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        ClassGroup stored = classGroupsService.getGroup(id);
        if (stored == null
                || !stored.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        group.setId(id);
        group.setAcademicYear(academicYear);
        group.setCode(stored.getCode());
        classGroupFormValidator.validate(group, result);
        if (result.hasErrors()) {
            model.addAttribute("types", GroupType.values());
            return "group/edit";
        }
        if (!classGroupsService.updateGroup(id, group)) {
            redirectAttributes.addFlashAttribute("error",
                    "Otra persona ha modificado este grupo mientras lo editabas. Revisa los datos actuales y vuelve a guardar.");
            return "redirect:/group/edit/" + id;
        }
        redirectAttributes.addFlashAttribute("message", "Grupo actualizado correctamente.");
        return "redirect:/group/list";
    }

    @GetMapping("/group/delete/{id}")
    public String delete(@PathVariable Long id, HttpSession session, Principal principal,
            Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        ClassGroup group = classGroupsService.getGroup(id);
        if (group == null
                || !group.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("group", group);
        model.addAttribute("enrollmentsCount", classGroupsService.countEnrollments(group));
        model.addAttribute("sessionsCount", classGroupsService.countSessions(group));
        return "group/delete";
    }

    @PostMapping("/group/delete/{id}")
    public String delete(@PathVariable Long id, HttpSession session, Principal principal,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        ClassGroup group = classGroupsService.getGroup(id);
        if (group == null
                || !group.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (!classGroupsService.deleteGroup(group)) {
            String error = attendanceEnabled
                    ? "No se puede eliminar el grupo porque tiene alumnos o sesiones de asistencia."
                    : "No se puede eliminar el grupo porque tiene alumnos.";
            redirectAttributes.addFlashAttribute("error", error);
            return "redirect:/group/list";
        }
        redirectAttributes.addFlashAttribute("message", "Grupo eliminado.");
        return "redirect:/group/list";
    }

}
