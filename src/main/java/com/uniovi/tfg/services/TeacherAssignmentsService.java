package com.uniovi.tfg.services;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.TeacherAssignment;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.repositories.TeacherAssignmentsRepository;
import com.uniovi.tfg.repositories.UsersRepository;

@Service
public class TeacherAssignmentsService {

    private final TeacherAssignmentsRepository teacherAssignmentsRepository;
    private final UsersRepository usersRepository;

    public TeacherAssignmentsService(TeacherAssignmentsRepository teacherAssignmentsRepository,
            UsersRepository usersRepository) {
        this.teacherAssignmentsRepository = teacherAssignmentsRepository;
        this.usersRepository = usersRepository;
    }

    public TeacherAssignment getAssignment(Long id) {
        return teacherAssignmentsRepository.findById(id).orElse(null);
    }

    public List<TeacherAssignment> getAssignmentsOfAcademicYear(AcademicYear academicYear) {
        return teacherAssignmentsRepository.findByAcademicYear(academicYear);
    }

    public List<User> getAvailableProfessors(AcademicYear academicYear) {
        return usersRepository.findAvailableProfessors(RolesService.PROFESSOR, academicYear);
    }

    @Transactional
    public boolean assignProfessor(User professor, AcademicYear academicYear) {
        if (professor == null || academicYear == null) {
            return false;
        }
        if (!RolesService.PROFESSOR.equals(professor.getRole()) || !professor.isActive()) {
            return false;
        }
        if (teacherAssignmentsRepository.existsByProfessorAndAcademicYear(professor, academicYear)) {
            return false;
        }
        teacherAssignmentsRepository.save(new TeacherAssignment(professor, academicYear));
        return true;
    }

    @Transactional
    public void removeAssignment(TeacherAssignment assignment) {
        // Los datos del curso no dependen de la asignación
        teacherAssignmentsRepository.delete(assignment);
    }

}
