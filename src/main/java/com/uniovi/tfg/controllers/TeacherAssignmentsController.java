package com.uniovi.tfg.controllers;

import java.security.Principal;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.TeacherAssignment;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.services.CourseAccessService;
import com.uniovi.tfg.services.TeacherAssignmentsService;
import com.uniovi.tfg.services.UsersService;

import jakarta.servlet.http.HttpSession;

@Controller
public class TeacherAssignmentsController {

    private final TeacherAssignmentsService teacherAssignmentsService;
    private final UsersService usersService;
    private final CourseAccessService courseAccessService;

    public TeacherAssignmentsController(TeacherAssignmentsService teacherAssignmentsService,
            UsersService usersService, CourseAccessService courseAccessService) {
        this.teacherAssignmentsService = teacherAssignmentsService;
        this.usersService = usersService;
        this.courseAccessService = courseAccessService;
    }

    @GetMapping("/assignment/list")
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
        model.addAttribute("assignmentsList",
                teacherAssignmentsService.getAssignmentsOfAcademicYear(academicYear));
        model.addAttribute("professorsList",
                teacherAssignmentsService.getAvailableProfessors(academicYear));
        return "assignment/list";
    }

    @PostMapping("/assignment/add")
    public String add(@RequestParam(required = false) Long professorId, HttpSession session,
            Principal principal, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        User professor = null;
        if (professorId != null) {
            professor = usersService.getUser(professorId);
        }
        boolean assigned;
        try {
            assigned = teacherAssignmentsService.assignProfessor(professor, academicYear);
        } catch (DataIntegrityViolationException e) {
            // Dos asignaciones simultáneas del mismo profesor
            assigned = false;
        }
        if (!assigned) {
            redirectAttributes.addFlashAttribute("error",
                    "No se ha podido asignar. La cuenta tiene que ser de un profesor activo que no esté ya asignado a este curso.");
        } else {
            redirectAttributes.addFlashAttribute("message", "Profesor asignado al curso.");
        }
        return "redirect:/assignment/list";
    }

    @GetMapping("/assignment/delete/{id}")
    public String delete(@PathVariable Long id, HttpSession session, Principal principal,
            Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        TeacherAssignment assignment = teacherAssignmentsService.getAssignment(id);
        if (assignment == null
                || !assignment.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("assignment", assignment);
        return "assignment/delete";
    }

    @PostMapping("/assignment/delete/{id}")
    public String delete(@PathVariable Long id, HttpSession session, Principal principal,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        TeacherAssignment assignment = teacherAssignmentsService.getAssignment(id);
        if (assignment == null
                || !assignment.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        teacherAssignmentsService.removeAssignment(assignment);
        redirectAttributes.addFlashAttribute("message",
                "Asignación retirada. El profesor ya no puede entrar en este curso y los datos que haya incorporado se conservan.");
        return "redirect:/assignment/list";
    }

}
