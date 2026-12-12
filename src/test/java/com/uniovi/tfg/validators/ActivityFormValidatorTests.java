package com.uniovi.tfg.validators;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BeanPropertyBindingResult;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.CriteriaScope;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.Grade;
import com.uniovi.tfg.entities.Student;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.forms.CriteriaForm;
import com.uniovi.tfg.forms.PartForm;
import com.uniovi.tfg.repositories.EnrollmentsRepository;
import com.uniovi.tfg.repositories.GradesRepository;
import com.uniovi.tfg.repositories.StudentsRepository;
import com.uniovi.tfg.services.AcademicYearsService;
import com.uniovi.tfg.services.ActivitiesService;
import com.uniovi.tfg.services.EvaluationCriteriaService;
import com.uniovi.tfg.services.SubjectsService;
import com.uniovi.tfg.services.UsersService;

@SpringBootTest
@Transactional
class ActivityFormValidatorTests {

    @Autowired
    private ActivityFormValidator activityFormValidator;

    @Autowired
    private ActivitiesService activitiesService;

    @Autowired
    private EvaluationCriteriaService evaluationCriteriaService;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private AcademicYearsService academicYearsService;

    @Autowired
    private UsersService usersService;

    @Autowired
    private StudentsRepository studentsRepository;

    @Autowired
    private EnrollmentsRepository enrollmentsRepository;

    @Autowired
    private GradesRepository gradesRepository;

    private AcademicYear course;

    // Se comprueban las reglas del formulario de actividades de evaluación

    @BeforeEach
    void createCourse() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-24", "Actividades",
                null));
        course = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
    }

    @Test
    void emptyNameIsRejected() {
        BeanPropertyBindingResult result = validate(
                createActivity("   ", ExamCall.ORDINARY, new BigDecimal("10")));

        assertTrue(result.hasFieldErrors("name"));
    }

    @Test
    void nameWithOneHundredFiftyOneCharactersIsRejected() {
        BeanPropertyBindingResult result = validate(createActivity("A".repeat(151),
                ExamCall.ORDINARY, new BigDecimal("10")));

        assertTrue(result.hasFieldErrors("name"));
    }

    @Test
    void nullExamCallIsRejected() {
        BeanPropertyBindingResult result = validate(
                createActivity("Examen final", null, new BigDecimal("10")));

        assertTrue(result.hasFieldErrors("examCall"));
    }

    @Test
    void scoreOfZeroIsRejected() {
        BeanPropertyBindingResult result = validate(
                createActivity("Examen final", ExamCall.ORDINARY, BigDecimal.ZERO));

        assertTrue(result.hasFieldErrors("maxScore"));
    }

    @Test
    void scoreOverOneThousandIsRejected() {
        BeanPropertyBindingResult result = validate(createActivity("Examen final",
                ExamCall.ORDINARY, new BigDecimal("1000.01")));

        assertTrue(result.hasFieldErrors("maxScore"));
    }

    @Test
    void scoreWithThreeDecimalsIsRejected() {
        BeanPropertyBindingResult result = validate(createActivity("Examen final",
                ExamCall.ORDINARY, new BigDecimal("7.125")));

        assertTrue(result.hasFieldErrors("maxScore"));
    }

    @Test
    void existingNameInSameCallInAnotherCaseIsRejected() {
        save("Examen final", ExamCall.ORDINARY);
        BeanPropertyBindingResult result = validate(
                createActivity(" examen final ", ExamCall.ORDINARY, new BigDecimal("10")));

        assertTrue(result.hasFieldErrors("name"));
    }

    @Test
    void sameNameInAnotherCallIsAccepted() {
        save("Examen final", ExamCall.ORDINARY);
        BeanPropertyBindingResult result = validate(createActivity("Examen final",
                ExamCall.EXTRAORDINARY_JUNE, new BigDecimal("10")));

        assertFalse(result.hasErrors());
    }

    @Test
    void scoreWithTwoDecimalsIsAccepted() {
        BeanPropertyBindingResult result = validate(
                createActivity("Examen final", ExamCall.ORDINARY, new BigDecimal("7.5")));

        assertFalse(result.hasErrors());
    }

    @Test
    void maxScoreBelowHighestGradeIsRejected() {
        Activity activity = saveActivity();
        saveGrade(activity, new BigDecimal("8"));

        BeanPropertyBindingResult result = validate(editForm(activity, ExamCall.ORDINARY,
                new BigDecimal("7")));

        assertTrue(result.hasFieldErrors("maxScore"));
    }

    @Test
    void maxScoreEqualToHighestGradeIsAccepted() {
        Activity activity = saveActivity();
        saveGrade(activity, new BigDecimal("8"));

        BeanPropertyBindingResult result = validate(editForm(activity, ExamCall.ORDINARY,
                new BigDecimal("8")));

        assertFalse(result.hasErrors());
    }

    @Test
    void changingExamCallWithGradesIsRejected() {
        Activity activity = saveActivity();
        saveGrade(activity, new BigDecimal("8"));

        BeanPropertyBindingResult result = validate(editForm(activity,
                ExamCall.EXTRAORDINARY_JUNE, new BigDecimal("10")));

        assertTrue(result.hasFieldErrors("examCall"));
    }

    @Test
    void nullTypeIsRejected() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY,
                new BigDecimal("10"));
        activity.setType(null);

        assertTrue(validate(activity).hasFieldErrors("type"));
    }

    @Test
    void nullPartIsRejected() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY,
                new BigDecimal("10"));
        activity.setPartName(null);

        assertTrue(validate(activity).hasFieldErrors("partName"));
    }

    @Test
    void partThatIsNotInTheCriteriaIsRejected() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY,
                new BigDecimal("10"));
        activity.setPartName("Otra");

        BeanPropertyBindingResult result = validate(activity);

        assertEquals("Error.activity.part.unknown",
                result.getFieldError("partName").getCode());
    }

    @Test
    void partOfTheCriteriaIsAccepted() {
        saveCriteriaPart("Asistencia");
        Activity activity = createActivity("Actividad de asistencia", ExamCall.ORDINARY,
                new BigDecimal("10"));
        activity.setPartName("Asistencia");

        assertFalse(validate(activity).hasFieldErrors("partName"));
    }

    @Test
    void dateOutsideTheCourseIsRejected() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY,
                new BigDecimal("10"));
        activity.setDate(LocalDate.of(2027, 7, 10));

        assertTrue(validate(activity).hasFieldErrors("date"));
    }

    @Test
    void timeWithoutDateIsRejected() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY,
                new BigDecimal("10"));
        activity.setTime(LocalTime.of(9, 0));

        assertEquals("Error.activity.time.date",
                validate(activity).getFieldError("time").getCode());
    }

    @Test
    void dateInTheCourseWithTimeIsAccepted() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY,
                new BigDecimal("10"));
        activity.setDate(LocalDate.of(2027, 1, 15));
        activity.setTime(LocalTime.of(9, 0));

        BeanPropertyBindingResult result = validate(activity);

        assertFalse(result.hasFieldErrors("date"));
        assertFalse(result.hasFieldErrors("time"));
    }

    private Activity saveActivity() {
        return activitiesService.addActivity(
                createActivity("Examen final", ExamCall.ORDINARY, new BigDecimal("10")), course);
    }

    private Activity createActivity(String name, ExamCall examCall, BigDecimal maxScore) {
        Activity activity = new Activity(course, name, examCall, maxScore);
        activity.setPartName("Teoría");
        return activity;
    }

    private Activity editForm(Activity activity, ExamCall examCall, BigDecimal maxScore) {
        Activity form = new Activity(activity.getAcademicYear(), activity.getName(), examCall,
                maxScore);
        form.setId(activity.getId());
        form.setVersion(activity.getVersion());
        form.setType(activity.getType());
        form.setPartName(activity.getPartName());
        form.setDescription(activity.getDescription());
        return form;
    }

    private void saveCriteriaPart(String partName) {
        User user = new User("profesor.partes.validacion", "Profesor", "De Validación",
                "profesor.partes.validacion@uniovi.es");
        user.setPassword("ClaveValidacion2026");
        user = usersService.createProfessor(user);
        CriteriaForm form = new CriteriaForm();
        form.setScope(CriteriaScope.ORDINARY.name());
        form.setAction("draft");
        form.setFailedCap(new BigDecimal("4"));
        form.setPresentedThreshold(new BigDecimal("50"));
        form.setAcademicYear(course);
        PartForm part = new PartForm();
        part.setName(partName);
        part.setWeight(new BigDecimal("100"));
        form.getParts().add(part);
        assertTrue(evaluationCriteriaService.saveCriteria(course, CriteriaScope.ORDINARY, form,
                false, user));
    }

    private void saveGrade(Activity activity, BigDecimal score) {
        User professor = new User("profesor.validacion", "Profesor", "De Validación",
                "profesor.validacion@uniovi.es");
        professor.setPassword("ClaveValidacion2026");
        professor = usersService.createProfessor(professor);
        Student student = studentsRepository.save(new Student("UO280031", "DNI8031", "Ana",
                "López Suárez", "uo280031@uniovi.es"));
        Enrollment enrollment = enrollmentsRepository.save(new Enrollment(student, course));
        gradesRepository.save(new Grade(enrollment, activity, score, false,
                LocalDateTime.now(), professor));
    }

    private void save(String name, ExamCall examCall) {
        activitiesService.addActivity(createActivity(name, examCall, new BigDecimal("10")),
                course);
    }

    private BeanPropertyBindingResult validate(Activity activity) {
        BeanPropertyBindingResult result = new BeanPropertyBindingResult(activity, "activity");
        activityFormValidator.validate(activity, result);
        return result;
    }

}
