package com.uniovi.tfg.controllers;

import java.security.Principal;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
import com.uniovi.tfg.entities.AttendanceRecord;
import com.uniovi.tfg.entities.AttendanceStatus;
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.services.AttendanceRecordsService;
import com.uniovi.tfg.services.ClassGroupsService;
import com.uniovi.tfg.services.CourseAccessService;
import com.uniovi.tfg.services.EnrollmentsService;
import com.uniovi.tfg.services.GradesService;
import com.uniovi.tfg.services.ScannedExamsService;

import jakarta.servlet.http.HttpSession;

@Controller
public class StudentsController {

    private final EnrollmentsService enrollmentsService;
    private final ClassGroupsService classGroupsService;
    private final CourseAccessService courseAccessService;
    private final AttendanceRecordsService attendanceRecordsService;
    private final ScannedExamsService scannedExamsService;
    private final GradesService gradesService;

    public StudentsController(EnrollmentsService enrollmentsService,
            ClassGroupsService classGroupsService,
            CourseAccessService courseAccessService,
            AttendanceRecordsService attendanceRecordsService,
            ScannedExamsService scannedExamsService, GradesService gradesService) {
        this.enrollmentsService = enrollmentsService;
        this.classGroupsService = classGroupsService;
        this.courseAccessService = courseAccessService;
        this.attendanceRecordsService = attendanceRecordsService;
        this.scannedExamsService = scannedExamsService;
        this.gradesService = gradesService;
    }

    @GetMapping("/student/list")
    public String list(@RequestParam(required = false) String searchText,
            @RequestParam(required = false) Long groupId,
            @RequestParam(required = false) String sort, Pageable pageable,
            HttpSession session, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        ClassGroup group = null;
        if (groupId != null) {
            group = classGroupsService.getGroup(groupId);
            if (group == null
                    || !group.getAcademicYear().getId().equals(academicYear.getId())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
        }
        Page<Enrollment> page = enrollmentsService.searchEnrollments(academicYear,
                searchText, group, sort, pageable);
        model.addAttribute("academicYear", academicYear);
        model.addAttribute("enrollmentsList", page.getContent());
        model.addAttribute("page", page);
        model.addAttribute("groupsList", classGroupsService.getGroupsOfAcademicYear(academicYear));
        model.addAttribute("searchText", searchText);
        model.addAttribute("groupId", groupId);
        model.addAttribute("sort", sort);
        model.addAttribute("totalEnrollments",
                enrollmentsService.countEnrollments(academicYear));
        return "student/list";
    }

    @GetMapping("/student/details/{id}")
    public String details(@PathVariable Long id,
            @RequestParam(required = false) String searchText,
            @RequestParam(required = false) Long groupId,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) Integer page,
            HttpSession session, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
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
        List<AttendanceRecord> attendanceList =
                attendanceRecordsService.getRecordsOfEnrollment(enrollment);
        model.addAttribute("enrollment", enrollment);
        model.addAttribute("attendanceList", attendanceList);
        model.addAttribute("scansList", scannedExamsService.getScannedExams(enrollment));
        model.addAttribute("gradesList", gradesService.getGradesOfEnrollment(enrollment));
        model.addAttribute("presentCount",
                attendanceRecordsService.count(attendanceList, AttendanceStatus.PRESENT));
        model.addAttribute("absentCount",
                attendanceRecordsService.count(attendanceList, AttendanceStatus.ABSENT));
        model.addAttribute("pendingCount",
                attendanceRecordsService.count(attendanceList, AttendanceStatus.PENDING));
        model.addAttribute("searchText", searchText);
        model.addAttribute("groupId", groupId);
        model.addAttribute("sort", sort);
        model.addAttribute("page", page);
        return "student/details";
    }

    @GetMapping("/student/delete/{id}")
    public String delete(@PathVariable Long id, HttpSession session, Principal principal,
            Model model, RedirectAttributes redirectAttributes) {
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
        model.addAttribute("enrollment", enrollment);
        model.addAttribute("deleteError", enrollmentsService.getDeleteError(enrollment));
        return "student/delete";
    }

    @PostMapping("/student/delete/{id}")
    public String delete(@PathVariable Long id, HttpSession session, Principal principal,
            RedirectAttributes redirectAttributes) {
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
        if (!enrollmentsService.deleteEnrollment(enrollment)) {
            redirectAttributes.addFlashAttribute("error",
                    enrollmentsService.getDeleteError(enrollment));
            return "redirect:/student/details/" + id;
        }
        redirectAttributes.addFlashAttribute("message", "Alumno quitado del curso.");
        return "redirect:/student/list";
    }

}
