package com.uniovi.tfg.controllers;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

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
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.ActivityType;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.services.ActivitiesService;
import com.uniovi.tfg.services.CourseAccessService;
import com.uniovi.tfg.services.ExamStatementsService;
import com.uniovi.tfg.services.ScannedExamsService;
import com.uniovi.tfg.validators.ActivityFormValidator;

import jakarta.servlet.http.HttpSession;

@Controller
public class ActivitiesController {

    private final ActivitiesService activitiesService;
    private final ActivityFormValidator activityFormValidator;
    private final CourseAccessService courseAccessService;
    private final ExamStatementsService examStatementsService;
    private final ScannedExamsService scannedExamsService;

    public ActivitiesController(ActivitiesService activitiesService,
            ActivityFormValidator activityFormValidator,
            CourseAccessService courseAccessService,
            ExamStatementsService examStatementsService,
            ScannedExamsService scannedExamsService) {
        this.activitiesService = activitiesService;
        this.activityFormValidator = activityFormValidator;
        this.courseAccessService = courseAccessService;
        this.examStatementsService = examStatementsService;
        this.scannedExamsService = scannedExamsService;
    }

    @GetMapping("/activity/list")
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
        Map<ExamCall, List<Activity>> activitiesByCall = new LinkedHashMap<>();
        boolean hasExtraordinaryActivities = false;
        for (ExamCall call : ExamCall.values()) {
            List<Activity> activities = activitiesService.getActivities(academicYear, call);
            if (call == ExamCall.ORDINARY || !activities.isEmpty()) {
                activitiesByCall.put(call, activities);
            }
            if (call != ExamCall.ORDINARY && !activities.isEmpty()) {
                hasExtraordinaryActivities = true;
            }
        }
        model.addAttribute("activitiesByCall", activitiesByCall);
        model.addAttribute("hasExtraordinaryActivities", hasExtraordinaryActivities);
        return "activity/list";
    }

    @GetMapping("/activity/add")
    public String add(HttpSession session, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        model.addAttribute("academicYear", academicYear);
        model.addAttribute("activity", new Activity(academicYear, null, ExamCall.ORDINARY,
                new BigDecimal("10")));
        model.addAttribute("callsList", ExamCall.values());
        model.addAttribute("typesList", ActivityType.values());
        model.addAttribute("partsByCall", getPartsByCall(academicYear));
        return "activity/add";
    }

    @PostMapping("/activity/add")
    public String add(@ModelAttribute("activity") Activity activity, BindingResult result,
            HttpSession session, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        activity.setAcademicYear(academicYear);
        activityFormValidator.validate(activity, result);
        if (result.hasErrors()) {
            model.addAttribute("academicYear", academicYear);
            model.addAttribute("callsList", ExamCall.values());
            model.addAttribute("typesList", ActivityType.values());
            model.addAttribute("partsByCall", getPartsByCall(academicYear));
            return "activity/add";
        }
        Activity saved = activitiesService.addActivity(activity, academicYear);
        redirectAttributes.addFlashAttribute("message", "Actividad creada.");
        return "redirect:/activity/details/" + saved.getId();
    }

    @GetMapping("/activity/details/{id}")
    public String details(@PathVariable Long id, HttpSession session, Principal principal,
            Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        Activity activity = activitiesService.getActivity(id);
        if (activity == null
                || !activity.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("activity", activity);
        model.addAttribute("statementsList", examStatementsService.getStatements(activity));
        model.addAttribute("scansList", scannedExamsService.getScannedExams(activity));
        return "activity/details";
    }

    @GetMapping("/activity/edit/{id}")
    public String edit(@PathVariable Long id, HttpSession session, Principal principal,
            Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        Activity activity = activitiesService.getActivity(id);
        if (activity == null
                || !activity.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("activity", activity);
        model.addAttribute("callsList", ExamCall.values());
        model.addAttribute("typesList", ActivityType.values());
        model.addAttribute("partsByCall", getPartsByCall(academicYear));
        return "activity/edit";
    }

    @PostMapping("/activity/edit/{id}")
    public String edit(@PathVariable Long id, @ModelAttribute("activity") Activity activity,
            BindingResult result, HttpSession session, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        Activity stored = activitiesService.getActivity(id);
        if (stored == null
                || !stored.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        activity.setId(id);
        activity.setAcademicYear(stored.getAcademicYear());
        activityFormValidator.validate(activity, result);
        if (result.hasErrors()) {
            model.addAttribute("callsList", ExamCall.values());
            model.addAttribute("typesList", ActivityType.values());
            model.addAttribute("partsByCall", getPartsByCall(academicYear));
            return "activity/edit";
        }
        boolean partChanged = !Objects.equals(stored.getPartName(), activity.getPartName())
                && activitiesService.isUsedInCriteria(stored);
        if (!activitiesService.updateActivity(id, activity)) {
            redirectAttributes.addFlashAttribute("error",
                    "Otra persona ha modificado esta actividad mientras la editabas. Revisa los datos actuales y vuelve a guardar.");
            return "redirect:/activity/edit/" + id;
        }
        redirectAttributes.addFlashAttribute("message", partChanged
                ? "Actividad guardada. Ha cambiado de parte, así que los criterios de evaluación vuelven a ser un borrador: ponle su peso en la parte nueva y vuelve a validarlos."
                : "Actividad actualizada.");
        return "redirect:/activity/details/" + id;
    }

    @GetMapping("/activity/delete/{id}")
    public String delete(@PathVariable Long id, HttpSession session, Principal principal,
            Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        Activity activity = activitiesService.getActivity(id);
        if (activity == null
                || !activity.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("activity", activity);
        model.addAttribute("deleteError", activitiesService.getDeleteError(activity));
        model.addAttribute("deleteWarnings", activitiesService.getDeleteWarnings(activity));
        return "activity/delete";
    }

    @PostMapping("/activity/delete/{id}")
    public String delete(@PathVariable Long id, HttpSession session, Principal principal,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        Activity activity = activitiesService.getActivity(id);
        if (activity == null
                || !activity.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (!activitiesService.deleteActivity(activity)) {
            redirectAttributes.addFlashAttribute("error",
                    activitiesService.getDeleteError(activity));
            return "redirect:/activity/details/" + id;
        }
        redirectAttributes.addFlashAttribute("message", "Actividad eliminada.");
        return "redirect:/activity/list";
    }

    private Map<String, List<String>> getPartsByCall(AcademicYear academicYear) {
        Map<String, List<String>> partsByCall = new LinkedHashMap<>();
        for (ExamCall call : ExamCall.values()) {
            partsByCall.put(call.name(), activitiesService.getPartNames(academicYear, call));
        }
        return partsByCall;
    }

}
