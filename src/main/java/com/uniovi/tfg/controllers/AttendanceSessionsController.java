package com.uniovi.tfg.controllers;

import java.security.Principal;
import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.AttendanceRecord;
import com.uniovi.tfg.entities.AttendanceSession;
import com.uniovi.tfg.entities.AttendanceStatus;
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.forms.AttendanceForm;
import com.uniovi.tfg.services.AttendanceSessionsService;
import com.uniovi.tfg.services.ClassGroupsService;
import com.uniovi.tfg.services.CourseAccessService;
import com.uniovi.tfg.validators.AttendanceSessionFormValidator;

import jakarta.servlet.http.HttpSession;

@Controller
@ConditionalOnProperty(name = "app.attendance.enabled", havingValue = "true")
public class AttendanceSessionsController {

    private final AttendanceSessionsService attendanceSessionsService;
    private final ClassGroupsService classGroupsService;
    private final CourseAccessService courseAccessService;
    private final AttendanceSessionFormValidator attendanceSessionFormValidator;

    public AttendanceSessionsController(AttendanceSessionsService attendanceSessionsService,
            ClassGroupsService classGroupsService,
            CourseAccessService courseAccessService,
            AttendanceSessionFormValidator attendanceSessionFormValidator) {
        this.attendanceSessionsService = attendanceSessionsService;
        this.classGroupsService = classGroupsService;
        this.courseAccessService = courseAccessService;
        this.attendanceSessionFormValidator = attendanceSessionFormValidator;
    }

    @GetMapping("/attendance/list")
    public String list(@RequestParam(required = false) Long groupId,
            HttpSession session, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        ClassGroup group = getGroupOfCourse(groupId, academicYear);
        model.addAttribute("academicYear", academicYear);
        model.addAttribute("groupsList", classGroupsService.getGroupsOfAcademicYear(academicYear));
        model.addAttribute("groupId", groupId);
        model.addAttribute("sessionsList", attendanceSessionsService.getSessions(academicYear, group));
        model.addAttribute("attendanceSessionsService", attendanceSessionsService);
        model.addAttribute("presentStatus", AttendanceStatus.PRESENT);
        model.addAttribute("absentStatus", AttendanceStatus.ABSENT);
        model.addAttribute("pendingStatus", AttendanceStatus.PENDING);
        return "attendance/list";
    }

    @GetMapping("/attendance/add")
    public String add(@RequestParam(required = false) Long groupId,
            HttpSession session, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        ClassGroup group = getGroupOfCourse(groupId, academicYear);
        AttendanceSession attendanceSession = new AttendanceSession();
        attendanceSession.setAcademicYear(academicYear);
        attendanceSession.setGroup(group);
        model.addAttribute("attendanceSession", attendanceSession);
        model.addAttribute("groupsList", classGroupsService.getGroupsOfAcademicYear(academicYear));
        model.addAttribute("groupId", groupId);
        return "attendance/add";
    }

    @PostMapping("/attendance/add")
    public String add(@ModelAttribute("attendanceSession") AttendanceSession attendanceSession,
            BindingResult result, @RequestParam(required = false) Long groupId,
            HttpSession session, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        attendanceSession.setAcademicYear(academicYear);
        attendanceSession.setGroup(getGroupOfCourse(groupId, academicYear));
        attendanceSessionFormValidator.validate(attendanceSession, result);
        if (result.hasErrors()) {
            addExistingSession(attendanceSession, result, model);
            model.addAttribute("groupsList", classGroupsService.getGroupsOfAcademicYear(academicYear));
            model.addAttribute("groupId", groupId);
            return "attendance/add";
        }
        AttendanceSession saved = attendanceSessionsService.addSession(attendanceSession);
        long students = attendanceSessionsService.countByStatus(saved, AttendanceStatus.PENDING);
        redirectAttributes.addFlashAttribute("message",
                "Sesión creada con " + students + " alumnos.");
        return "redirect:/attendance/list";
    }

    @GetMapping("/attendance/edit/{id}")
    public String edit(@PathVariable Long id, HttpSession session, Principal principal,
            Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        AttendanceSession attendanceSession = getSessionOfCourse(id, academicYear);
        model.addAttribute("attendanceSession", attendanceSession);
        model.addAttribute("groupsList", classGroupsService.getGroupsOfAcademicYear(academicYear));
        model.addAttribute("groupId", attendanceSession.getGroup().getId());
        return "attendance/edit";
    }

    @PostMapping("/attendance/edit/{id}")
    public String edit(@PathVariable Long id,
            @ModelAttribute("attendanceSession") AttendanceSession attendanceSession,
            BindingResult result, @RequestParam(required = false) Long groupId,
            HttpSession session, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        getSessionOfCourse(id, academicYear);
        attendanceSession.setId(id);
        attendanceSession.setAcademicYear(academicYear);
        attendanceSession.setGroup(getGroupOfCourse(groupId, academicYear));
        attendanceSessionFormValidator.validate(attendanceSession, result);
        if (result.hasErrors()) {
            addExistingSession(attendanceSession, result, model);
            model.addAttribute("groupsList", classGroupsService.getGroupsOfAcademicYear(academicYear));
            model.addAttribute("groupId", groupId);
            return "attendance/edit";
        }
        if (!attendanceSessionsService.updateSession(id, attendanceSession)) {
            redirectAttributes.addFlashAttribute("error",
                    "Otra persona ha modificado esta sesión mientras la editabas. Revisa los datos actuales y vuelve a guardar.");
            return "redirect:/attendance/edit/" + id;
        }
        redirectAttributes.addFlashAttribute("message", "Sesión actualizada correctamente.");
        return "redirect:/attendance/list";
    }

    @GetMapping("/attendance/delete/{id}")
    public String delete(@PathVariable Long id, HttpSession session, Principal principal,
            Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        AttendanceSession attendanceSession = getSessionOfCourse(id, academicYear);
        model.addAttribute("attendanceSession", attendanceSession);
        model.addAttribute("registered",
                attendanceSessionsService.hasRegisteredAttendance(attendanceSession));
        return "attendance/delete";
    }

    @PostMapping("/attendance/delete/{id}")
    public String delete(@PathVariable Long id, HttpSession session, Principal principal,
            RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        AttendanceSession attendanceSession = getSessionOfCourse(id, academicYear);
        if (!attendanceSessionsService.deleteSession(attendanceSession)) {
            redirectAttributes.addFlashAttribute("error",
                    "No se puede eliminar una sesión que ya tiene asistencia registrada.");
        } else {
            redirectAttributes.addFlashAttribute("message", "Sesión eliminada.");
        }
        return "redirect:/attendance/list";
    }

    @GetMapping("/attendance/take/{id}")
    public String take(@PathVariable Long id, HttpSession session, Principal principal,
            Model model, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        AttendanceSession attendanceSession = getSessionOfCourse(id, academicYear);
        List<AttendanceRecord> records = attendanceSessionsService.getRecords(attendanceSession);
        AttendanceForm attendanceForm = new AttendanceForm();
        attendanceForm.setVersion(attendanceSession.getVersion());
        for (AttendanceRecord record : records) {
            attendanceForm.getStatuses().put(record.getId(), record.getStatus());
        }
        model.addAttribute("attendanceSession", attendanceSession);
        model.addAttribute("recordsList", records);
        model.addAttribute("attendanceForm", attendanceForm);
        model.addAttribute("statuses", AttendanceStatus.values());
        return "attendance/take";
    }

    @PostMapping("/attendance/take/{id}")
    public String take(@PathVariable Long id,
            @ModelAttribute("attendanceForm") AttendanceForm attendanceForm, BindingResult result,
            HttpSession session, Principal principal, RedirectAttributes redirectAttributes) {
        User user = courseAccessService.getCurrentUser(principal);
        AcademicYear academicYear = courseAccessService.getActiveCourse(session, user);
        if (academicYear == null) {
            redirectAttributes.addFlashAttribute("error",
                    "Selecciona primero una asignatura y un curso.");
            return "redirect:/subject/list";
        }
        AttendanceSession attendanceSession = getSessionOfCourse(id, academicYear);
        // Un estado que no existe no se puede convertir y llega como error de enlace
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("error",
                    "La lista enviada no corresponde a esta sesión.");
            return "redirect:/attendance/take/" + id;
        }
        String error = attendanceSessionsService.saveAttendance(attendanceSession, attendanceForm);
        if (error != null) {
            redirectAttributes.addFlashAttribute("error", error);
            return "redirect:/attendance/take/" + id;
        }
        redirectAttributes.addFlashAttribute("message", "Asistencia guardada.");
        return "redirect:/attendance/take/" + id;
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

    private AttendanceSession getSessionOfCourse(Long id, AcademicYear academicYear) {
        AttendanceSession attendanceSession = attendanceSessionsService.getSession(id);
        if (attendanceSession == null
                || !attendanceSession.getAcademicYear().getId().equals(academicYear.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return attendanceSession;
    }

    private void addExistingSession(AttendanceSession attendanceSession, BindingResult result,
            Model model) {
        FieldError error = result.getFieldError("startTime");
        if (error != null && "Error.attendance.duplicate".equals(error.getCode())
                && attendanceSession.getGroup() != null) {
            AttendanceSession existing = attendanceSessionsService.getSessionAt(
                    attendanceSession.getGroup(), attendanceSession.getDate(),
                    attendanceSession.getStartTime());
            if (existing != null) {
                model.addAttribute("existingSessionId", existing.getId());
            }
        }
    }

}
