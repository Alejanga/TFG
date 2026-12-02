package com.uniovi.tfg.services;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.AttendanceRecord;
import com.uniovi.tfg.entities.AttendanceSession;
import com.uniovi.tfg.entities.AttendanceStatus;
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.GroupType;
import com.uniovi.tfg.entities.Student;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.repositories.AttendanceRecordsRepository;
import com.uniovi.tfg.repositories.EnrollmentsRepository;
import com.uniovi.tfg.repositories.StudentsRepository;

import jakarta.annotation.PostConstruct;

@Service
public class InsertDataSampleService {

    @Value("${app.sample-data}")
    private boolean sampleData;

    @Value("${app.attendance.enabled}")
    private boolean attendanceEnabled;

    private final UsersService usersService;
    private final SubjectsService subjectsService;
    private final AcademicYearsService academicYearsService;
    private final ClassGroupsService classGroupsService;
    private final TeacherAssignmentsService teacherAssignmentsService;
    private final StudentsRepository studentsRepository;
    private final EnrollmentsRepository enrollmentsRepository;
    private final AttendanceSessionsService attendanceSessionsService;
    private final AttendanceRecordsRepository attendanceRecordsRepository;

    public InsertDataSampleService(UsersService usersService, SubjectsService subjectsService,
            AcademicYearsService academicYearsService, ClassGroupsService classGroupsService,
            TeacherAssignmentsService teacherAssignmentsService, StudentsRepository studentsRepository,
            EnrollmentsRepository enrollmentsRepository, AttendanceSessionsService attendanceSessionsService,
            AttendanceRecordsRepository attendanceRecordsRepository) {
        this.usersService = usersService;
        this.subjectsService = subjectsService;
        this.academicYearsService = academicYearsService;
        this.classGroupsService = classGroupsService;
        this.teacherAssignmentsService = teacherAssignmentsService;
        this.studentsRepository = studentsRepository;
        this.enrollmentsRepository = enrollmentsRepository;
        this.attendanceSessionsService = attendanceSessionsService;
        this.attendanceRecordsRepository = attendanceRecordsRepository;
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
        insertStudentsData();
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

    private void insertStudentsData() {
        if (studentsRepository.findByUo("UO300001") != null) {
            return;
        }
        Subject sdi = subjectsService.getSubjectByCode("GIISOF01-3-001");
        AcademicYear sdi2026 = academicYearsService.getAcademicYearOfSubject(sdi, 2026);
        AcademicYear sdi2025 = academicYearsService.getAcademicYearOfSubject(sdi, 2025);
        Subject databases = subjectsService.getSubjectByCode("GIISOF01-2-004");
        AcademicYear databases2026 = academicYearsService.getAcademicYearOfSubject(databases, 2026);

        ClassGroup theory2026 = classGroupsService.getGroupByCode(sdi2026, "T-01");
        ClassGroup practice01of2026 = classGroupsService.getGroupByCode(sdi2026, "PL-01");
        ClassGroup practice02of2026 = classGroupsService.getGroupByCode(sdi2026, "PL-02");
        ClassGroup tutorial2026 = classGroupsService.getGroupByCode(sdi2026, "TG-01");
        ClassGroup theory2025 = classGroupsService.getGroupByCode(sdi2025, "T-01");
        ClassGroup practice01of2025 = classGroupsService.getGroupByCode(sdi2025, "PL-01");
        ClassGroup databaseTheory2026 = classGroupsService.getGroupByCode(databases2026, "T-01");
        ClassGroup databasePractice2026 = classGroupsService.getGroupByCode(databases2026, "PA-01");

        List<Student> students = new ArrayList<>();
        students.add(addStudent(1, "Lucía", "Álvarez Suárez"));
        students.add(addStudent(2, "Hugo", "Menéndez Castro"));
        students.add(addStudent(3, "Martina", "Rodríguez Vega"));
        students.add(addStudent(4, "Daniel", "Fernández Blanco"));
        students.add(addStudent(5, "Paula", "García Ordóñez"));
        students.add(addStudent(6, "Álvaro", "Núñez Peláez"));
        students.add(addStudent(7, "Sara", "Iglesias Cabrera"));
        students.add(addStudent(8, "Sergio", "Blanco Cueto"));
        students.add(addStudent(9, "Elena", "Martínez Rojo"));
        students.add(addStudent(10, "Iván", "Suárez Peña"));
        students.add(addStudent(11, "Carmen", "López Villa"));
        students.add(addStudent(12, "Mario", "Díaz Ferrero"));
        students.add(addStudent(13, "Nuria", "González Prado"));
        students.add(addStudent(14, "Diego", "Castro Lanza"));
        students.add(addStudent(15, "Ana", "Fernández Quevedo"));
        students.add(addStudent(16, "Pablo", "Ruiz Miranda"));

        int[] callsUsed = { 0, 1, 2, 1, 0, 2, 1, 0, 2, 1, 0, 2, 1, 0, 1, 2 };
        int[] enrollmentCounts = { 1, 2, 3, 1, 2, 3, 1, 2, 3, 1, 2, 3, 1, 2, 3, 1 };
        for (int i = 0; i < students.size(); i++) {
            int number = i + 1;
            boolean erasmus = number == 3 || number == 12;
            boolean differentiatedEvaluation = number == 7;
            if (number <= 8) {
                enroll(students.get(i), sdi2026, callsUsed[i], enrollmentCounts[i], erasmus,
                        differentiatedEvaluation, theory2026, practice01of2026, tutorial2026);
            } else {
                enroll(students.get(i), sdi2026, callsUsed[i], enrollmentCounts[i], erasmus,
                        differentiatedEvaluation, theory2026, practice02of2026);
            }
        }
        // Los alumnos 13 a 16 repitieron la asignatura y tienen matrícula del curso anterior
        for (int i = 12; i < 16; i++) {
            enroll(students.get(i), sdi2025, 1, 1, false, false, theory2025, practice01of2025);
        }
        for (int i = 0; i < 6; i++) {
            enroll(students.get(i), databases2026, 0, 1, false, false, databaseTheory2026,
                    databasePractice2026);
        }

        if (attendanceEnabled) {
            AttendanceSession practice1 = addSession(sdi2026, practice01of2026,
                    LocalDate.of(2026, 9, 16), LocalTime.of(10, 0), "Práctica 1");
            addSession(sdi2026, practice01of2026, LocalDate.of(2026, 9, 23), LocalTime.of(10, 0),
                    "Práctica 2");
            AttendanceSession presentation = addSession(sdi2026, theory2026,
                    LocalDate.of(2026, 9, 15), LocalTime.of(9, 0), "Presentación de la asignatura");
            AttendanceSession practice2025 = addSession(sdi2025, practice01of2025,
                    LocalDate.of(2025, 9, 17), LocalTime.of(10, 0), "Práctica 1");

            markAllPresent(practice1);
            markStatus(practice1, students.get(1), AttendanceStatus.ABSENT);
            markStatus(practice1, students.get(4), AttendanceStatus.ABSENT);

            markAllPresent(presentation);
            markStatus(presentation, students.get(9), AttendanceStatus.ABSENT);
            markStatus(presentation, students.get(15), AttendanceStatus.PENDING);

            markAllPresent(practice2025);
        }
    }

    private Student addStudent(int number, String name, String lastName) {
        String uo = String.format("UO3000%02d", number);
        String dni = String.format("DNI%04d", number);
        String email = uo.toLowerCase(Locale.ROOT) + "@uniovi.es";
        return studentsRepository.save(new Student(uo, dni, name, lastName, email));
    }

    private Enrollment enroll(Student student, AcademicYear academicYear, int callsUsed, int enrollmentCount,
            boolean erasmus, boolean differentiatedEvaluation, ClassGroup... groups) {
        Enrollment enrollment = new Enrollment(student, academicYear);
        enrollment.setCallsUsed(callsUsed);
        enrollment.setEnrollmentCount(enrollmentCount);
        enrollment.setErasmus(erasmus);
        enrollment.setDifferentiatedEvaluation(differentiatedEvaluation);
        for (ClassGroup group : groups) {
            enrollment.getGroups().add(group);
        }
        return enrollmentsRepository.save(enrollment);
    }

    private AttendanceSession addSession(AcademicYear academicYear, ClassGroup group, LocalDate date,
            LocalTime startTime, String description) {
        return attendanceSessionsService.addSession(
                new AttendanceSession(academicYear, group, date, startTime, description));
    }

    private void markAllPresent(AttendanceSession session) {
        for (AttendanceRecord record : attendanceRecordsRepository.findBySession(session)) {
            record.setStatus(AttendanceStatus.PRESENT);
            attendanceRecordsRepository.save(record);
        }
    }

    private void markStatus(AttendanceSession session, Student student, AttendanceStatus status) {
        for (AttendanceRecord record : attendanceRecordsRepository.findBySession(session)) {
            if (record.getEnrollment().getStudent().equals(student)) {
                record.setStatus(status);
                attendanceRecordsRepository.save(record);
                return;
            }
        }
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
