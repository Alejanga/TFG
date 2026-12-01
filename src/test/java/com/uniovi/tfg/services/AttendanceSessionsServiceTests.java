package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.AttendanceRecord;
import com.uniovi.tfg.entities.AttendanceSession;
import com.uniovi.tfg.entities.AttendanceStatus;
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.GroupType;
import com.uniovi.tfg.entities.Student;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.forms.AttendanceForm;
import com.uniovi.tfg.repositories.EnrollmentsRepository;
import com.uniovi.tfg.repositories.StudentsRepository;

@SpringBootTest
@Transactional
class AttendanceSessionsServiceTests {

    @Autowired
    private AttendanceSessionsService attendanceSessionsService;

    @Autowired
    private ClassGroupsService classGroupsService;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private AcademicYearsService academicYearsService;

    @Autowired
    private StudentsRepository studentsRepository;

    @Autowired
    private EnrollmentsRepository enrollmentsRepository;

    private AcademicYear course;
    private ClassGroup groupPl01;
    private ClassGroup groupPl02;
    private Enrollment enrollmentPl02;
    private final List<Enrollment> enrollmentsPl01 = new ArrayList<>();

    // Se prueban las sesiones de asistencia y sus registros

    @BeforeEach
    void createData() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-21", "Asistencia", null));
        course = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
        groupPl01 = classGroupsService.addGroup(new ClassGroup(course, "PL-01", "Prácticas 1",
                GroupType.PRACTICE));
        groupPl02 = classGroupsService.addGroup(new ClassGroup(course, "PL-02", "Prácticas 2",
                GroupType.PRACTICE));
        enrollmentsPl01.add(createEnrollment("UO270001", "DNI9001", "Lucía", "García Fernández",
                groupPl01));
        enrollmentsPl01.add(createEnrollment("UO270002", "DNI9002", "Marta", "Pérez Alonso",
                groupPl01));
        enrollmentsPl01.add(createEnrollment("UO270003", "DNI9003", "Pablo", "Suárez Menéndez",
                groupPl01));
        enrollmentPl02 = createEnrollment("UO270004", "DNI9004", "Carmen", "Álvarez Ruiz",
                groupPl02);
    }

    @Test
    void addSessionCreatesPendingRecordsForTheGroup() {
        AttendanceSession session = createSession(groupPl01, LocalDate.of(2026, 10, 5),
                LocalTime.of(10, 0));

        List<AttendanceRecord> records = attendanceSessionsService.getRecords(session);

        assertEquals(3, records.size());
        assertEquals(3L, attendanceSessionsService.countByStatus(session, AttendanceStatus.PENDING));
        for (AttendanceRecord record : records) {
            assertTrue(record.getEnrollment().getGroups().contains(groupPl01));
        }
    }

    @Test
    void studentEnrolledAfterwardsIsNotInTheSession() {
        AttendanceSession session = createSession(groupPl01, LocalDate.of(2026, 10, 5),
                LocalTime.of(10, 0));

        createEnrollment("UO270005", "DNI9005", "Diego", "Fernández Gil", groupPl01);

        assertEquals(3, attendanceSessionsService.getRecords(session).size());
    }

    @Test
    void saveAttendanceStoresTheSentStatuses() {
        AttendanceSession session = createSession(groupPl01, LocalDate.of(2026, 10, 5),
                LocalTime.of(10, 0));
        List<AttendanceRecord> records = attendanceSessionsService.getRecords(session);
        AttendanceForm form = new AttendanceForm();
        form.setVersion(session.getVersion());
        form.getStatuses().put(records.get(0).getId(), AttendanceStatus.PRESENT);
        form.getStatuses().put(records.get(1).getId(), AttendanceStatus.ABSENT);

        assertNull(attendanceSessionsService.saveAttendance(session, form));

        assertEquals(1L, attendanceSessionsService.countByStatus(session, AttendanceStatus.PRESENT));
        assertEquals(1L, attendanceSessionsService.countByStatus(session, AttendanceStatus.ABSENT));
    }

    @Test
    void recordsNotSentKeepTheirStatus() {
        AttendanceSession session = createSession(groupPl01, LocalDate.of(2026, 10, 5),
                LocalTime.of(10, 0));
        List<AttendanceRecord> records = attendanceSessionsService.getRecords(session);
        AttendanceForm form = new AttendanceForm();
        form.setVersion(session.getVersion());
        form.getStatuses().put(records.get(0).getId(), AttendanceStatus.PRESENT);

        attendanceSessionsService.saveAttendance(session, form);

        assertEquals(2L, attendanceSessionsService.countByStatus(session, AttendanceStatus.PENDING));
    }

    @Test
    void saveAttendanceWithAnotherVersionReturnsConcurrentChangeMessage() {
        AttendanceSession session = createSession(groupPl01, LocalDate.of(2026, 10, 5),
                LocalTime.of(10, 0));
        List<AttendanceRecord> records = attendanceSessionsService.getRecords(session);
        AttendanceForm form = new AttendanceForm();
        form.setVersion(session.getVersion() + 1);
        form.getStatuses().put(records.get(0).getId(), AttendanceStatus.PRESENT);

        String error = attendanceSessionsService.saveAttendance(session, form);

        assertEquals("Otra persona ha cambiado la asistencia de esta sesión mientras la editabas. "
                + "Revisa los datos actuales y vuelve a guardar.", error);
        assertEquals(3L, attendanceSessionsService.countByStatus(session, AttendanceStatus.PENDING));
    }

    @Test
    void recordFromAnotherSessionIsRejected() {
        AttendanceSession first = createSession(groupPl01, LocalDate.of(2026, 10, 5),
                LocalTime.of(10, 0));
        AttendanceSession second = createSession(groupPl01, LocalDate.of(2026, 10, 5),
                LocalTime.of(12, 0));
        AttendanceRecord recordOfSecond = attendanceSessionsService.getRecords(second).get(0);
        AttendanceForm form = new AttendanceForm();
        form.setVersion(first.getVersion());
        form.getStatuses().put(recordOfSecond.getId(), AttendanceStatus.PRESENT);

        String error = attendanceSessionsService.saveAttendance(first, form);

        assertEquals("La lista enviada no corresponde a esta sesión.", error);
        assertEquals(3L, attendanceSessionsService.countByStatus(first, AttendanceStatus.PENDING));
    }

    @Test
    void updateSessionChangingGroupRebuildsTheList() {
        AttendanceSession session = createSession(groupPl01, LocalDate.of(2026, 10, 5),
                LocalTime.of(10, 0));
        AttendanceSession form = new AttendanceSession(course, groupPl02, session.getDate(),
                session.getStartTime(), null);
        form.setVersion(session.getVersion());

        assertTrue(attendanceSessionsService.updateSession(session.getId(), form));

        List<AttendanceRecord> records = attendanceSessionsService.getRecords(session);
        assertEquals(1, records.size());
        assertEquals(enrollmentPl02, records.get(0).getEnrollment());
    }

    @Test
    void countByStatusCountsSavedStatuses() {
        AttendanceSession session = createSession(groupPl01, LocalDate.of(2026, 10, 5),
                LocalTime.of(10, 0));
        List<AttendanceRecord> records = attendanceSessionsService.getRecords(session);
        AttendanceForm form = new AttendanceForm();
        form.setVersion(session.getVersion());
        form.getStatuses().put(records.get(0).getId(), AttendanceStatus.PRESENT);
        form.getStatuses().put(records.get(1).getId(), AttendanceStatus.ABSENT);
        attendanceSessionsService.saveAttendance(session, form);

        assertEquals(1L, attendanceSessionsService.countByStatus(session, AttendanceStatus.PRESENT));
        assertEquals(1L, attendanceSessionsService.countByStatus(session, AttendanceStatus.ABSENT));
        assertEquals(1L, attendanceSessionsService.countByStatus(session, AttendanceStatus.PENDING));
    }

    @Test
    void groupWithEnrollmentsCannotBeDeleted() {
        assertFalse(classGroupsService.deleteGroup(groupPl01));
        assertNotNull(classGroupsService.getGroup(groupPl01.getId()));
    }

    @Test
    void emptyGroupCanBeDeleted() {
        ClassGroup empty = classGroupsService.addGroup(new ClassGroup(course, "TG-01", "Tutorías 1",
                GroupType.OTHER));

        assertTrue(classGroupsService.deleteGroup(empty));
        assertNull(classGroupsService.getGroup(empty.getId()));
    }

    private AttendanceSession createSession(ClassGroup group, LocalDate date, LocalTime startTime) {
        return attendanceSessionsService.addSession(
                new AttendanceSession(course, group, date, startTime, "Tema 1"));
    }

    private Enrollment createEnrollment(String uo, String dni, String name, String lastName,
            ClassGroup group) {
        Student student = studentsRepository.save(new Student(uo, dni, name, lastName,
                uo.toLowerCase(Locale.ROOT) + "@uniovi.es"));
        Enrollment enrollment = new Enrollment(student, course);
        enrollment.getGroups().add(group);
        return enrollmentsRepository.save(enrollment);
    }

}
