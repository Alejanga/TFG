package com.uniovi.tfg.controllers;

import java.security.Principal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.ActivityPart;
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.EvaluationResult;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.Grade;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.forms.GradesForm;
import com.uniovi.tfg.services.ActivitiesService;
import com.uniovi.tfg.services.ClassGroupsService;
import com.uniovi.tfg.services.CourseAccessService;
import com.uniovi.tfg.services.EnrollmentsService;
import com.uniovi.tfg.services.EvaluationResultsService;
import com.uniovi.tfg.services.GradesService;

import jakarta.servlet.http.HttpSession;

@Controller
public class GradesController {

    private final GradesService gradesService;
    private final ActivitiesService activitiesService;
    private final ClassGroupsService classGroupsService;
    private final EnrollmentsService enrollmentsService;
    private final CourseAccessService courseAccessService;
    private final EvaluationResultsService evaluationResultsService;

    public GradesController(GradesService gradesService, ActivitiesService activitiesService,
            ClassGroupsService classGroupsService, EnrollmentsService enrollmentsService,
            CourseAccessService courseAccessService,
            EvaluationResultsService evaluationResultsService) {
        this.gradesService = gradesService;
        this.activitiesService = activitiesService;
        this.classGroupsService = classGroupsService;
        this.enrollmentsService = enrollmentsService;
        this.courseAccessService = courseAccessService;
        this.evaluationResultsService = evaluationResultsService;
    }

    @GetMapping("/grade/list")
    public String list(@RequestParam(required = false) String examCall,
            @RequestParam(required = false) Long groupId,
            @RequestParam(required = false) String searchText, HttpSession session,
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
        List<Activity> activitiesList = activitiesService.getActivities(academicYear, call);
        int theoryCount = 0;
        int practiceCount = 0;
        int noPartCount = 0;
        for (Activity activity : activitiesList) {
            if (activity.getPart() == ActivityPart.THEORY) {
                theoryCount++;
            } else if (activity.getPart() == ActivityPart.PRACTICE) {
                practiceCount++;
            } else {
                noPartCount++;
            }
        }
        model.addAttribute("academicYear", academicYear);
        model.addAttribute("callsList", ExamCall.values());
        model.addAttribute("groupsList", classGroupsService.getGroupsOfAcademicYear(academicYear));
        model.addAttribute("examCall", call.name());
        model.addAttribute("examCallName", call.getName());
        model.addAttribute("groupId", groupId);
        model.addAttribute("searchText", searchText);
        model.addAttribute("activitiesList", activitiesList);
        model.addAttribute("theoryCount", theoryCount);
        model.addAttribute("practiceCount", practiceCount);
        model.addAttribute("noPartCount", noPartCount);
        model.addAttribute("studentsList",
                gradesService.searchStudents(academicYear, group, searchText));
        model.addAttribute("gradesTable", gradesService.getGradesTable(academicYear, call));
        model.addAttribute("resultsTable",
                evaluationResultsService.getResultsTable(academicYear, call));
        return "grade/list";
    }

    @GetMapping("/grade/student/{id}")
    public String student(@PathVariable Long id,
            @RequestParam(required = false) String examCall,
            @RequestParam(required = false) Long groupId,
            @RequestParam(required = false) String searchText, HttpSession session,
            Principal principal, Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        Enrollment enrollment = enrollmentsService.getEnrollment(id);
        if (enrollment == null
                || !enrollment.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        ExamCall call = parseExamCall(examCall);
        model.addAttribute("enrollment", enrollment);
        model.addAttribute("ordinaryList",
                activitiesService.getActivities(academicYear, ExamCall.ORDINARY));
        model.addAttribute("extraordinaryList",
                activitiesService.getActivities(academicYear, ExamCall.EXTRAORDINARY));
        model.addAttribute("gradesMap", gradesService.getGradesByActivity(enrollment));
        EvaluationResult ordinaryResult = null;
        EvaluationResult extraordinaryResult = null;
        for (EvaluationResult result : evaluationResultsService.getResults(enrollment)) {
            if (result.getExamCall() == ExamCall.ORDINARY) {
                ordinaryResult = result;
            } else if (result.getExamCall() == ExamCall.EXTRAORDINARY) {
                extraordinaryResult = result;
            }
        }
        model.addAttribute("ordinaryResult", ordinaryResult);
        model.addAttribute("extraordinaryResult", extraordinaryResult);
        model.addAttribute("examCall", call.name());
        model.addAttribute("groupId", groupId);
        model.addAttribute("searchText", searchText);
        return "grade/student";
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

    @GetMapping("/grade/edit")
    public String edit(@RequestParam(required = false) Long activityId,
            @RequestParam(required = false) Long groupId, HttpSession session,
            Principal principal, Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        model.addAttribute("academicYear", academicYear);
        model.addAttribute("activitiesList", activitiesService.getActivities(academicYear));
        model.addAttribute("activityGroups", activitiesService.getActivityGroups(academicYear));
        model.addAttribute("groupsList", classGroupsService.getGroupsOfAcademicYear(academicYear));
        model.addAttribute("activityId", activityId);
        model.addAttribute("groupId", groupId);
        ClassGroup group = getGroupOfCourse(groupId, academicYear);
        if (activityId != null) {
            Activity activity = getActivityOfCourse(activityId, academicYear);
            List<Enrollment> studentsList = gradesService.getStudents(activity, group);
            GradesForm gradesForm = new GradesForm();
            gradesForm.setActivityId(activity.getId());
            if (group != null) {
                gradesForm.setGroupId(group.getId());
            }
            Map<Long, Grade> grades = gradesService.getGradesByEnrollment(activity);
            for (Enrollment enrollment : studentsList) {
                Grade grade = grades.get(enrollment.getId());
                if (grade != null) {
                    gradesForm.getValues().put(enrollment.getId(), grade.getScoreText());
                    gradesForm.getVersions().put(enrollment.getId(), grade.getVersion());
                }
            }
            addGradesModel(model, academicYear, activity, group, studentsList, gradesForm,
                    new HashMap<Long, String>(), new ArrayList<Enrollment>());
        }
        return "grade/edit";
    }

    @PostMapping("/grade/edit")
    public String edit(@ModelAttribute("gradesForm") GradesForm gradesForm, HttpSession session,
            Principal principal, Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        Activity activity = getActivityOfCourse(gradesForm.getActivityId(), academicYear);
        ClassGroup group = getGroupOfCourse(gradesForm.getGroupId(), academicYear);
        List<Enrollment> studentsList = gradesService.getStudents(activity, group);
        Map<Long, String> errorsMap = gradesService.checkValues(activity, studentsList,
                gradesForm.getValues());
        if (!errorsMap.isEmpty()) {
            addGradesModel(model, academicYear, activity, group, studentsList, gradesForm,
                    errorsMap, new ArrayList<Enrollment>());
            model.addAttribute("error",
                    "Hay notas que no son válidas. Corrígelas y vuelve a guardar. No se ha guardado nada.");
            return "grade/edit";
        }
        List<Enrollment> removalsList = gradesService.getRemovals(activity, studentsList,
                gradesForm.getValues());
        if (!removalsList.isEmpty() && !gradesForm.isConfirmRemovals()) {
            addGradesModel(model, academicYear, activity, group, studentsList, gradesForm,
                    new HashMap<Long, String>(), removalsList);
            return "grade/edit";
        }
        List<Enrollment> conflicts = gradesService.saveGrades(activity, studentsList,
                gradesForm.getValues(), gradesForm.getVersions(), user);
        if (!conflicts.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", conflictMessage(conflicts));
            return redirectToGrades(activity.getId(), group == null ? null : group.getId());
        }
        redirectAttributes.addFlashAttribute("message", "Notas guardadas.");
        return redirectToGrades(activity.getId(), group == null ? null : group.getId());
    }

    private Activity getActivityOfCourse(Long activityId, AcademicYear academicYear) {
        Activity activity = activityId == null ? null : activitiesService.getActivity(activityId);
        if (activity == null
                || !activity.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return activity;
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

    private void addGradesModel(Model model, AcademicYear academicYear, Activity activity,
            ClassGroup group, List<Enrollment> studentsList, GradesForm gradesForm,
            Map<Long, String> errorsMap, List<Enrollment> removalsList) {
        model.addAttribute("academicYear", academicYear);
        model.addAttribute("activitiesList", activitiesService.getActivities(academicYear));
        model.addAttribute("activityGroups", activitiesService.getActivityGroups(academicYear));
        model.addAttribute("groupsList", classGroupsService.getGroupsOfAcademicYear(academicYear));
        model.addAttribute("activityId", gradesForm.getActivityId());
        model.addAttribute("groupId", gradesForm.getGroupId());
        model.addAttribute("activity", activity);
        model.addAttribute("group", group);
        model.addAttribute("studentsList", studentsList);
        model.addAttribute("gradesForm", gradesForm);
        model.addAttribute("errorsMap", errorsMap);
        model.addAttribute("removalsList", removalsList);
    }

    private String conflictMessage(List<Enrollment> conflicts) {
        StringBuilder names = new StringBuilder();
        for (Enrollment enrollment : conflicts) {
            if (names.length() > 0) {
                names.append("; ");
            }
            names.append(enrollment.getStudent().getUo()).append(" - ")
                    .append(enrollment.getStudent().getLastName()).append(", ")
                    .append(enrollment.getStudent().getName());
        }
        return "Otra persona ha cambiado las notas de estos alumnos mientras editabas: "
                + names.toString()
                + ". No se ha guardado nada. Revisa las notas actuales y vuelve a escribir tus cambios.";
    }

    private String redirectToGrades(Long activityId, Long groupId) {
        String url = "redirect:/grade/edit?activityId=" + activityId;
        if (groupId != null) {
            url += "&groupId=" + groupId;
        }
        return url;
    }

}
