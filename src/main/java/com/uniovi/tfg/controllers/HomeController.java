package com.uniovi.tfg.controllers;

import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.services.AcademicYearsService;
import com.uniovi.tfg.services.CourseAccessService;

@Controller
public class HomeController {

    private final AcademicYearsService academicYearsService;
    private final CourseAccessService courseAccessService;

    public HomeController(AcademicYearsService academicYearsService,
            CourseAccessService courseAccessService) {
        this.academicYearsService = academicYearsService;
        this.courseAccessService = courseAccessService;
    }

    @GetMapping("/")
    public String index() {
        return "redirect:/home";
    }

    @GetMapping("/home")
    public String home(Principal principal, Model model) {
        if (principal != null) {
            User user = courseAccessService.getCurrentUser(principal);
            model.addAttribute("currentCoursesList",
                    academicYearsService.getCurrentAcademicYears(user));
        }
        return "home";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

}
