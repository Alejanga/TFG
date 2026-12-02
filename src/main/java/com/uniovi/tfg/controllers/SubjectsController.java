package com.uniovi.tfg.controllers;

import java.security.Principal;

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

import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.services.AcademicYearsService;
import com.uniovi.tfg.services.CourseAccessService;
import com.uniovi.tfg.services.SubjectsService;
import com.uniovi.tfg.validators.SubjectFormValidator;

@Controller
public class SubjectsController {

    private final SubjectsService subjectsService;
    private final CourseAccessService courseAccessService;
    private final AcademicYearsService academicYearsService;
    private final SubjectFormValidator subjectFormValidator;

    public SubjectsController(SubjectsService subjectsService,
            CourseAccessService courseAccessService,
            AcademicYearsService academicYearsService,
            SubjectFormValidator subjectFormValidator) {
        this.subjectsService = subjectsService;
        this.courseAccessService = courseAccessService;
        this.academicYearsService = academicYearsService;
        this.subjectFormValidator = subjectFormValidator;
    }

    @GetMapping("/subject/list")
    public String list(@RequestParam(required = false) String searchText, Pageable pageable,
            Model model, Principal principal) {
        User user = courseAccessService.getCurrentUser(principal);
        Page<Subject> page = subjectsService.searchSubjects(searchText, user, pageable);
        model.addAttribute("subjectsList", page.getContent());
        model.addAttribute("page", page);
        model.addAttribute("searchText", searchText);
        model.addAttribute("coursesBySubject",
                academicYearsService.getAcademicYearsBySubject(page.getContent(), user));
        return "subject/list";
    }

    @GetMapping("/subject/details/{id}")
    public String details(@PathVariable Long id, Model model, Principal principal) {
        Subject subject = subjectsService.getSubject(id);
        if (subject == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        User user = courseAccessService.getCurrentUser(principal);
        if (!courseAccessService.canAccessSubject(user, subject)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        model.addAttribute("subject", subject);
        model.addAttribute("academicYearsList",
                academicYearsService.getAcademicYears(subject, user));
        return "subject/details";
    }

    @GetMapping("/subject/add")
    public String add(Model model) {
        model.addAttribute("subject", new Subject());
        return "subject/add";
    }

    @PostMapping("/subject/add")
    public String add(@ModelAttribute Subject subject, BindingResult result, Model model,
            RedirectAttributes redirectAttributes) {
        subjectFormValidator.validate(subject, result);
        if (result.hasErrors()) {
            return "subject/add";
        }
        Subject saved = subjectsService.addSubject(subject);
        redirectAttributes.addFlashAttribute("message", "Asignatura creada correctamente.");
        return "redirect:/subject/details/" + saved.getId();
    }

    @GetMapping("/subject/edit/{id}")
    public String edit(@PathVariable Long id, Model model) {
        Subject subject = subjectsService.getSubject(id);
        if (subject == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("subject", subject);
        return "subject/edit";
    }

    @PostMapping("/subject/edit/{id}")
    public String edit(@PathVariable Long id, @ModelAttribute("subject") Subject subject,
            BindingResult result, RedirectAttributes redirectAttributes) {
        Subject stored = subjectsService.getSubject(id);
        if (stored == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        subject.setId(id);
        subjectFormValidator.validate(subject, result);
        if (result.hasErrors()) {
            return "subject/edit";
        }
        if (!subjectsService.updateSubject(id, subject)) {
            redirectAttributes.addFlashAttribute("error",
                    "Otra persona ha modificado esta asignatura mientras la editabas. Revisa los datos actuales y vuelve a guardar.");
            return "redirect:/subject/edit/" + id;
        }
        redirectAttributes.addFlashAttribute("message", "Asignatura actualizada correctamente.");
        return "redirect:/subject/details/" + id;
    }

    @GetMapping("/subject/delete/{id}")
    public String delete(@PathVariable Long id, Model model) {
        Subject subject = subjectsService.getSubject(id);
        if (subject == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("subject", subject);
        model.addAttribute("academicYearsCount", subjectsService.countAcademicYears(subject));
        return "subject/delete";
    }

    @PostMapping("/subject/delete/{id}")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        Subject subject = subjectsService.getSubject(id);
        if (subject == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (!subjectsService.deleteSubject(subject)) {
            redirectAttributes.addFlashAttribute("error",
                    "No se puede eliminar la asignatura porque tiene cursos. Elimina antes sus cursos.");
            return "redirect:/subject/details/" + id;
        }
        redirectAttributes.addFlashAttribute("message", "Asignatura eliminada.");
        return "redirect:/subject/list";
    }

}
