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
import com.uniovi.tfg.entities.ExamStatement;
import com.uniovi.tfg.entities.ExamStatementVersion;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.services.ActivitiesService;
import com.uniovi.tfg.services.CourseAccessService;
import com.uniovi.tfg.services.ExamStatementsService;
import com.uniovi.tfg.services.FileStorageService;
import com.uniovi.tfg.services.StorageException;

import jakarta.servlet.http.HttpSession;

@Controller
public class ExamStatementsController {

    private final ExamStatementsService examStatementsService;
    private final ActivitiesService activitiesService;
    private final CourseAccessService courseAccessService;
    private final FileStorageService fileStorageService;

    public ExamStatementsController(ExamStatementsService examStatementsService,
            ActivitiesService activitiesService, CourseAccessService courseAccessService,
            FileStorageService fileStorageService) {
        this.examStatementsService = examStatementsService;
        this.activitiesService = activitiesService;
        this.courseAccessService = courseAccessService;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/statement/add")
    public String add(@RequestParam(required = false) Long activityId, HttpSession session,
            Principal principal, Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        if (activityId != null) {
            Activity activity = activitiesService.getActivity(activityId);
            if (activity == null
                    || !activity.getAcademicYear().getId().equals(academicYear.getId())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
        }
        return addForm(model, academicYear, activityId, "");
    }

    @PostMapping("/statement/add")
    public String add(@RequestParam(required = false) Long activityId,
            @RequestParam(required = false) String title,
            @RequestParam("file") MultipartFile file, HttpSession session, Principal principal,
            Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        Activity activity = null;
        String activityError = null;
        if (activityId == null) {
            activityError = "Elige la actividad.";
        } else {
            activity = activitiesService.getActivity(activityId);
            if (activity == null
                    || !activity.getAcademicYear().getId().equals(academicYear.getId())) {
                activity = null;
                activityError = "La actividad no es de este curso.";
            }
        }
        String trimmedTitle = title == null ? "" : title.trim();
        String titleError = null;
        if (trimmedTitle.isEmpty()) {
            titleError = "Este campo no puede estar vacío";
        } else if (trimmedTitle.length() > 200) {
            titleError = "El título debe tener entre 1 y 200 caracteres";
        }
        if (activityError != null || titleError != null) {
            if (activityError != null) {
                model.addAttribute("activityError", activityError);
            }
            if (titleError != null) {
                model.addAttribute("titleError", titleError);
            }
            return addForm(model, academicYear, activityId, title);
        }
        ExamStatementVersion version;
        try {
            version = examStatementsService.archiveStatement(activity, title, file, user);
        } catch (StorageException e) {
            model.addAttribute("fileError", e.getMessage());
            return addForm(model, academicYear, activityId, title);
        }
        if (version.getNumber() == 1) {
            redirectAttributes.addFlashAttribute("message", "Enunciado archivado.");
        } else {
            redirectAttributes.addFlashAttribute("message",
                    "Ya había un enunciado con ese título: se ha guardado como versión "
                            + version.getNumber() + ".");
        }
        return "redirect:/activity/details/" + activity.getId();
    }

    @GetMapping("/statement/details/{id}")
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
        ExamStatement statement = examStatementsService.getStatement(id);
        if (statement == null
                || !statement.getActivity().getAcademicYear().getId()
                        .equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("statement", statement);
        model.addAttribute("versionsList", examStatementsService.getVersions(statement));
        model.addAttribute("unavailable", unavailable);
        return "statement/details";
    }

    @GetMapping("/statement/download/{id}/{number}")
    public ResponseEntity<Resource> download(@PathVariable Long id, @PathVariable int number,
            Principal principal) {
        User user = courseAccessService.getCurrentUser(principal);
        ExamStatement statement = examStatementsService.getStatement(id);
        if (statement == null || !courseAccessService.canAccessCourse(user,
                statement.getActivity().getAcademicYear())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        ExamStatementVersion version = examStatementsService.getVersion(statement, number);
        if (version == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        ResponseEntity<Resource> response = fileStorageService.getDownload(version.getFile());
        if (response == null) {
            URI location = URI.create("/statement/details/" + id + "?unavailable=" + number);
            return ResponseEntity.status(HttpStatus.FOUND).location(location).build();
        }
        return response;
    }

    @GetMapping("/statement/delete/{id}")
    public String delete(@PathVariable Long id, HttpSession session, Principal principal,
            Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        ExamStatement statement = examStatementsService.getStatement(id);
        if (statement == null
                || !statement.getActivity().getAcademicYear().getId()
                        .equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("statement", statement);
        model.addAttribute("versionsCount", examStatementsService.getVersions(statement).size());
        return "statement/delete";
    }

    @PostMapping("/statement/delete/{id}")
    public String delete(@PathVariable Long id, HttpSession session, Principal principal,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        ExamStatement statement = examStatementsService.getStatement(id);
        if (statement == null
                || !statement.getActivity().getAcademicYear().getId()
                        .equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        Long activityId = statement.getActivity().getId();
        examStatementsService.deleteStatement(statement);
        redirectAttributes.addFlashAttribute("message", "Enunciado eliminado.");
        return "redirect:/activity/details/" + activityId;
    }

    private String addForm(Model model, AcademicYear academicYear, Long activityId,
            String title) {
        model.addAttribute("academicYear", academicYear);
        model.addAttribute("activitiesList", activitiesService.getActivities(academicYear));
        model.addAttribute("activityId", activityId);
        model.addAttribute("title", title == null ? "" : title);
        model.addAttribute("maxFileSize", fileStorageService.getMaxFileSize());
        model.addAttribute("maxFileSizeText", fileStorageService.getMaxFileSizeText());
        model.addAttribute("formatsText", fileStorageService
                .getFormatsText(FileStorageService.STATEMENT_FORMATS));
        return "statement/add";
    }

}
