package com.uniovi.tfg.controllers;

import java.net.URI;
import java.security.Principal;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.ScannedExam;
import com.uniovi.tfg.entities.ScannedExamVersion;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.services.ActivitiesService;
import com.uniovi.tfg.services.CourseAccessService;
import com.uniovi.tfg.services.EnrollmentsService;
import com.uniovi.tfg.services.FileStorageService;
import com.uniovi.tfg.services.ScannedExamsService;
import com.uniovi.tfg.services.StorageException;

import jakarta.servlet.http.HttpSession;

@Controller
public class ScannedExamsController {

    private final ScannedExamsService scannedExamsService;
    private final ActivitiesService activitiesService;
    private final EnrollmentsService enrollmentsService;
    private final CourseAccessService courseAccessService;
    private final FileStorageService fileStorageService;

    public ScannedExamsController(ScannedExamsService scannedExamsService,
            ActivitiesService activitiesService, EnrollmentsService enrollmentsService,
            CourseAccessService courseAccessService, FileStorageService fileStorageService) {
        this.scannedExamsService = scannedExamsService;
        this.activitiesService = activitiesService;
        this.enrollmentsService = enrollmentsService;
        this.courseAccessService = courseAccessService;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/scan/add")
    public String add(@RequestParam(required = false) Long activityId,
            @RequestParam(required = false) Long enrollmentId, HttpSession session,
            Principal principal, Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        Activity activity = null;
        if (activityId != null) {
            activity = activitiesService.getActivity(activityId);
            if (activity == null
                    || !activity.getAcademicYear().getId().equals(academicYear.getId())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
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
        return addForm(model, academicYear, activity, enrollment, null);
    }

    @PostMapping("/scan/add")
    public String add(@RequestParam Long activityId, @RequestParam Long enrollmentId,
            @RequestParam("file") MultipartFile file, HttpSession session, Principal principal,
            Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        Activity activity = activitiesService.getActivity(activityId);
        if (activity == null
                || !activity.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        Enrollment enrollment = enrollmentsService.getEnrollment(enrollmentId);
        if (enrollment == null
                || !enrollment.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        ScannedExamVersion version;
        try {
            version = scannedExamsService.archiveScannedExam(activity, enrollment, file, user);
        } catch (StorageException e) {
            return addForm(model, academicYear, activity, enrollment, e.getMessage());
        }
        redirectAttributes.addFlashAttribute("message",
                "Examen archivado (versión " + version.getNumber() + ").");
        return "redirect:/scan/details/" + version.getScannedExam().getId();
    }

    @GetMapping("/scan/details/{id}")
    public String details(@PathVariable Long id,
            @RequestParam(required = false) Integer unavailable, HttpSession session,
            Principal principal, Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        ScannedExam scannedExam = scannedExamsService.getScannedExam(id);
        if (scannedExam == null
                || !scannedExam.getActivity().getAcademicYear().getId()
                        .equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("scannedExam", scannedExam);
        model.addAttribute("versionsList", scannedExamsService.getVersions(scannedExam));
        model.addAttribute("unavailable", unavailable);
        return "scan/details";
    }

    @GetMapping("/scan/download/{id}/{number}")
    public ResponseEntity<Resource> download(@PathVariable Long id, @PathVariable int number,
            Principal principal) {
        User user = courseAccessService.getCurrentUser(principal);
        ScannedExam scannedExam = scannedExamsService.getScannedExam(id);
        if (scannedExam == null || !courseAccessService.canAccessCourse(user,
                scannedExam.getActivity().getAcademicYear())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        ScannedExamVersion version = scannedExamsService.getVersion(scannedExam, number);
        if (version == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        ResponseEntity<Resource> response = fileStorageService.getDownload(version.getFile());
        if (response == null) {
            URI location = URI.create("/scan/details/" + id + "?unavailable=" + number);
            return ResponseEntity.status(HttpStatus.FOUND).location(location).build();
        }
        return response;
    }

    private String addForm(Model model, AcademicYear academicYear, Activity activity,
            Enrollment enrollment, String fileError) {
        model.addAttribute("academicYear", academicYear);
        model.addAttribute("activitiesList", activitiesService.getActivities(academicYear));
        model.addAttribute("enrollmentsList",
                enrollmentsService.getEnrollmentsOfAcademicYear(academicYear));
        model.addAttribute("activity", activity);
        model.addAttribute("enrollment", enrollment);
        model.addAttribute("existing", activity != null && enrollment != null
                ? scannedExamsService.getScannedExam(activity, enrollment)
                : null);
        model.addAttribute("maxFileSize", fileStorageService.getMaxFileSize());
        model.addAttribute("maxFileSizeText", fileStorageService.getMaxFileSizeText());
        model.addAttribute("formatsText",
                fileStorageService.getFormatsText(FileStorageService.SCAN_FORMATS));
        if (fileError != null) {
            model.addAttribute("fileError", fileError);
        }
        return "scan/add";
    }

}
