package com.uniovi.tfg.services;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.entities.GroupType;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;

import jakarta.annotation.PostConstruct;

@Service
public class InsertDataSampleService {

    @Value("${app.sample-data}")
    private boolean sampleData;

    private final UsersService usersService;
    private final SubjectsService subjectsService;
    private final AcademicYearsService academicYearsService;
    private final ClassGroupsService classGroupsService;
    private final TeacherAssignmentsService teacherAssignmentsService;

    public InsertDataSampleService(UsersService usersService, SubjectsService subjectsService,
            AcademicYearsService academicYearsService, ClassGroupsService classGroupsService,
            TeacherAssignmentsService teacherAssignmentsService) {
        this.usersService = usersService;
        this.subjectsService = subjectsService;
        this.academicYearsService = academicYearsService;
        this.classGroupsService = classGroupsService;
        this.teacherAssignmentsService = teacherAssignmentsService;
    }

    @PostConstruct
    public void insertSampleData() {
        if (!sampleData) {
            return;
        }
        if (usersService.getUserByUsername("mgarcia") == null) {
            addProfessor("mgarcia", "Manuel", "García López", true);
            addProfessor("jlopez", "Julia", "López Fernández", true);
            addProfessor("afernandez", "Alberto", "Fernández Suárez", true);
            addProfessor("pruiz", "Patricia", "Ruiz Menéndez", false);
        }
        insertAcademicData();
    }

    private void insertAcademicData() {
        if (subjectsService.getSubjectByCode("GIISOF01-3-001") != null) {
            return;
        }
        Subject sdi = subjectsService.addSubject(new Subject("GIISOF01-3-001",
                "Sistemas Distribuidos e Internet", "Asignatura de ejemplo de tercer curso."));
        AcademicYear sdi2025 = addAcademicYear(sdi, 2025, 2026,
                LocalDate.of(2025, 9, 8), LocalDate.of(2026, 7, 10));
        AcademicYear sdi2026 = addAcademicYear(sdi, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9));
        addGroup(sdi2025, "T-01", "Teoría 1", GroupType.THEORY);
        addGroup(sdi2025, "PL-01", "Prácticas de laboratorio 1", GroupType.PRACTICE);
        addGroup(sdi2025, "PL-02", "Prácticas de laboratorio 2", GroupType.PRACTICE);
        addGroup(sdi2025, "TG-01", "Tutoría grupal 1", GroupType.OTHER);
        addGroup(sdi2026, "T-01", "Teoría 1", GroupType.THEORY);
        addGroup(sdi2026, "PL-01", "Prácticas de laboratorio 1", GroupType.PRACTICE);
        addGroup(sdi2026, "PL-02", "Prácticas de laboratorio 2", GroupType.PRACTICE);
        addGroup(sdi2026, "TG-01", "Tutoría grupal 1", GroupType.OTHER);

        Subject databases = subjectsService.addSubject(new Subject("GIISOF01-2-004",
                "Bases de Datos", null));
        AcademicYear databases2026 = addAcademicYear(databases, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9));
        addGroup(databases2026, "T-01", "Teoría 1", GroupType.THEORY);
        addGroup(databases2026, "PA-01", "Prácticas de aula 1", GroupType.PRACTICE);
        addGroup(databases2026, "PL-01", "Prácticas de laboratorio 1", GroupType.PRACTICE);

        User mgarcia = usersService.getUserByUsername("mgarcia");
        User jlopez = usersService.getUserByUsername("jlopez");
        teacherAssignmentsService.assignProfessor(mgarcia, sdi2025);
        teacherAssignmentsService.assignProfessor(mgarcia, sdi2026);
        teacherAssignmentsService.assignProfessor(mgarcia, databases2026);
        teacherAssignmentsService.assignProfessor(jlopez, sdi2026);
    }

    private void addProfessor(String username, String name, String lastName, boolean active) {
        User user = new User(username, name, lastName, username + "@uniovi.es");
        user.setPassword("ClaveProfesor2026");
        user.setRole(RolesService.PROFESSOR);
        user.setActive(active);
        usersService.addUser(user);
    }

    private AcademicYear addAcademicYear(Subject subject, int startYear, int endYear,
            LocalDate startDate, LocalDate endDate) {
        return academicYearsService.addAcademicYear(new AcademicYear(subject, startYear, endYear,
                startDate, endDate));
    }

    private void addGroup(AcademicYear academicYear, String code, String name, GroupType type) {
        classGroupsService.addGroup(new ClassGroup(academicYear, code, name, type));
    }

}
