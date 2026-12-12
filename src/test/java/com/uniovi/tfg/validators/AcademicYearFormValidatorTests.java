package com.uniovi.tfg.validators;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BeanPropertyBindingResult;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.AttendanceSession;
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.GroupType;
import com.uniovi.tfg.entities.Student;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.repositories.EnrollmentsRepository;
import com.uniovi.tfg.repositories.StudentsRepository;
import com.uniovi.tfg.services.AcademicYearsService;
import com.uniovi.tfg.services.ActivitiesService;
import com.uniovi.tfg.services.AttendanceSessionsService;
import com.uniovi.tfg.services.ClassGroupsService;
import com.uniovi.tfg.services.SubjectsService;

@SpringBootTest
@Transactional
class AcademicYearFormValidatorTests {

    @Autowired
    private AcademicYearFormValidator academicYearFormValidator;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private AcademicYearsService academicYearsService;

    @Autowired
    private ClassGroupsService classGroupsService;

    @Autowired
    private AttendanceSessionsService attendanceSessionsService;

    @Autowired
    private ActivitiesService activitiesService;

    @Autowired
    private StudentsRepository studentsRepository;

    @Autowired
    private EnrollmentsRepository enrollmentsRepository;

    private Subject subject;

    // Se comprueban los años y las fechas de un curso académico

    @BeforeEach
    void createSubject() {
        subject = subjectsService.addSubject(new Subject("PRUEBA-03", "Cursos", null));
    }

    @Test
    void validCourseHasNoErrors() {
        BeanPropertyBindingResult result = validate(validCourse());

        assertFalse(result.hasErrors());
    }

    @Test
    void nonConsecutiveYearsAreRejected() {
        AcademicYear course = validCourse();
        course.setEndYear(2028);
        BeanPropertyBindingResult result = validate(course);

        assertTrue(result.hasFieldErrors("endYear"));
    }

    @Test
    void yearWithThreeDigitsIsRejected() {
        AcademicYear course = validCourse();
        course.setStartYear(999);
        course.setEndYear(1000);
        BeanPropertyBindingResult result = validate(course);

        assertTrue(result.hasFieldErrors("startYear"));
    }

    @Test
    void endDateBeforeStartDateIsRejected() {
        AcademicYear course = validCourse();
        course.setStartDate(LocalDate.of(2027, 1, 10));
        course.setEndDate(LocalDate.of(2026, 12, 10));
        BeanPropertyBindingResult result = validate(course);

        assertTrue(result.hasFieldErrors("endDate"));
    }

    @Test
    void startDateOutsideTheYearsIsRejected() {
        AcademicYear course = validCourse();
        course.setStartDate(LocalDate.of(2025, 9, 7));
        BeanPropertyBindingResult result = validate(course);

        assertTrue(result.hasFieldErrors("startDate"));
    }

    @Test
    void repeatedYearsInTheSameSubjectAreRejected() {
        academicYearsService.addAcademicYear(validCourse());
        BeanPropertyBindingResult result = validate(validCourse());

        assertTrue(result.hasFieldErrors("startYear"));
    }

    @Test
    void savedCourseIsNotADuplicateOfItself() {
        AcademicYear saved = academicYearsService.addAcademicYear(validCourse());
        BeanPropertyBindingResult result = validate(saved);

        assertFalse(result.hasErrors());
    }

    @Test
    void changingYearsOfCourseWithEnrollmentsIsRejected() {
        AcademicYear saved = academicYearsService.addAcademicYear(validCourse());
        enrollStudent(saved, "UO270001", "DNI9001", "Lucía", "García Fernández");
        AcademicYear form = copyOf(saved);
        form.setStartYear(2027);
        form.setEndYear(2028);
        form.setStartDate(LocalDate.of(2027, 9, 6));
        form.setEndDate(LocalDate.of(2028, 7, 7));
        BeanPropertyBindingResult result = validate(form);

        assertTrue(result.hasFieldErrors("startYear"));
    }

    @Test
    void changingYearsOfCourseWithoutEnrollmentsIsAllowed() {
        AcademicYear saved = academicYearsService.addAcademicYear(validCourse());
        AcademicYear form = copyOf(saved);
        form.setStartYear(2027);
        form.setEndYear(2028);
        form.setStartDate(LocalDate.of(2027, 9, 6));
        form.setEndDate(LocalDate.of(2028, 7, 7));
        BeanPropertyBindingResult result = validate(form);

        assertFalse(result.hasErrors());
    }

    @Test
    void movingDatesLeavingASessionOutsideIsRejected() {
        AcademicYear saved = academicYearsService.addAcademicYear(validCourse());
        ClassGroup group = classGroupsService.addGroup(new ClassGroup(saved, "PL-01",
                "Prácticas 1", GroupType.PRACTICE));
        attendanceSessionsService.addSession(new AttendanceSession(saved, group,
                LocalDate.of(2026, 10, 5), LocalTime.of(10, 0), null));
        AcademicYear form = copyOf(saved);
        form.setStartDate(LocalDate.of(2026, 11, 1));
        BeanPropertyBindingResult result = validate(form);

        assertTrue(result.hasFieldErrors("startDate"));
    }

    @Test
    void movingDatesLeavingAnActivityOutsideIsRejected() {
        AcademicYear saved = academicYearsService.addAcademicYear(validCourse());
        Activity activity = new Activity(saved, "Examen final", ExamCall.ORDINARY,
                new BigDecimal("10"));
        activity.setDate(LocalDate.of(2026, 10, 5));
        activitiesService.addActivity(activity, saved);
        AcademicYear form = copyOf(saved);
        form.setStartDate(LocalDate.of(2026, 11, 1));
        BeanPropertyBindingResult result = validate(form);

        assertEquals("Error.course.date.activities",
                result.getFieldError("startDate").getCode());
    }

    private AcademicYear copyOf(AcademicYear course) {
        AcademicYear copy = new AcademicYear(course.getSubject(), course.getStartYear(),
                course.getEndYear(), course.getStartDate(), course.getEndDate());
        copy.setId(course.getId());
        copy.setVersion(course.getVersion());
        return copy;
    }

    private void enrollStudent(AcademicYear course, String uo, String dni, String name,
            String lastName) {
        Student student = studentsRepository.save(new Student(uo, dni, name, lastName,
                uo + "@uniovi.es"));
        enrollmentsRepository.save(new Enrollment(student, course));
    }

    private AcademicYear validCourse() {
        return new AcademicYear(subject, 2026, 2027, LocalDate.of(2026, 9, 7),
                LocalDate.of(2027, 7, 9));
    }

    private BeanPropertyBindingResult validate(AcademicYear course) {
        BeanPropertyBindingResult result = new BeanPropertyBindingResult(course, "academicYear");
        academicYearFormValidator.validate(course, result);
        return result;
    }

}
