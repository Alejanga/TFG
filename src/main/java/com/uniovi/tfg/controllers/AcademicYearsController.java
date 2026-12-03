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
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.services.AcademicYearsService;
import com.uniovi.tfg.services.ClassGroupsService;
import com.uniovi.tfg.services.CourseAccessService;
import com.uniovi.tfg.services.SubjectsService;
import com.uniovi.tfg.services.TeacherAssignmentsService;
import com.uniovi.tfg.validators.AcademicYearFormValidator;

import jakarta.servlet.http.HttpSession;

@Controller
public class AcademicYearsController {

    private final AcademicYearsService academicYearsService;
    private final SubjectsService subjectsService;
    private final CourseAccessService courseAccessService;
    private final TeacherAssignmentsService teacherAssignmentsService;
    private final ClassGroupsService classGroupsService;
    private final AcademicYearFormValidator academicYearFormValidator;
    private final boolean attendanceEnabled;

    public AcademicYearsController(AcademicYearsService academicYearsService,
            SubjectsService subjectsService,
            CourseAccessService courseAccessService,
            TeacherAssignmentsService teacherAssignmentsService,
            ClassGroupsService classGroupsService,
            AcademicYearFormValidator academicYearFormValidator,
            @Value("${app.attendance.enabled:false}") boolean attendanceEnabled) {
        this.academicYearsService = academicYearsService;
        this.subjectsService = subjectsService;
        this.courseAccessService = courseAccessService;
        this.teacherAssignmentsService = teacherAssignmentsService;
        this.classGroupsService = classGroupsService;
        this.academicYearFormValidator = academicYearFormValidator;
        this.attendanceEnabled = attendanceEnabled;
    }

    @GetMapping("/course/select/{id}")
    public String select(@PathVariable Long id, HttpSession session, Principal principal) {
        AcademicYear academicYear = academicYearsService.getAcademicYear(id);
        if (academicYear == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        User user = courseAccessService.getCurrentUser(principal);
        if (!courseAccessService.canAccessCourse(user, academicYear)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        courseAccessService.setActiveCourse(session, academicYear);
        return "redirect:/course/home";
    }

    @GetMapping("/course/home")
    public String home(HttpSession session, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        model.addAttribute("academicYear", academicYear);
        model.addAttribute("coursesList",
                academicYearsService.getAcademicYears(academicYear.getSubject(), user));
        model.addAttribute("assignmentsList",
                teacherAssignmentsService.getAssignmentsOfAcademicYear(academicYear));
        model.addAttribute("groupsList",
                classGroupsService.getGroupsOfAcademicYear(academicYear));
        return "course/home";
    }

    @GetMapping("/course/add/{subjectId}")
    public String add(@PathVariable Long subjectId, Model model) {
        Subject subject = subjectsService.getSubject(subjectId);
        if (subject == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        AcademicYear academicYear = new AcademicYear();
        academicYear.setSubject(subject);
        model.addAttribute("subject", subject);
        model.addAttribute("academicYear", academicYear);
        return "course/add";
    }

    @PostMapping("/course/add/{subjectId}")
    public String add(@PathVariable Long subjectId,
            @ModelAttribute("academicYear") AcademicYear academicYear, BindingResult result,
            Model model, RedirectAttributes redirectAttributes) {
        Subject subject = subjectsService.getSubject(subjectId);
        if (subject == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        academicYear.setSubject(subject);
        academicYearFormValidator.validate(academicYear, result);
        if (result.hasErrors()) {
            model.addAttribute("subject", subject);
            return "course/add";
        }
        try {
            academicYearsService.addAcademicYear(academicYear);
        } catch (DataIntegrityViolationException e) {
            // Dos altas a la vez con el mismo año de inicio
            result.rejectValue("startYear", "Error.course.duplicate");
            model.addAttribute("subject", subject);
            return "course/add";
        }
        redirectAttributes.addFlashAttribute("message", "Curso creado correctamente.");
        return "redirect:/subject/details/" + subjectId;
    }

    @GetMapping("/course/edit/{id}")
    public String edit(@PathVariable Long id, Model model) {
        AcademicYear academicYear = academicYearsService.getAcademicYear(id);
        if (academicYear == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("academicYear", academicYear);
        return "course/edit";
    }

    @PostMapping("/course/edit/{id}")
    public String edit(@PathVariable Long id,
            @ModelAttribute("academicYear") AcademicYear academicYear, BindingResult result,
            RedirectAttributes redirectAttributes) {
        AcademicYear stored = academicYearsService.getAcademicYear(id);
        if (stored == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        academicYear.setId(id);
        academicYear.setSubject(stored.getSubject());
        academicYearFormValidator.validate(academicYear, result);
        if (result.hasErrors()) {
            return "course/edit";
        }
        if (!academicYearsService.updateAcademicYear(id, academicYear)) {
            redirectAttributes.addFlashAttribute("error",
                    "Otra persona ha modificado este curso mientras lo editabas. Revisa los datos actuales y vuelve a guardar.");
            return "redirect:/course/edit/" + id;
        }
        redirectAttributes.addFlashAttribute("message", "Curso actualizado correctamente.");
        return "redirect:/subject/details/" + stored.getSubject().getId();
    }

    @GetMapping("/course/delete/{id}")
    public String delete(@PathVariable Long id, Model model) {
        AcademicYear academicYear = academicYearsService.getAcademicYear(id);
        if (academicYear == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("academicYear", academicYear);
        model.addAttribute("enrollmentsCount", academicYearsService.countEnrollments(academicYear));
        model.addAttribute("sessionsCount", academicYearsService.countSessions(academicYear));
        model.addAttribute("materialsCount",
                academicYearsService.countMaterials(academicYear));
        model.addAttribute("statementsCount",
                academicYearsService.countStatements(academicYear));
        model.addAttribute("activitiesCount",
                academicYearsService.countActivities(academicYear));
        model.addAttribute("groupsCount", academicYearsService.countGroups(academicYear));
        model.addAttribute("assignmentsCount",
                academicYearsService.countAssignments(academicYear));
        return "course/delete";
    }

    @PostMapping("/course/delete/{id}")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        AcademicYear academicYear = academicYearsService.getAcademicYear(id);
        if (academicYear == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        Long subjectId = academicYear.getSubject().getId();
        if (!academicYearsService.deleteAcademicYear(academicYear)) {
            String error;
            if (academicYearsService.countEnrollments(academicYear) == 0
                    && academicYearsService.countSessions(academicYear) == 0
                    && (academicYearsService.countMaterials(academicYear) > 0
                            || academicYearsService.countStatements(academicYear) > 0)) {
                error = "No se puede eliminar el curso porque tiene materiales o enunciados.";
            } else {
                error = attendanceEnabled
                        ? "No se puede eliminar el curso porque tiene alumnos o sesiones de asistencia."
                        : "No se puede eliminar el curso porque tiene alumnos.";
            }
            redirectAttributes.addFlashAttribute("error", error);
            return "redirect:/subject/details/" + subjectId;
        }
        redirectAttributes.addFlashAttribute("message", "Curso eliminado.");
        return "redirect:/subject/details/" + subjectId;
    }

}
