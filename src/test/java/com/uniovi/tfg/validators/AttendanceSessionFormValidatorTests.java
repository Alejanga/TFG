package com.uniovi.tfg.validators;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BeanPropertyBindingResult;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.AttendanceSession;
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.entities.GroupType;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.services.AcademicYearsService;
import com.uniovi.tfg.services.AttendanceSessionsService;
import com.uniovi.tfg.services.ClassGroupsService;
import com.uniovi.tfg.services.SubjectsService;

@SpringBootTest
@Transactional
class AttendanceSessionFormValidatorTests {

    @Autowired
    private AttendanceSessionFormValidator attendanceSessionFormValidator;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private AcademicYearsService academicYearsService;

    @Autowired
    private ClassGroupsService classGroupsService;

    @Autowired
    private AttendanceSessionsService attendanceSessionsService;

    private AcademicYear course;
    private ClassGroup group;

    // Se comprueban las reglas del formulario de sesiones de asistencia

    @BeforeEach
    void createCourse() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-22", "Sesiones", null));
        course = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
        group = classGroupsService.addGroup(new ClassGroup(course, "PL-01", "Prácticas 1",
                GroupType.PRACTICE));
    }

    @Test
    void validSessionHasNoErrors() {
        BeanPropertyBindingResult result = validate(validSession());

        assertFalse(result.hasErrors());
    }

    @Test
    void dateOutsideTheCoursePeriodIsRejected() {
        AttendanceSession session = validSession();
        session.setDate(LocalDate.of(2026, 8, 1));
        BeanPropertyBindingResult result = validate(session);

        assertTrue(result.hasFieldErrors("date"));
    }

    @Test
    void repeatedSessionInTheSameGroupDateAndTimeIsRejected() {
        attendanceSessionsService.addSession(validSession());
        BeanPropertyBindingResult result = validate(validSession());

        assertTrue(result.hasFieldErrors("startTime"));
    }

    @Test
    void descriptionWithMoreThanFiveHundredCharactersIsRejected() {
        AttendanceSession session = validSession();
        session.setDescription("a".repeat(501));
        BeanPropertyBindingResult result = validate(session);

        assertTrue(result.hasFieldErrors("description"));
    }

    @Test
    void sessionWithoutGroupDateOrTimeIsRejected() {
        AttendanceSession session = validSession();
        session.setGroup(null);
        session.setDate(null);
        session.setStartTime(null);
        BeanPropertyBindingResult result = validate(session);

        assertTrue(result.hasFieldErrors("group"));
        assertTrue(result.hasFieldErrors("date"));
        assertTrue(result.hasFieldErrors("startTime"));
    }

    private AttendanceSession validSession() {
        return new AttendanceSession(course, group, LocalDate.of(2026, 10, 5),
                LocalTime.of(10, 0), "Tema 1");
    }

    private BeanPropertyBindingResult validate(AttendanceSession session) {
        BeanPropertyBindingResult result = new BeanPropertyBindingResult(session,
                "attendanceSession");
        attendanceSessionFormValidator.validate(session, result);
        return result;
    }

}
