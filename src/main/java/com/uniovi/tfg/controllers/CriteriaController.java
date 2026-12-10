package com.uniovi.tfg.controllers;

import java.security.Principal;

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
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.CriteriaScope;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.forms.CriteriaForm;
import com.uniovi.tfg.forms.PartForm;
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
    public String edit(@RequestParam(required = false) String scope,
            @RequestParam(required = false) String examCall, HttpSession session,
            Principal principal, Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        CriteriaScope criteriaScope = parseScope(scope, examCall);
        addModel(model, academicYear, criteriaScope,
                evaluationCriteriaService.getForm(academicYear, criteriaScope));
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
        if (form.getScope() == null || form.getScope().isBlank()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        CriteriaScope criteriaScope;
        try {
            criteriaScope = CriteriaScope.valueOf(form.getScope());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        form.setAcademicYear(academicYear);
        if ("addPart".equals(form.getAction())) {
            addPart(form, academicYear, criteriaScope, model);
            return "criteria/edit";
        }
        if (form.getRemovePart() != null) {
            removePart(form, academicYear, criteriaScope, model);
            return "criteria/edit";
        }
        criteriaFormValidator.validate(form, result);
        if (result.hasErrors()) {
            addModel(model, academicYear, criteriaScope, form);
            model.addAttribute("error", "Revisa los datos marcados. No se ha guardado nada.");
            return "criteria/edit";
        }
        boolean valid = "validate".equals(form.getAction());
        if (!evaluationCriteriaService.saveCriteria(academicYear, criteriaScope, form, valid,
                user)) {
            redirectAttributes.addFlashAttribute("error",
                    "Otra persona ha cambiado los criterios mientras los editabas. Revisa los actuales y vuelve a guardar.");
            return "redirect:/criteria/edit?scope=" + criteriaScope.name();
        }
        redirectAttributes.addFlashAttribute("message", valid
                ? "Criterios guardados y válidos para calcular."
                : "Criterios guardados como borrador. Todavía no se pueden usar para calcular.");
        return "redirect:/criteria/edit?scope=" + criteriaScope.name();
    }

    private void addPart(CriteriaForm form, AcademicYear academicYear, CriteriaScope scope,
            Model model) {
        if (form.getParts().size() >= EvaluationCriteriaService.MAX_PARTS) {
            addModel(model, academicYear, scope, form);
            model.addAttribute("error", "Como mucho puede haber 10 partes.");
            return;
        }
        int number = form.getParts().size() + 1;
        while (hasPartName(form, "Parte " + number)) {
            number++;
        }
        PartForm part = new PartForm();
        part.setName("Parte " + number);
        form.getParts().add(part);
        addModel(model, academicYear, scope, form);
    }

    private void removePart(CriteriaForm form, AcademicYear academicYear, CriteriaScope scope,
            Model model) {
        int index = form.getRemovePart();
        if (index >= 0 && index < form.getParts().size()) {
            PartForm part = form.getParts().get(index);
            String originalName = part.getOriginalName() == null ? ""
                    : part.getOriginalName().trim();
            if (!originalName.isEmpty() && isPartUsed(academicYear, scope, originalName)) {
                addModel(model, academicYear, scope, form);
                model.addAttribute("error", "La parte " + originalName
                        + " tiene actividades. Cámbialas de parte antes de quitarla.");
                return;
            }
            form.getParts().remove(index);
        }
        addModel(model, academicYear, scope, form);
    }

    private boolean hasPartName(CriteriaForm form, String name) {
        for (PartForm part : form.getParts()) {
            if (part.getName() != null && part.getName().trim().equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    private boolean isPartUsed(AcademicYear academicYear, CriteriaScope scope, String partName) {
        for (Activity activity : activitiesService.getActivities(academicYear, scope)) {
            if (partName.equalsIgnoreCase(activity.getPartName())) {
                return true;
            }
        }
        return false;
    }

    private void addModel(Model model, AcademicYear academicYear, CriteriaScope scope,
            CriteriaForm form) {
        model.addAttribute("academicYear", academicYear);
        model.addAttribute("scopesList", CriteriaScope.values());
        model.addAttribute("scope", scope.name());
        model.addAttribute("examCall", scope == CriteriaScope.ORDINARY ? ExamCall.ORDINARY.name()
                : ExamCall.EXTRAORDINARY_JUNE.name());
        model.addAttribute("criteria", evaluationCriteriaService.getCriteria(academicYear, scope));
        model.addAttribute("criteriaForm", form);
        model.addAttribute("activitiesList", activitiesService.getActivities(academicYear, scope));
    }

    private CriteriaScope parseScope(String scope, String examCall) {
        if (scope != null && !scope.isBlank()) {
            try {
                return CriteriaScope.valueOf(scope);
            } catch (IllegalArgumentException e) {
                return CriteriaScope.ORDINARY;
            }
        }
        return parseExamCall(examCall).getScope();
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
