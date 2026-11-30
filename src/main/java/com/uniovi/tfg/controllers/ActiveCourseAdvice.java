package com.uniovi.tfg.controllers;

import java.security.Principal;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.services.CourseAccessService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@ControllerAdvice
public class ActiveCourseAdvice {

    private final CourseAccessService courseAccessService;

    public ActiveCourseAdvice(CourseAccessService courseAccessService) {
        this.courseAccessService = courseAccessService;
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
