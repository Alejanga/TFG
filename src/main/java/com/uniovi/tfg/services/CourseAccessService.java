package com.uniovi.tfg.services;

import java.security.Principal;

import org.springframework.stereotype.Service;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.repositories.TeacherAssignmentsRepository;

@Service
public class CourseAccessService {

    private final UsersService usersService;
    private final TeacherAssignmentsRepository teacherAssignmentsRepository;

    public CourseAccessService(UsersService usersService,
            TeacherAssignmentsRepository teacherAssignmentsRepository) {
        this.usersService = usersService;
        this.teacherAssignmentsRepository = teacherAssignmentsRepository;
    }

    public User getCurrentUser(Principal principal) {
        if (principal == null) {
            return null;
        }
        return usersService.getUserByUsername(principal.getName());
    }

    public boolean isAdmin(User user) {
        return user != null && user.isActive() && RolesService.ADMIN.equals(user.getRole());
    }

    public boolean canAccessCourse(User user, AcademicYear academicYear) {
        if (user == null || academicYear == null || !user.isActive()) {
            return false;
        }
        if (isAdmin(user)) {
            return true;
        }
        // Se consulta la base de datos en cada petición para que una asignación retirada deje de valer
        return teacherAssignmentsRepository.existsByProfessorAndAcademicYear(user, academicYear);
    }

    public boolean canAccessSubject(User user, Subject subject) {
        if (user == null || subject == null || !user.isActive()) {
            return false;
        }
        if (isAdmin(user)) {
            return true;
        }
        return !teacherAssignmentsRepository
                .findAcademicYearsOfProfessorAndSubject(user, subject).isEmpty();
    }

}
