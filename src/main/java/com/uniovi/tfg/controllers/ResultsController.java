package com.uniovi.tfg.controllers;

import java.security.Principal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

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
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.entities.EvaluationCriteria;
import com.uniovi.tfg.entities.EvaluationPart;
import com.uniovi.tfg.entities.EvaluationResult;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.evaluation.CalculationSummary;
import com.uniovi.tfg.services.ClassGroupsService;
import com.uniovi.tfg.services.CourseAccessService;
import com.uniovi.tfg.services.EvaluationCriteriaService;
import com.uniovi.tfg.services.EvaluationResultsService;
import com.uniovi.tfg.services.GradesService;

import jakarta.servlet.http.HttpSession;

@Controller
public class ResultsController {

    private final EvaluationResultsService evaluationResultsService;
    private final EvaluationCriteriaService evaluationCriteriaService;
    private final GradesService gradesService;
    private final ClassGroupsService classGroupsService;
    private final CourseAccessService courseAccessService;

    public ResultsController(EvaluationResultsService evaluationResultsService,
            EvaluationCriteriaService evaluationCriteriaService, GradesService gradesService,
            ClassGroupsService classGroupsService, CourseAccessService courseAccessService) {
        this.evaluationResultsService = evaluationResultsService;
        this.evaluationCriteriaService = evaluationCriteriaService;
        this.gradesService = gradesService;
        this.classGroupsService = classGroupsService;
        this.courseAccessService = courseAccessService;
    }

    @GetMapping("/result/list")
    public String list(@RequestParam(required = false) String examCall,
            @RequestParam(required = false) Long groupId, HttpSession session,
            Principal principal, Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        ExamCall call = parseExamCall(examCall);
        ClassGroup group = getGroupOfCourse(groupId, academicYear);
        EvaluationCriteria criteria = evaluationCriteriaService.getCriteria(academicYear, call);
        List<String> partNames = new ArrayList<>();
        if (criteria != null) {
            for (EvaluationPart part : criteria.getParts()) {
                partNames.add(part.getName());
            }
        }
        model.addAttribute("academicYear", academicYear);
        model.addAttribute("callsList", ExamCall.values());
        model.addAttribute("groupsList", classGroupsService.getGroupsOfAcademicYear(academicYear));
        model.addAttribute("examCall", call.name());
        model.addAttribute("examCallTitle", call.getTitle());
        model.addAttribute("criteriaScope", call.getScope().name());
        model.addAttribute("groupId", groupId);
        model.addAttribute("criteria", criteria);
        model.addAttribute("calculateError",
                evaluationResultsService.getCalculateError(academicYear, call));
        model.addAttribute("partNames", partNames);
        model.addAttribute("studentsList", gradesService.searchStudents(academicYear, group, null));
        model.addAttribute("resultsTable",
                evaluationResultsService.getResultsTable(academicYear, call));
        // Solo las extraordinarias de mayo y junio dependen de la ordinaria
        boolean dependsOnOrdinary = call.dependsOnOrdinary();
        model.addAttribute("dependsOnOrdinary", dependsOnOrdinary);
        model.addAttribute("ordinaryResults", dependsOnOrdinary
                ? evaluationResultsService.getResultsTable(academicYear, ExamCall.ORDINARY)
                : new HashMap<Long, EvaluationResult>());
        return "result/list";
    }

    @PostMapping("/result/calculate")
    public String calculate(@RequestParam String examCall,
            @RequestParam(required = false) Long groupId,
            @RequestParam(defaultValue = "false") boolean blanksAsAbsent, HttpSession session,
            Principal principal, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        ExamCall call = parseExamCall(examCall);
        ClassGroup group = getGroupOfCourse(groupId, academicYear);
        String error = evaluationResultsService.getCalculateError(academicYear, call);
        if (error != null) {
            redirectAttributes.addFlashAttribute("error", error);
        } else {
            CalculationSummary summary = evaluationResultsService.calculate(academicYear,
                    call, group, blanksAsAbsent, user);
            if (summary != null) {
                redirectAttributes.addFlashAttribute("message", summary.getText());
            } else {
                redirectAttributes.addFlashAttribute("error",
                        evaluationResultsService.getCalculateError(academicYear, call));
            }
        }
        return redirectToResults(call, group == null ? null : group.getId());
    }

    @GetMapping("/result/details/{id}")
    public String details(@PathVariable Long id,
            @RequestParam(required = false) String examCall,
            @RequestParam(required = false) Long groupId, HttpSession session,
            Principal principal, Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        EvaluationResult result = evaluationResultsService.getResult(id);
        if (result == null
                || !result.getEnrollment().getAcademicYear().getId()
                        .equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        // Desde la ficha del alumno se vuelve a la convocatoria del resultado
        ExamCall call = examCall == null ? result.getExamCall() : parseExamCall(examCall);
        getGroupOfCourse(groupId, academicYear);
        model.addAttribute("result", result);
        model.addAttribute("examCall", call.name());
        model.addAttribute("groupId", groupId);
        return "result/details";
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

    private ClassGroup getGroupOfCourse(Long groupId, AcademicYear academicYear) {
        if (groupId == null) {
            return null;
        }
        ClassGroup group = classGroupsService.getGroup(groupId);
        if (group == null || !group.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return group;
    }

    private String redirectToResults(ExamCall call, Long groupId) {
        String url = "redirect:/result/list?examCall=" + call.name();
        if (groupId != null) {
            url += "&groupId=" + groupId;
        }
        return url;
    }

}
