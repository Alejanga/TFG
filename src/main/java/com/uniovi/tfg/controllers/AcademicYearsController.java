package com.uniovi.tfg.controllers;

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
import com.uniovi.tfg.services.AcademicYearsService;
import com.uniovi.tfg.services.SubjectsService;
import com.uniovi.tfg.validators.AcademicYearFormValidator;

@Controller
public class AcademicYearsController {

    private final AcademicYearsService academicYearsService;
    private final SubjectsService subjectsService;
    private final AcademicYearFormValidator academicYearFormValidator;

    public AcademicYearsController(AcademicYearsService academicYearsService,
            SubjectsService subjectsService,
            AcademicYearFormValidator academicYearFormValidator) {
        this.academicYearsService = academicYearsService;
        this.subjectsService = subjectsService;
        this.academicYearFormValidator = academicYearFormValidator;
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

}
