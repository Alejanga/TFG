package com.uniovi.tfg.services;

import java.security.Principal;

import org.springframework.stereotype.Service;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.repositories.AcademicYearsRepository;
import com.uniovi.tfg.repositories.TeacherAssignmentsRepository;

import jakarta.servlet.http.HttpSession;

@Service
public class CourseAccessService {

    private static final String ACTIVE_COURSE = "activeCourseId";

    private final UsersService usersService;
    private final TeacherAssignmentsRepository teacherAssignmentsRepository;
    private final AcademicYearsRepository academicYearsRepository;

    public CourseAccessService(UsersService usersService,
            TeacherAssignmentsRepository teacherAssignmentsRepository,
            AcademicYearsRepository academicYearsRepository) {
        this.usersService = usersService;
        this.teacherAssignmentsRepository = teacherAssignmentsRepository;
        this.academicYearsRepository = academicYearsRepository;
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

    // Un profesor de la asignatura puede ver y descargar los materiales de todos sus cursos, pero solo cambia los de los cursos que tiene asignados
    public boolean canViewMaterials(User user, AcademicYear academicYear) {
        if (user == null || academicYear == null || !user.isActive()) {
            return false;
        }
        return canAccessCourse(user, academicYear)
                || canAccessSubject(user, academicYear.getSubject());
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

    public void setActiveCourse(HttpSession session, AcademicYear academicYear) {
        session.setAttribute(ACTIVE_COURSE, academicYear.getId());
    }

    public AcademicYear getActiveCourse(HttpSession session, User user) {
        if (session == null) {
            return null;
        }
        Long id = (Long) session.getAttribute(ACTIVE_COURSE);
        if (id == null) {
            return null;
        }
        AcademicYear academicYear = academicYearsRepository.findById(id).orElse(null);
        // El acceso se comprueba en cada petición, no solo al elegir el curso
        if (academicYear == null || !canAccessCourse(user, academicYear)) {
            session.removeAttribute(ACTIVE_COURSE);
            return null;
        }
        return academicYear;
    }

}
