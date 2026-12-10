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
class EvaluationResultsServiceTests {

    @Autowired
    private EvaluationResultsService evaluationResultsService;

    @Autowired
    private EvaluationCriteriaService evaluationCriteriaService;

    @Autowired
    private GradesService gradesService;

    @Autowired
    private ActivitiesService activitiesService;

    @Autowired
    private EnrollmentsService enrollmentsService;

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
    private Activity ordinary1;
    private Activity ordinary2;
    private User professor;
    private Enrollment first;
    private Enrollment second;

    // Se prueban el cálculo de resultados, su estado y el aviso de desactualización

    @BeforeEach
    void createData() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-52", "Resultados",
                null));
        course = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
        ordinary1 = activitiesService.addActivity(activity("Examen 1"), course);
        ordinary2 = activitiesService.addActivity(activity("Examen 2"), course);
        User user = new User("profesor.resultados", "Profesor", "De Resultados",
                "profesor.resultados@uniovi.es");
        user.setPassword("ClaveResultados2026");
        professor = usersService.createProfessor(user);
        Student firstStudent = studentsRepository.save(new Student("UO280031", "DNI8031",
                "Lucía", "García Fernández", "uo280031@uniovi.es"));
        first = enrollmentsRepository.save(new Enrollment(firstStudent, course));
        Student secondStudent = studentsRepository.save(new Student("UO280032", "DNI8032",
                "Marta", "Pérez Alonso", "uo280032@uniovi.es"));
        second = enrollmentsRepository.save(new Enrollment(secondStudent, course));
    }

    @Test
    void calculateErrorExplainsMissingOrDraftCriteria() {
        assertEquals("Todavía no hay criterios de evaluación para esta convocatoria.",
                evaluationResultsService.getCalculateError(course, ExamCall.ORDINARY));

        saveCriteria(false);

        assertEquals("Los criterios de esta convocatoria son un borrador. Valídalos antes de calcular.",
                evaluationResultsService.getCalculateError(course, ExamCall.ORDINARY));
    }

    @Test
    void calculateErrorExplainsAPartWithoutActivitiesAndDoesNotCalculate() {
        saveCriteriaWithPartWithoutActivities();

        assertEquals("La parte Prácticas no tiene ninguna actividad en esta convocatoria. Crea alguna en esa parte y ponle su peso en los criterios antes de calcular.",
                evaluationResultsService.getCalculateError(course, ExamCall.ORDINARY));

        CalculationSummary summary = evaluationResultsService.calculate(course,
                ExamCall.ORDINARY, null, false, professor);
        entityManager.flush();

        assertNull(summary);
        assertNull(evaluationResultsRepository.findByEnrollmentAndExamCall(first,
                ExamCall.ORDINARY));
        assertNull(evaluationResultsRepository.findByEnrollmentAndExamCall(second,
                ExamCall.ORDINARY));
    }

    @Test
    void calculateErrorExplainsAnActivityWithoutWeight() {
        saveCriteria(true);
        activitiesService.addActivity(activity("Examen 3"), course);
        entityManager.flush();

        assertEquals("La actividad Examen 3 no tiene peso en los criterios. Pónselo (puede ser 0) y vuelve a validarlos.",
                evaluationResultsService.getCalculateError(course, ExamCall.ORDINARY));

        CalculationSummary summary = evaluationResultsService.calculate(course,
                ExamCall.ORDINARY, null, false, professor);
        entityManager.flush();

        assertNull(summary);
        assertNull(evaluationResultsRepository.findByEnrollmentAndExamCall(first,
                ExamCall.ORDINARY));
    }

    @Test
    void calculateStoresAResultForEachStudent() {
        saveCriteria(true);
        saveGrades(ordinary1, "7", "8");
        saveGrades(ordinary2, "9", "10");

        CalculationSummary summary = evaluationResultsService.calculate(course,
                ExamCall.ORDINARY, null, false, professor);
        entityManager.flush();

        assertNotNull(summary);
        assertEquals(2, summary.getCalculated());
        assertEquals(2, summary.getPassed());
        assertEquals(0, summary.getFailedMinimums());
        assertEquals(0, summary.getNotPresented());
        assertEquals(0, summary.getPending());

        EvaluationResult firstResult = evaluationResultsRepository
                .findByEnrollmentAndExamCall(first, ExamCall.ORDINARY);
        assertNotNull(firstResult);
        assertEquals(ResultStatus.CALCULATED, firstResult.getStatus());
        assertEquals(1, firstResult.getParts().size());
        assertEquals(2, firstResult.getDetails().size());
        assertEquals(0, firstResult.getFinalScore().compareTo(new BigDecimal("8")));
        assertNotNull(firstResult.getCalculatedAt());
        assertEquals(professor.getId(), firstResult.getCalculatedBy().getId());
        assertEquals(1, firstResult.getCriteriaVersion());
    }

    @Test
    void savingAGradeMarksOnlyThatResultAsOutdated() {
        saveCriteria(true);
        saveGrades(ordinary1, "7", "8");
        saveGrades(ordinary2, "9", "10");
        evaluationResultsService.calculate(course, ExamCall.ORDINARY, null, false, professor);
        entityManager.flush();

        saveGrades(ordinary1, "6", "8");

        assertEquals(ResultStatus.OUTDATED, evaluationResultsRepository
                .findByEnrollmentAndExamCall(first, ExamCall.ORDINARY).getStatus());
        assertEquals(ResultStatus.CALCULATED, evaluationResultsRepository
                .findByEnrollmentAndExamCall(second, ExamCall.ORDINARY).getStatus());
    }

    @Test
    void savingTheCriteriaMarksAllResultsAsOutdated() {
        saveCriteria(true);
        saveGrades(ordinary1, "7", "8");
        saveGrades(ordinary2, "9", "10");
        evaluationResultsService.calculate(course, ExamCall.ORDINARY, null, false, professor);
        entityManager.flush();
        Long version = evaluationCriteriaService.getCriteria(course, CriteriaScope.ORDINARY)
                .getVersion();

        saveCriteria(true, version, "100");

        assertEquals(ResultStatus.OUTDATED, evaluationResultsRepository
                .findByEnrollmentAndExamCall(first, ExamCall.ORDINARY).getStatus());
        assertEquals(ResultStatus.OUTDATED, evaluationResultsRepository
                .findByEnrollmentAndExamCall(second, ExamCall.ORDINARY).getStatus());
    }

    @Test
    void calculatingAgainSetsTheResultsAsCalculated() {
        saveCriteria(true);
        saveGrades(ordinary1, "7", "8");
        saveGrades(ordinary2, "9", "10");
        evaluationResultsService.calculate(course, ExamCall.ORDINARY, null, false, professor);
        entityManager.flush();
        evaluationResultsService.markOutdated(course, ExamCall.ORDINARY);

        evaluationResultsService.calculate(course, ExamCall.ORDINARY, null, false, professor);
        entityManager.flush();

        assertEquals(ResultStatus.CALCULATED, evaluationResultsRepository
                .findByEnrollmentAndExamCall(first, ExamCall.ORDINARY).getStatus());
        assertEquals(ResultStatus.CALCULATED, evaluationResultsRepository
                .findByEnrollmentAndExamCall(second, ExamCall.ORDINARY).getStatus());
    }

    @Test
    void deletingAnActivityWithGradesMarksTheResultsAsOutdated() {
        saveCriteria(true);
        saveGrades(ordinary1, "7", "8");
        saveGrades(ordinary2, "9", "10");
        evaluationResultsService.calculate(course, ExamCall.ORDINARY, null, false, professor);
        entityManager.flush();

        assertNull(activitiesService.getDeleteError(ordinary1));
        assertTrue(activitiesService.deleteActivity(ordinary1));
        entityManager.flush();

        assertNull(activitiesService.getActivity(ordinary1.getId()));
        assertEquals(ResultStatus.OUTDATED, evaluationResultsRepository
                .findByEnrollmentAndExamCall(first, ExamCall.ORDINARY).getStatus());
    }

    @Test
    void removingAStudentWithAPendingResultDeletesIt() {
        saveCriteria(true);
        CalculationSummary summary = evaluationResultsService.calculate(course,
                ExamCall.ORDINARY, null, false, professor);
        entityManager.flush();

        assertEquals(2, summary.getPending());
        assertNotNull(evaluationResultsRepository.findByEnrollmentAndExamCall(first,
                ExamCall.ORDINARY));
        assertNull(enrollmentsService.getDeleteError(first));

        assertTrue(enrollmentsService.deleteEnrollment(first));
        entityManager.flush();

        assertNull(evaluationResultsRepository.findByEnrollmentAndExamCall(first,
                ExamCall.ORDINARY));
        assertFalse(enrollmentsRepository.findById(first.getId()).isPresent());
    }

    private void saveCriteria(boolean valid) {
        saveCriteria(valid, null, "100");
    }

    private void saveCriteria(boolean valid, Long version, String partWeight) {
        CriteriaForm form = new CriteriaForm();
        form.setScope(CriteriaScope.ORDINARY.name());
        form.setFailedCap(new BigDecimal("4"));
        form.setPresentedThreshold(new BigDecimal("50"));
        form.setVersion(version);
        PartForm part = new PartForm();
        part.setName("Teoría");
        part.setWeight(new BigDecimal(partWeight));
        form.getParts().add(part);
        form.getItems().add(item(ordinary1, "50"));
        form.getItems().add(item(ordinary2, "50"));
        assertTrue(evaluationCriteriaService.saveCriteria(course, CriteriaScope.ORDINARY, form,
                valid, professor));
        entityManager.flush();
    }

    private void saveCriteriaWithPartWithoutActivities() {
        CriteriaForm form = new CriteriaForm();
        form.setScope(CriteriaScope.ORDINARY.name());
        form.setFailedCap(new BigDecimal("4"));
        form.setPresentedThreshold(new BigDecimal("50"));
        PartForm teoria = new PartForm();
        teoria.setName("Teoría");
        teoria.setWeight(new BigDecimal("50"));
        PartForm practicas = new PartForm();
        practicas.setName("Prácticas");
        practicas.setWeight(new BigDecimal("50"));
        form.getParts().add(teoria);
        form.getParts().add(practicas);
        form.getItems().add(item(ordinary1, "50"));
        form.getItems().add(item(ordinary2, "50"));
        assertTrue(evaluationCriteriaService.saveCriteria(course, CriteriaScope.ORDINARY, form,
                true, professor));
        entityManager.flush();
    }

    private ItemForm item(Activity activity, String weight) {
        ItemForm item = new ItemForm();
        item.setActivityId(activity.getId());
        item.setWeight(new BigDecimal(weight));
        return item;
    }

    private Activity activity(String name) {
        Activity activity = new Activity(course, name, ExamCall.ORDINARY, new BigDecimal("10"));
        activity.setPartName("Teoría");
        return activity;
    }

    private void saveGrades(Activity activity, String firstValue, String secondValue) {
        Map<Long, String> values = new HashMap<>();
        values.put(first.getId(), firstValue);
        values.put(second.getId(), secondValue);
        Map<Long, Long> versions = new HashMap<>();
        for (Grade grade : gradesService.getGradesByEnrollment(activity).values()) {
            versions.put(grade.getEnrollment().getId(), grade.getVersion());
        }
        assertTrue(gradesService.saveGrades(activity, List.of(first, second), values, versions,
                professor).isEmpty());
        entityManager.flush();
    }

}
