package com.uniovi.tfg.controllers;

import java.io.IOException;
import java.io.InputStream;
import java.security.Principal;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.ImportRecord;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.imports.ImportChangeType;
import com.uniovi.tfg.imports.ImportConflictException;
import com.uniovi.tfg.imports.ImportPreview;
import com.uniovi.tfg.imports.SiesFile;
import com.uniovi.tfg.services.CourseAccessService;
import com.uniovi.tfg.services.FileStorageService;
import com.uniovi.tfg.services.SiesStudentsReader;
import com.uniovi.tfg.services.StudentsImportService;
import com.uniovi.tfg.util.CountText;

import jakarta.servlet.http.HttpSession;

@Controller
public class StudentsImportController {

    private static final String IMPORT_PREVIEW = "importPreview";

    private final SiesStudentsReader siesStudentsReader;
    private final StudentsImportService studentsImportService;
    private final CourseAccessService courseAccessService;
    private final FileStorageService fileStorageService;

    public StudentsImportController(SiesStudentsReader siesStudentsReader,
            StudentsImportService studentsImportService,
            CourseAccessService courseAccessService, FileStorageService fileStorageService) {
        this.siesStudentsReader = siesStudentsReader;
        this.studentsImportService = studentsImportService;
        this.courseAccessService = courseAccessService;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/student/import")
    public String importForm(HttpSession session, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        model.addAttribute("academicYear", academicYear);
        model.addAttribute("lastImport", studentsImportService.getLastImport(academicYear));
        model.addAttribute("maxFileSize", fileStorageService.getMaxFileSize());
        model.addAttribute("maxFileSizeText", fileStorageService.getMaxFileSizeText());
        return "student/import";
    }

    @PostMapping("/student/import")
    public String importFile(@RequestParam("file") MultipartFile file, HttpSession session,
            Principal principal, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        if (file == null || file.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Selecciona el archivo de SIES.");
            return "redirect:/student/import";
        }
        if (file.getSize() > fileStorageService.getMaxFileSize()) {
            redirectAttributes.addFlashAttribute("error",
                    "El archivo ocupa más de " + fileStorageService.getMaxFileSizeText()
                            + ", que es el tamaño máximo.");
            return "redirect:/student/import";
        }
        SiesFile siesFile;
        try (InputStream input = file.getInputStream()) {
            siesFile = siesStudentsReader.read(input);
        } catch (IOException e) {
            redirectAttributes.addFlashAttribute("error", "No se ha podido leer el archivo.");
            return "redirect:/student/import";
        }
        ImportPreview preview = studentsImportService.compare(academicYear, siesFile,
                file.getOriginalFilename());
        session.setAttribute(IMPORT_PREVIEW, preview);
        return "redirect:/student/import/preview";
    }

    @GetMapping("/student/import/preview")
    public String preview(HttpSession session, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        ImportPreview preview = getPreview(session, academicYear);
        if (preview == null) {
            return "redirect:/student/import";
        }
        model.addAttribute("academicYear", academicYear);
        model.addAttribute("preview", preview);
        model.addAttribute("newList", preview.changesOf(ImportChangeType.NEW));
        model.addAttribute("groupChangeList", preview.changesOf(ImportChangeType.GROUP_CHANGE));
        model.addAttribute("dataChangeList", preview.changesOf(ImportChangeType.DATA_CHANGE));
        model.addAttribute("unchangedCount", preview.countOf(ImportChangeType.UNCHANGED));
        return "student/preview";
    }

    @PostMapping("/student/import/confirm")
    public String confirm(HttpSession session, Principal principal,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        ImportPreview preview = getPreview(session, academicYear);
        if (preview == null) {
            return "redirect:/student/import";
        }
        if (!preview.isConfirmable()) {
            redirectAttributes.addFlashAttribute("error",
                    "No se puede confirmar mientras haya incidencias.");
            return "redirect:/student/import/preview";
        }
        ImportRecord record;
        try {
            record = studentsImportService.confirm(preview, academicYear, user);
        } catch (ImportConflictException e) {
            session.removeAttribute(IMPORT_PREVIEW);
            redirectAttributes.addFlashAttribute("error",
                    e.getMessage() + " Vuelve a subir el archivo.");
            return "redirect:/student/import";
        }
        session.removeAttribute(IMPORT_PREVIEW);
        redirectAttributes.addFlashAttribute("message",
                "Importación terminada: "
                        + CountText.of(record.getNewCount(), "alta", "altas") + ", "
                        + CountText.of(record.getChangedCount(), "cambio", "cambios") + " y "
                        + record.getUnchangedCount() + " sin cambios.");
        return "redirect:/student/list";
    }

    @PostMapping("/student/import/cancel")
    public String cancel(HttpSession session) {
        session.removeAttribute(IMPORT_PREVIEW);
        return "redirect:/student/list";
    }

    @PostMapping("/student/import/groups")
    public String createGroups(HttpSession session, Principal principal,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        ImportPreview preview = getPreview(session, academicYear);
        if (preview == null) {
            return "redirect:/student/import";
        }
        List<String> created = studentsImportService.createMissingGroups(academicYear, preview);
        ImportPreview updated = studentsImportService.compare(academicYear, preview.getFile(),
                preview.getFileName());
        session.setAttribute(IMPORT_PREVIEW, updated);
        if (!created.isEmpty()) {
            redirectAttributes.addFlashAttribute("message",
                    "Grupos creados: " + String.join(", ", created));
        }
        return "redirect:/student/import/preview";
    }

    private ImportPreview getPreview(HttpSession session, AcademicYear academicYear) {
        ImportPreview preview = (ImportPreview) session.getAttribute(IMPORT_PREVIEW);
        if (preview == null) {
            return null;
        }
        // La revisión se descarta si se ha cambiado de curso
        if (!academicYear.getId().equals(preview.getAcademicYearId())) {
            session.removeAttribute(IMPORT_PREVIEW);
            return null;
        }
        return preview;
    }

}
