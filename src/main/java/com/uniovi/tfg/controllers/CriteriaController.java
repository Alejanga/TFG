package com.uniovi.tfg.controllers;

import java.security.Principal;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.forms.CriteriaForm;
import com.uniovi.tfg.services.ActivitiesService;
import com.uniovi.tfg.services.CourseAccessService;
import com.uniovi.tfg.services.EvaluationCriteriaService;
import com.uniovi.tfg.validators.CriteriaFormValidator;

import jakarta.servlet.http.HttpSession;

@Controller
public class CriteriaController {

    private final EvaluationCriteriaService evaluationCriteriaService;
    private final ActivitiesService activitiesService;
    private final CriteriaFormValidator criteriaFormValidator;
    private final CourseAccessService courseAccessService;

    public CriteriaController(EvaluationCriteriaService evaluationCriteriaService,
            ActivitiesService activitiesService, CriteriaFormValidator criteriaFormValidator,
            CourseAccessService courseAccessService) {
        this.evaluationCriteriaService = evaluationCriteriaService;
        this.activitiesService = activitiesService;
        this.criteriaFormValidator = criteriaFormValidator;
        this.courseAccessService = courseAccessService;
    }

    @GetMapping("/criteria/edit")
    public String edit(@RequestParam(required = false) String examCall, HttpSession session,
            Principal principal, Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        ExamCall call = parseExamCall(examCall);
        addModel(model, academicYear, call, evaluationCriteriaService.getForm(academicYear, call));
        return "criteria/edit";
    }

    @PostMapping("/criteria/edit")
    public String edit(@ModelAttribute("criteriaForm") CriteriaForm form, BindingResult result,
            HttpSession session, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        if (form.getExamCall() == null || form.getExamCall().isBlank()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        ExamCall call;
        try {
            call = ExamCall.valueOf(form.getExamCall());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        form.setAcademicYear(academicYear);
        criteriaFormValidator.validate(form, result);
        if (result.hasErrors()) {
            addModel(model, academicYear, call, form);
            model.addAttribute("error", "Revisa los datos marcados. No se ha guardado nada.");
            return "criteria/edit";
        }
        boolean valid = "validate".equals(form.getAction());
        if (!evaluationCriteriaService.saveCriteria(academicYear, call, form, valid, user)) {
            redirectAttributes.addFlashAttribute("error",
                    "Otra persona ha cambiado los criterios mientras los editabas. Revisa los actuales y vuelve a guardar.");
            return "redirect:/criteria/edit?examCall=" + call.name();
        }
        redirectAttributes.addFlashAttribute("message", valid
                ? "Criterios guardados y válidos para calcular."
                : "Criterios guardados como borrador. Todavía no se pueden usar para calcular.");
        return "redirect:/criteria/edit?examCall=" + call.name();
    }

    private void addModel(Model model, AcademicYear academicYear, ExamCall call,
            CriteriaForm form) {
        model.addAttribute("academicYear", academicYear);
        model.addAttribute("callsList", ExamCall.values());
        model.addAttribute("examCall", call.name());
        model.addAttribute("examCallName", call.getName());
        model.addAttribute("criteria", evaluationCriteriaService.getCriteria(academicYear, call));
        model.addAttribute("criteriaForm", form);
        model.addAttribute("activitiesList", activitiesService.getActivities(academicYear, call));
        List<Integer> partNumbers = new ArrayList<>();
        for (int i = 1; i <= EvaluationCriteriaService.PART_ROWS; i++) {
            partNumbers.add(i);
        }
        model.addAttribute("partNumbers", partNumbers);
    }

    private ExamCall parseExamCall(String examCall) {
        if (examCall == null || examCall.isBlank()) {
            return ExamCall.ORDINARY;
        }
        try {
            return ExamCall.valueOf(examCall);
        } catch (IllegalArgumentException e) {
            return ExamCall.ORDINARY;
        }
    }

}
