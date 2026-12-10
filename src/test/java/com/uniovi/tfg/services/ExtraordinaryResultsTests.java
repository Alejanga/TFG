package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.CriteriaScope;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.EvaluationCriteria;
import com.uniovi.tfg.entities.EvaluationResult;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.Grade;
import com.uniovi.tfg.entities.ResultStatus;
import com.uniovi.tfg.entities.Student;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.evaluation.CalculationSummary;
import com.uniovi.tfg.forms.CriteriaForm;
import com.uniovi.tfg.forms.ItemForm;
import com.uniovi.tfg.forms.PartForm;
import com.uniovi.tfg.repositories.EnrollmentsRepository;
import com.uniovi.tfg.repositories.EvaluationResultsRepository;
import com.uniovi.tfg.repositories.StudentsRepository;

import jakarta.persistence.EntityManager;

@SpringBootTest
@Transactional
class ExtraordinaryResultsTests {

    @Autowired
    private EvaluationResultsService evaluationResultsService;

    @Autowired
    private EvaluationCriteriaService evaluationCriteriaService;

    @Autowired
    private GradesService gradesService;

    @Autowired
    private ActivitiesService activitiesService;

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
    private EvaluationResultsRepository evaluationResultsRepository;

    @Autowired
    private EntityManager entityManager;

    private AcademicYear course;
    private Activity theory;
    private Activity practice;
    private Activity theory2;
    private Activity practice2;
    private Activity theoryJanuary;
    private Activity practiceJanuary;
    private User professor;
    private Enrollment a;
    private Enrollment b;
    private Enrollment c;

    // Se prueba la extraordinaria: partes conservadas, aprobados en la ordinaria y
    // resultados que dependen de la ordinaria

    @BeforeEach
    void createData() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-53", "Extraordinaria",
                null));
        course = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
        theory = addActivity("T", ExamCall.ORDINARY, "Teoría");
        practice = addActivity("P", ExamCall.ORDINARY, "Prácticas");
        theory2 = addActivity("T2", ExamCall.EXTRAORDINARY_JUNE, "Teoría");
        practice2 = addActivity("P2", ExamCall.EXTRAORDINARY_JUNE, "Prácticas");
        User user = new User("profesor.extraordinaria", "Profesor", "De Extraordinaria",
                "profesor.extraordinaria@uniovi.es");
        user.setPassword("ClaveExtraordinaria2026");
        professor = usersService.createProfessor(user);
        a = addStudent("UO280041", "Alba");
        b = addStudent("UO280042", "Bruno");
        c = addStudent("UO280043", "Carla");
        saveCriteria(CriteriaScope.ORDINARY, theory, practice, null);
        saveCriteria(CriteriaScope.EXTRAORDINARY, theory2, practice2, null);
        // A no llega al mínimo de prácticas, B aprueba y C suspende con la teoría por debajo
        // de la nota para conservarla
        saveGrades(theory, "6", "8", "4");
        saveGrades(practice, "3", "7", "5.5");
        saveGrades(practice2, "7", "", "6");
    }

    @Test
    void ordinaryResultsAreCalculatedFirst() {
        evaluationResultsService.calculate(course, ExamCall.ORDINARY, null, false, professor);
        entityManager.flush();

        assertScore("4.0", result(a, ExamCall.ORDINARY));
        assertScore("7.5", result(b, ExamCall.ORDINARY));
        assertScore("4.8", result(c, ExamCall.ORDINARY));
    }

    @Test
    void extraordinaryKeepsTheoryAndSkipsWhoPassed() {
        evaluationResultsService.calculate(course, ExamCall.ORDINARY, null, false, professor);
        entityManager.flush();

        CalculationSummary summary = evaluationResultsService.calculate(course,
                ExamCall.EXTRAORDINARY_JUNE, null, false, professor);
        entityManager.flush();

        assertEquals(1, summary.getSkipped());
        assertEquals(1, summary.getCalculated());
        assertEquals(1, summary.getPending());
        assertTrue(summary.getText().endsWith(
                "No se calcula 1 alumno que ya aprobó en una convocatoria anterior."));
        assertNull(result(b, ExamCall.EXTRAORDINARY_JUNE));

        EvaluationResult resultA = result(a, ExamCall.EXTRAORDINARY_JUNE);
        assertTrue(resultA.getPart("Teoría").isKept());
        assertEquals(0, resultA.getPart("Teoría").getScore().compareTo(new BigDecimal("6")));
        assertScore("6.5", resultA);
        assertTrue(resultA.hasKeptParts());

        EvaluationResult resultC = result(c, ExamCall.EXTRAORDINARY_JUNE);
        assertEquals(ResultStatus.PENDING, resultC.getStatus());
        assertTrue(resultC.getIssuesList().contains("Falta la nota de T2."));
    }

    @Test
    void oldExtraordinaryResultIsDeletedWhenTheOrdinaryIsPassed() {
        evaluationResultsService.calculate(course, ExamCall.EXTRAORDINARY_JUNE, null, false,
                professor);
        entityManager.flush();
        assertEquals(ResultStatus.PENDING, result(b, ExamCall.EXTRAORDINARY_JUNE).getStatus());

        evaluationResultsService.calculate(course, ExamCall.ORDINARY, null, false, professor);
        entityManager.flush();
        assertEquals(ResultStatus.OUTDATED, result(a, ExamCall.EXTRAORDINARY_JUNE).getStatus());

        evaluationResultsService.calculate(course, ExamCall.EXTRAORDINARY_JUNE, null, false,
                professor);
        entityManager.flush();
        assertNull(result(b, ExamCall.EXTRAORDINARY_JUNE));
    }

    @Test
    void changingAnOrdinaryGradeLeavesBothResultsOutdated() {
        evaluationResultsService.calculate(course, ExamCall.ORDINARY, null, false, professor);
        evaluationResultsService.calculate(course, ExamCall.EXTRAORDINARY_JUNE, null, false,
                professor);
        entityManager.flush();

        saveGrades(theory, "7", "8", "4");

        assertEquals(ResultStatus.OUTDATED, result(a, ExamCall.ORDINARY).getStatus());
        assertEquals(ResultStatus.OUTDATED, result(a, ExamCall.EXTRAORDINARY_JUNE).getStatus());
        assertEquals(ResultStatus.CALCULATED, result(b, ExamCall.ORDINARY).getStatus());
        assertEquals(ResultStatus.PENDING, result(c, ExamCall.EXTRAORDINARY_JUNE).getStatus());

        // Sin recalcular la ordinaria no se sabe qué nota de teoría conserva
        evaluationResultsService.calculate(course, ExamCall.EXTRAORDINARY_JUNE, null, false,
                professor);
        entityManager.flush();

        EvaluationResult resultA = result(a, ExamCall.EXTRAORDINARY_JUNE);
        assertEquals(ResultStatus.PENDING, resultA.getStatus());
        assertTrue(resultA.getIssuesList().get(0)
                .startsWith("El resultado de la convocatoria ordinaria está desactualizado"));
        assertFalse(resultA.hasKeptParts());
    }

    @Test
    void savingTheOrdinaryCriteriaLeavesBothCallsOutdated() {
        evaluationResultsService.calculate(course, ExamCall.ORDINARY, null, false, professor);
        evaluationResultsService.calculate(course, ExamCall.EXTRAORDINARY_JUNE, null, false,
                professor);
        entityManager.flush();
        Long version = evaluationCriteriaService.getCriteria(course, CriteriaScope.ORDINARY)
                .getVersion();

        saveCriteria(CriteriaScope.ORDINARY, theory, practice, version);

        for (Enrollment enrollment : List.of(a, b, c)) {
            assertEquals(ResultStatus.OUTDATED,
                    result(enrollment, ExamCall.ORDINARY).getStatus());
        }
        assertEquals(ResultStatus.OUTDATED, result(a, ExamCall.EXTRAORDINARY_JUNE).getStatus());
        assertEquals(ResultStatus.OUTDATED, result(c, ExamCall.EXTRAORDINARY_JUNE).getStatus());
    }

    @Test
    void extraordinaryCriteriaIsSharedByMayAndJune() {
        Activity theoryMay = addActivity("TM", ExamCall.EXTRAORDINARY_MAY, "Teoría");
        Activity practiceMay = addActivity("PM", ExamCall.EXTRAORDINARY_MAY, "Prácticas");
        CriteriaForm form = extraordinaryForm();
        form.getItems().add(item(theoryMay));
        form.getItems().add(item(practiceMay));
        form.getItems().add(item(theory2));
        form.getItems().add(item(practice2));

        assertTrue(evaluationCriteriaService.saveCriteria(course,
                CriteriaScope.EXTRAORDINARY, form, true, professor));
        entityManager.flush();

        EvaluationCriteria criteria = evaluationCriteriaService.getCriteria(course,
                CriteriaScope.EXTRAORDINARY);
        assertEquals(2, criteria.getParts().size());
        assertEquals(2, criteria.getParts().get(0).getItems().size());
        assertEquals(2, criteria.getParts().get(1).getItems().size());
        assertNull(evaluationResultsService.getCalculateError(course,
                ExamCall.EXTRAORDINARY_MAY));
        assertNull(evaluationResultsService.getCalculateError(course,
                ExamCall.EXTRAORDINARY_JUNE));
    }

    @Test
    void mayWithoutItsOwnActivitiesWarnsAboutThePart() {
        assertEquals("La parte Teoría no tiene ninguna actividad en esta convocatoria. Crea alguna en esa parte y ponle su peso en los criterios antes de calcular.",
                evaluationResultsService.getCalculateError(course,
                        ExamCall.EXTRAORDINARY_MAY));
    }

    @Test
    void januaryCalculatesEvenIfTheOrdinaryWasPassedAndDoesNotKeep() {
        Activity theoryJanuary = addActivity("T3", ExamCall.EARLY_JANUARY, "Teoría");
        Activity practiceJanuary = addActivity("P3", ExamCall.EARLY_JANUARY, "Prácticas");
        CriteriaForm form = extraordinaryForm();
        form.getItems().add(item(theory2));
        form.getItems().add(item(practice2));
        form.getItems().add(item(theoryJanuary));
        form.getItems().add(item(practiceJanuary));
        assertTrue(evaluationCriteriaService.saveCriteria(course,
                CriteriaScope.EXTRAORDINARY, form, true, professor));
        entityManager.flush();
        saveGrades(theoryJanuary, "4", "8", "5.5");
        saveGrades(practiceJanuary, "6", "7", "6");

        evaluationResultsService.calculate(course, ExamCall.ORDINARY, null, false, professor);
        entityManager.flush();
        CalculationSummary summary = evaluationResultsService.calculate(course,
                ExamCall.EARLY_JANUARY, null, false, professor);
        entityManager.flush();

        assertEquals(0, summary.getSkipped());
        EvaluationResult resultB = result(b, ExamCall.EARLY_JANUARY);
        assertNotNull(resultB);
        assertEquals(ResultStatus.CALCULATED, resultB.getStatus());
        assertFalse(resultB.hasKeptParts());
    }

    @Test
    void recalculatingTheOrdinaryOnlyLeavesMayAndJuneOutdated() {
        Activity theoryMay = addActivity("TM", ExamCall.EXTRAORDINARY_MAY, "Teoría");
        Activity practiceMay = addActivity("PM", ExamCall.EXTRAORDINARY_MAY, "Prácticas");
        Activity theoryJanuary = addActivity("T3", ExamCall.EARLY_JANUARY, "Teoría");
        Activity practiceJanuary = addActivity("P3", ExamCall.EARLY_JANUARY, "Prácticas");
        CriteriaForm form = extraordinaryForm();
        form.getItems().add(item(theoryMay));
        form.getItems().add(item(practiceMay));
        form.getItems().add(item(theory2));
        form.getItems().add(item(practice2));
        form.getItems().add(item(theoryJanuary));
        form.getItems().add(item(practiceJanuary));
        assertTrue(evaluationCriteriaService.saveCriteria(course,
                CriteriaScope.EXTRAORDINARY, form, true, professor));
        entityManager.flush();
        saveGrades(theoryMay, "6", "8", "4");
        saveGrades(practiceMay, "7", "7", "6");
        saveGrades(theoryJanuary, "4", "8", "5.5");
        saveGrades(practiceJanuary, "6", "7", "6");
        evaluationResultsService.calculate(course, ExamCall.ORDINARY, null, false, professor);
        evaluationResultsService.calculate(course, ExamCall.EXTRAORDINARY_MAY, null, false,
                professor);
        evaluationResultsService.calculate(course, ExamCall.EXTRAORDINARY_JUNE, null, false,
                professor);
        evaluationResultsService.calculate(course, ExamCall.EARLY_JANUARY, null, false,
                professor);
        entityManager.flush();
        assertEquals(ResultStatus.CALCULATED,
                result(a, ExamCall.EARLY_JANUARY).getStatus());

        evaluationResultsService.calculate(course, ExamCall.ORDINARY, null, false, professor);
        entityManager.flush();

        assertEquals(ResultStatus.OUTDATED, result(a, ExamCall.EXTRAORDINARY_MAY).getStatus());
        assertEquals(ResultStatus.OUTDATED, result(a, ExamCall.EXTRAORDINARY_JUNE).getStatus());
        assertEquals(ResultStatus.CALCULATED, result(a, ExamCall.EARLY_JANUARY).getStatus());
    }

    @Test
    void whoPassedJanuaryIsNotCalculatedInTheOrdinary() {
        saveJanuaryCriteria();
        CalculationSummary januarySummary = evaluationResultsService.calculate(course,
                ExamCall.EARLY_JANUARY, null, false, professor);
        entityManager.flush();
        assertEquals(1, januarySummary.getPassed());

        CalculationSummary summary = evaluationResultsService.calculate(course,
                ExamCall.ORDINARY, null, false, professor);
        entityManager.flush();

        assertEquals(1, summary.getSkipped());
        assertNull(result(b, ExamCall.ORDINARY));
        Map<Long, ExamCall> passedBefore = evaluationResultsService.getPassedBefore(course,
                ExamCall.ORDINARY);
        assertEquals(ExamCall.EARLY_JANUARY, passedBefore.get(b.getId()));
        assertFalse(passedBefore.containsKey(a.getId()));
    }

    @Test
    void whoPassedJanuaryIsNotCalculatedInJune() {
        saveJanuaryCriteria();
        evaluationResultsService.calculate(course, ExamCall.EARLY_JANUARY, null, false,
                professor);
        evaluationResultsService.calculate(course, ExamCall.ORDINARY, null, false, professor);
        entityManager.flush();

        CalculationSummary summary = evaluationResultsService.calculate(course,
                ExamCall.EXTRAORDINARY_JUNE, null, false, professor);
        entityManager.flush();

        // B aprobó en enero y en la ordinaria: sale como aprobado en enero, que va antes
        assertEquals(1, summary.getSkipped());
        assertNull(result(b, ExamCall.EXTRAORDINARY_JUNE));
        assertEquals(ExamCall.EARLY_JANUARY, evaluationResultsService
                .getPassedBefore(course, ExamCall.EXTRAORDINARY_JUNE).get(b.getId()));
        assertEquals(ResultStatus.CALCULATED,
                result(a, ExamCall.EXTRAORDINARY_JUNE).getStatus());
        assertEquals(ResultStatus.PENDING, result(c, ExamCall.EXTRAORDINARY_JUNE).getStatus());
    }

    @Test
    void recalculatingJanuaryLeavesTheOrdinaryOutdated() {
        saveJanuaryCriteria();
        evaluationResultsService.calculate(course, ExamCall.EARLY_JANUARY, null, false,
                professor);
        evaluationResultsService.calculate(course, ExamCall.ORDINARY, null, false, professor);
        entityManager.flush();
        assertEquals(ResultStatus.CALCULATED, result(a, ExamCall.ORDINARY).getStatus());

        evaluationResultsService.calculate(course, ExamCall.EARLY_JANUARY, null, false,
                professor);
        entityManager.flush();

        assertEquals(ResultStatus.OUTDATED, result(a, ExamCall.ORDINARY).getStatus());
        assertEquals(ResultStatus.OUTDATED, result(c, ExamCall.ORDINARY).getStatus());
        assertEquals(ResultStatus.CALCULATED, result(a, ExamCall.EARLY_JANUARY).getStatus());
    }

    @Test
    void anOutdatedJanuaryResultLeavesTheOrdinaryPending() {
        saveJanuaryCriteria();
        evaluationResultsService.calculate(course, ExamCall.EARLY_JANUARY, null, false,
                professor);
        entityManager.flush();
        saveGrades(theoryJanuary, "4", "8", "5.5");

        CalculationSummary summary = evaluationResultsService.calculate(course,
                ExamCall.ORDINARY, null, false, professor);
        entityManager.flush();

        assertEquals(1, summary.getPending());
        assertEquals(1, summary.getSkipped());
        EvaluationResult resultA = result(a, ExamCall.ORDINARY);
        assertEquals(ResultStatus.PENDING, resultA.getStatus());
        assertEquals(
                "El resultado de la convocatoria adelantada de enero está desactualizado: vuelve a calcular antes esa convocatoria.",
                resultA.getIssuesList().get(0));
    }

    private CriteriaForm extraordinaryForm() {
        CriteriaForm form = new CriteriaForm();
        form.setScope(CriteriaScope.EXTRAORDINARY.name());
        form.setFailedCap(new BigDecimal("4"));
        form.setPresentedThreshold(new BigDecimal("50"));
        form.setVersion(evaluationCriteriaService
                .getCriteria(course, CriteriaScope.EXTRAORDINARY).getVersion());
        PartForm theoryPart = new PartForm();
        theoryPart.setName("Teoría");
        theoryPart.setWeight(new BigDecimal("50"));
        theoryPart.setKeepFromOrdinary(true);
        theoryPart.setKeepThreshold(new BigDecimal("5"));
        form.getParts().add(theoryPart);
        PartForm practicePart = new PartForm();
        practicePart.setName("Prácticas");
        practicePart.setWeight(new BigDecimal("50"));
        practicePart.setMinimum(new BigDecimal("5"));
        form.getParts().add(practicePart);
        return form;
    }

    // Las extraordinarias comparten criterios, así que enero necesita sus actividades con peso
    private void saveJanuaryCriteria() {
        theoryJanuary = addActivity("T3", ExamCall.EARLY_JANUARY, "Teoría");
        practiceJanuary = addActivity("P3", ExamCall.EARLY_JANUARY, "Prácticas");
        CriteriaForm form = extraordinaryForm();
        form.getItems().add(item(theory2));
        form.getItems().add(item(practice2));
        form.getItems().add(item(theoryJanuary));
        form.getItems().add(item(practiceJanuary));
        assertTrue(evaluationCriteriaService.saveCriteria(course,
                CriteriaScope.EXTRAORDINARY, form, true, professor));
        entityManager.flush();
        // A suspende, B aprueba y C no llega al mínimo de prácticas
        saveGrades(theoryJanuary, "3", "8", "5.5");
        saveGrades(practiceJanuary, "6", "8", "2");
    }

    private Activity addActivity(String name, ExamCall examCall, String partName) {
        Activity activity = new Activity(course, name, examCall, new BigDecimal("10"));
        activity.setPartName(partName);
        return activitiesService.addActivity(activity, course);
    }

    private Enrollment addStudent(String uo, String name) {
        Student student = studentsRepository.save(new Student(uo, "DNI" + uo.substring(2),
                name, "Prueba Extraordinaria", uo.toLowerCase() + "@uniovi.es"));
        return enrollmentsRepository.save(new Enrollment(student, course));
    }

    // Teoría 50 (en la extraordinaria se conserva con un 5) y Prácticas 50 con mínimo 5
    private void saveCriteria(CriteriaScope scope, Activity theoryActivity,
            Activity practiceActivity, Long version) {
        CriteriaForm form = new CriteriaForm();
        form.setScope(scope.name());
        form.setFailedCap(new BigDecimal("4"));
        form.setPresentedThreshold(new BigDecimal("50"));
        form.setVersion(version);
        PartForm theoryPart = new PartForm();
        theoryPart.setName("Teoría");
        theoryPart.setWeight(new BigDecimal("50"));
        if (scope == CriteriaScope.EXTRAORDINARY) {
            theoryPart.setKeepFromOrdinary(true);
            theoryPart.setKeepThreshold(new BigDecimal("5"));
        }
        form.getParts().add(theoryPart);
        PartForm practicePart = new PartForm();
        practicePart.setName("Prácticas");
        practicePart.setWeight(new BigDecimal("50"));
        practicePart.setMinimum(new BigDecimal("5"));
        form.getParts().add(practicePart);
        form.getItems().add(item(theoryActivity));
        form.getItems().add(item(practiceActivity));
        assertTrue(evaluationCriteriaService.saveCriteria(course, scope, form, true,
                professor));
        entityManager.flush();
    }

    private ItemForm item(Activity activity) {
        ItemForm item = new ItemForm();
        item.setActivityId(activity.getId());
        item.setWeight(new BigDecimal("100"));
        return item;
    }

    private void saveGrades(Activity activity, String gradeA, String gradeB, String gradeC) {
        Map<Long, String> values = new HashMap<>();
        values.put(a.getId(), gradeA);
        values.put(b.getId(), gradeB);
        values.put(c.getId(), gradeC);
        Map<Long, Long> versions = new HashMap<>();
        for (Grade grade : gradesService.getGradesByEnrollment(activity).values()) {
            versions.put(grade.getEnrollment().getId(), grade.getVersion());
        }
        assertTrue(gradesService.saveGrades(activity, List.of(a, b, c), values, versions,
                professor).isEmpty());
        entityManager.flush();
    }

    private EvaluationResult result(Enrollment enrollment, ExamCall examCall) {
        return evaluationResultsRepository.findByEnrollmentAndExamCall(enrollment, examCall);
    }

    private void assertScore(String expected, EvaluationResult result) {
        assertEquals(ResultStatus.CALCULATED, result.getStatus());
        assertEquals(new BigDecimal(expected), result.getFinalScore());
    }

}
