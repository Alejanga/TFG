package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import com.uniovi.tfg.entities.Enrollment;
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
        theory2 = addActivity("T2", ExamCall.EXTRAORDINARY, "Teoría");
        practice2 = addActivity("P2", ExamCall.EXTRAORDINARY, "Prácticas");
        User user = new User("profesor.extraordinaria", "Profesor", "De Extraordinaria",
                "profesor.extraordinaria@uniovi.es");
        user.setPassword("ClaveExtraordinaria2026");
        professor = usersService.createProfessor(user);
        a = addStudent("UO280041", "Alba");
        b = addStudent("UO280042", "Bruno");
        c = addStudent("UO280043", "Carla");
        saveCriteria(ExamCall.ORDINARY, theory, practice, null);
        saveCriteria(ExamCall.EXTRAORDINARY, theory2, practice2, null);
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
                ExamCall.EXTRAORDINARY, null, false, professor);
        entityManager.flush();

        assertEquals(1, summary.getSkipped());
        assertEquals(1, summary.getCalculated());
        assertEquals(1, summary.getPending());
        assertTrue(summary.getText().endsWith(
                "No se calcula 1 alumno que aprobó en la convocatoria ordinaria."));
        assertNull(result(b, ExamCall.EXTRAORDINARY));

        EvaluationResult resultA = result(a, ExamCall.EXTRAORDINARY);
        assertTrue(resultA.getPart("Teoría").isKept());
        assertEquals(0, resultA.getPart("Teoría").getScore().compareTo(new BigDecimal("6")));
        assertScore("6.5", resultA);
        assertTrue(resultA.hasKeptParts());

        EvaluationResult resultC = result(c, ExamCall.EXTRAORDINARY);
        assertEquals(ResultStatus.PENDING, resultC.getStatus());
        assertTrue(resultC.getIssuesList().contains("Falta la nota de T2."));
    }

    @Test
    void oldExtraordinaryResultIsDeletedWhenTheOrdinaryIsPassed() {
        evaluationResultsService.calculate(course, ExamCall.EXTRAORDINARY, null, false,
                professor);
        entityManager.flush();
        assertEquals(ResultStatus.PENDING, result(b, ExamCall.EXTRAORDINARY).getStatus());

        evaluationResultsService.calculate(course, ExamCall.ORDINARY, null, false, professor);
        entityManager.flush();
        assertEquals(ResultStatus.OUTDATED, result(a, ExamCall.EXTRAORDINARY).getStatus());

        evaluationResultsService.calculate(course, ExamCall.EXTRAORDINARY, null, false,
                professor);
        entityManager.flush();
        assertNull(result(b, ExamCall.EXTRAORDINARY));
    }

    @Test
    void changingAnOrdinaryGradeLeavesBothResultsOutdated() {
        evaluationResultsService.calculate(course, ExamCall.ORDINARY, null, false, professor);
        evaluationResultsService.calculate(course, ExamCall.EXTRAORDINARY, null, false,
                professor);
        entityManager.flush();

        saveGrades(theory, "7", "8", "4");

        assertEquals(ResultStatus.OUTDATED, result(a, ExamCall.ORDINARY).getStatus());
        assertEquals(ResultStatus.OUTDATED, result(a, ExamCall.EXTRAORDINARY).getStatus());
        assertEquals(ResultStatus.CALCULATED, result(b, ExamCall.ORDINARY).getStatus());
        assertEquals(ResultStatus.PENDING, result(c, ExamCall.EXTRAORDINARY).getStatus());

        // Sin recalcular la ordinaria no se sabe qué nota de teoría conserva
        evaluationResultsService.calculate(course, ExamCall.EXTRAORDINARY, null, false,
                professor);
        entityManager.flush();

        EvaluationResult resultA = result(a, ExamCall.EXTRAORDINARY);
        assertEquals(ResultStatus.PENDING, resultA.getStatus());
        assertTrue(resultA.getIssuesList().get(0)
                .startsWith("El resultado de la convocatoria ordinaria está desactualizado"));
        assertFalse(resultA.hasKeptParts());
    }

    @Test
    void savingTheOrdinaryCriteriaLeavesBothCallsOutdated() {
        evaluationResultsService.calculate(course, ExamCall.ORDINARY, null, false, professor);
        evaluationResultsService.calculate(course, ExamCall.EXTRAORDINARY, null, false,
                professor);
        entityManager.flush();
        Long version = evaluationCriteriaService.getCriteria(course, ExamCall.ORDINARY)
                .getVersion();

        saveCriteria(ExamCall.ORDINARY, theory, practice, version);

        for (Enrollment enrollment : List.of(a, b, c)) {
            assertEquals(ResultStatus.OUTDATED,
                    result(enrollment, ExamCall.ORDINARY).getStatus());
        }
        assertEquals(ResultStatus.OUTDATED, result(a, ExamCall.EXTRAORDINARY).getStatus());
        assertEquals(ResultStatus.OUTDATED, result(c, ExamCall.EXTRAORDINARY).getStatus());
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
    private void saveCriteria(ExamCall examCall, Activity theoryActivity,
            Activity practiceActivity, Long version) {
        CriteriaForm form = new CriteriaForm();
        form.setExamCall(examCall.name());
        form.setFailedCap(new BigDecimal("4"));
        form.setPresentedThreshold(new BigDecimal("50"));
        form.setVersion(version);
        PartForm theoryPart = new PartForm();
        theoryPart.setName("Teoría");
        theoryPart.setWeight(new BigDecimal("50"));
        if (examCall == ExamCall.EXTRAORDINARY) {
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
        assertTrue(evaluationCriteriaService.saveCriteria(course, examCall, form, true,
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
