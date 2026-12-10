package com.uniovi.tfg.controllers;

import java.security.Principal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.ScannedExam;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.services.ActivitiesService;
import com.uniovi.tfg.services.CourseAccessService;
import com.uniovi.tfg.services.EnrollmentsService;
import com.uniovi.tfg.services.ExamStatementsService;
import com.uniovi.tfg.services.ScannedExamsService;

import jakarta.servlet.http.HttpSession;

@Controller
public class ExamsController {

    private final ExamStatementsService examStatementsService;
    private final ScannedExamsService scannedExamsService;
    private final ActivitiesService activitiesService;
    private final EnrollmentsService enrollmentsService;
    private final CourseAccessService courseAccessService;

    public ExamsController(ExamStatementsService examStatementsService,
            ScannedExamsService scannedExamsService, ActivitiesService activitiesService,
            EnrollmentsService enrollmentsService, CourseAccessService courseAccessService) {
        this.examStatementsService = examStatementsService;
        this.scannedExamsService = scannedExamsService;
        this.activitiesService = activitiesService;
        this.enrollmentsService = enrollmentsService;
        this.courseAccessService = courseAccessService;
    }

    @GetMapping("/exam/list")
    public String list(@RequestParam(required = false) String examCall,
            @RequestParam(required = false) Long activityId,
            @RequestParam(required = false) Long enrollmentId, Pageable pageable,
            HttpSession session, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        ExamCall call = parseExamCall(examCall);
        Activity activity = null;
        if (activityId != null) {
            activity = activitiesService.getActivity(activityId);
            if (activity == null
                    || !activity.getAcademicYear().getId().equals(academicYear.getId())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            // Al cambiar de convocatoria se descarta la actividad si es de otra
            if (call != null && activity.getExamCall() != call) {
                activity = null;
                activityId = null;
            }
        }
        Enrollment enrollment = null;
        if (enrollmentId != null) {
            enrollment = enrollmentsService.getEnrollment(enrollmentId);
            if (enrollment == null
                    || !enrollment.getAcademicYear().getId().equals(academicYear.getId())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
        }
        Page<ScannedExam> page = scannedExamsService.searchScannedExams(academicYear, call,
                activity, enrollment, pageable);
        model.addAttribute("academicYear", academicYear);
        model.addAttribute("callsList", ExamCall.values());
        model.addAttribute("activitiesList", activitiesService.getActivities(academicYear));
        model.addAttribute("activityGroups", call == null
                ? activitiesService.getActivityGroups(academicYear)
                : activitiesService.getActivityGroups(academicYear, call));
        model.addAttribute("examCall", call == null ? null : call.name());
        model.addAttribute("activityId", activityId);
        model.addAttribute("enrollmentId", enrollmentId);
        model.addAttribute("filtered",
                call != null || activityId != null || enrollmentId != null);
        model.addAttribute("enrollment", enrollment);
        model.addAttribute("enrollmentsList",
                enrollmentsService.getEnrollmentsOfAcademicYear(academicYear));
        model.addAttribute("statementsList",
                examStatementsService.getStatements(academicYear, call, activity));
        model.addAttribute("scansList", page.getContent());
        model.addAttribute("page", page);
        return "exam/list";
    }

    private ExamCall parseExamCall(String examCall) {
        if (examCall == null || examCall.isBlank()) {
            return null;
        }
        try {
            return ExamCall.valueOf(examCall);
        } catch (IllegalArgumentException e) {
            // Una convocatoria desconocida se trata como si no se hubiera elegido ninguna
            return null;
        }
    }

}
