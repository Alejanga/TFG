package com.uniovi.tfg.controllers;

import java.security.Principal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.services.CourseAccessService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@ControllerAdvice
public class ActiveCourseAdvice {

    private final CourseAccessService courseAccessService;
    private final boolean attendanceEnabled;

    public ActiveCourseAdvice(CourseAccessService courseAccessService,
            @Value("${app.attendance.enabled:false}") boolean attendanceEnabled) {
        this.courseAccessService = courseAccessService;
        this.attendanceEnabled = attendanceEnabled;
    }

    @ModelAttribute("attendanceEnabled")
    public boolean attendanceEnabled() {
        return attendanceEnabled;
    }

    @ModelAttribute("currentPath")
    public String currentPath(HttpServletRequest request) {
        String path = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && path.startsWith(contextPath)) {
            path = path.substring(contextPath.length());
        }
        return path;
    }

    @ModelAttribute("activeCourse")
    public AcademicYear activeCourse(HttpServletRequest request, Principal principal) {
        if (principal == null) {
            return null;
        }
        // No se crea sesión en el login ni en las páginas públicas
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        return courseAccessService.getActiveCourse(session,
                courseAccessService.getCurrentUser(principal));
    }

}
