package com.uniovi.tfg.controllers;

import java.security.Principal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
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

import jakarta.servlet.http.HttpSession;

@Controller
@ConditionalOnProperty(name = "app.attendance.enabled", havingValue = "true")
public class AttendanceHistoryController {

    private final AttendanceRecordsService attendanceRecordsService;
    private final ClassGroupsService classGroupsService;
    private final EnrollmentsService enrollmentsService;
    private final CourseAccessService courseAccessService;

    public AttendanceHistoryController(AttendanceRecordsService attendanceRecordsService,
            ClassGroupsService classGroupsService, EnrollmentsService enrollmentsService,
            CourseAccessService courseAccessService) {
        this.attendanceRecordsService = attendanceRecordsService;
        this.classGroupsService = classGroupsService;
        this.enrollmentsService = enrollmentsService;
        this.courseAccessService = courseAccessService;
    }

    @GetMapping("/attendance/history")
    public String history(@RequestParam(required = false) Long enrollmentId,
            @RequestParam(required = false) Long groupId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            HttpSession session, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        Enrollment enrollment = getEnrollmentOfCourse(enrollmentId, academicYear);
        ClassGroup group = getGroupOfCourse(groupId, academicYear);
        LocalDate startDate = from != null ? from : academicYear.getStartDate();
        LocalDate endDate = to != null ? to : academicYear.getEndDate();
        List<AttendanceRecord> records = Collections.emptyList();
        if (startDate.isAfter(endDate)) {
            model.addAttribute("error", "La fecha final no puede ser anterior a la inicial.");
        } else {
            records = attendanceRecordsService.getHistory(academicYear, enrollmentId,
                    group == null ? null : group.getId(), startDate, endDate);
        }
        model.addAttribute("academicYear", academicYear);
        model.addAttribute("recordsList", records);
        model.addAttribute("presentCount",
                attendanceRecordsService.count(records, AttendanceStatus.PRESENT));
        model.addAttribute("absentCount",
                attendanceRecordsService.count(records, AttendanceStatus.ABSENT));
        model.addAttribute("pendingCount",
                attendanceRecordsService.count(records, AttendanceStatus.PENDING));
        model.addAttribute("groupsList", classGroupsService.getGroupsOfAcademicYear(academicYear));
        model.addAttribute("enrollmentsList",
                enrollmentsService.getEnrollmentsOfAcademicYear(academicYear));
        model.addAttribute("enrollmentId", enrollmentId);
        model.addAttribute("groupId", groupId);
        model.addAttribute("from", startDate);
        model.addAttribute("to", endDate);
        if (enrollment != null) {
            model.addAttribute("enrollment", enrollment);
        }
        return "attendance/history";
    }

    private Enrollment getEnrollmentOfCourse(Long enrollmentId, AcademicYear academicYear) {
        if (enrollmentId == null) {
            return null;
        }
        Enrollment enrollment = enrollmentsService.getEnrollment(enrollmentId);
        if (enrollment == null
                || !enrollment.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return enrollment;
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

}
