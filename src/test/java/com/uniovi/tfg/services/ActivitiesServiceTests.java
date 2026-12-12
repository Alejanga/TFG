package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.ActivityType;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.CriteriaScope;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.Grade;
import com.uniovi.tfg.entities.Student;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.forms.CriteriaForm;
import com.uniovi.tfg.forms.ItemForm;
import com.uniovi.tfg.forms.PartForm;
import com.uniovi.tfg.repositories.EnrollmentsRepository;
import com.uniovi.tfg.repositories.GradesRepository;
import com.uniovi.tfg.repositories.StudentsRepository;

import jakarta.persistence.EntityManager;

@SpringBootTest
@Transactional
class ActivitiesServiceTests {

    @Autowired
    private ActivitiesService activitiesService;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private AcademicYearsService academicYearsService;

    @Autowired
    private UsersService usersService;

    @Autowired
    private EvaluationCriteriaService evaluationCriteriaService;

    @Autowired
    private StudentsRepository studentsRepository;

    @Autowired
    private EnrollmentsRepository enrollmentsRepository;

    @Autowired
    private GradesRepository gradesRepository;

    @Autowired
    private EntityManager entityManager;

    private AcademicYear course;

    // Se prueba el alta, la edición y la eliminación de actividades de evaluación

    @BeforeEach
    void createCourse() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-23", "Actividades",
                null));
        course = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
    }

    @Test
    void addedActivityIsStoredInTheCourse() {
        Activity activity = activitiesService.addActivity(new Activity(course, "  Examen final  ",
                ExamCall.ORDINARY, new BigDecimal("10")), course);

        Activity stored = activitiesService.getActivity(activity.getId());
        assertEquals(course.getId(), stored.getAcademicYear().getId());
        assertEquals("Examen final", stored.getName());
        assertEquals(ExamCall.ORDINARY, stored.getExamCall());
        assertEquals("10", stored.getMaxScoreText());
    }

    @Test
    void addedActivityStoresItsDateAndTime() {
        Activity activity = new Activity(course, "Examen final", ExamCall.ORDINARY,
                new BigDecimal("10"));
        activity.setDate(LocalDate.of(2027, 1, 15));
        activity.setTime(LocalTime.of(9, 0));

        Activity stored = activitiesService.getActivity(
                activitiesService.addActivity(activity, course).getId());

        assertEquals(LocalDate.of(2027, 1, 15), stored.getDate());
        assertEquals(LocalTime.of(9, 0), stored.getTime());
    }

    @Test
    void updateActivityChangesAndClearsTheDateAndTime() {
        Activity activity = activitiesService.addActivity(new Activity(course, "Examen final",
                ExamCall.ORDINARY, new BigDecimal("10")), course);
        Activity form = new Activity(course, "Examen final", ExamCall.ORDINARY,
                new BigDecimal("10"));
        form.setId(activity.getId());
        form.setVersion(activity.getVersion());
        form.setDate(LocalDate.of(2027, 1, 15));
        form.setTime(LocalTime.of(9, 0));

        assertTrue(activitiesService.updateActivity(activity.getId(), form));

        Activity stored = activitiesService.getActivity(activity.getId());
        assertEquals(LocalDate.of(2027, 1, 15), stored.getDate());
        assertEquals(LocalTime.of(9, 0), stored.getTime());

        // Las dos vacías quitan la fecha y la hora
        Activity emptyForm = new Activity(course, "Examen final", ExamCall.ORDINARY,
                new BigDecimal("10"));
        emptyForm.setId(stored.getId());
        emptyForm.setVersion(stored.getVersion());

        assertTrue(activitiesService.updateActivity(stored.getId(), emptyForm));

        Activity cleared = activitiesService.getActivity(stored.getId());
        assertNull(cleared.getDate());
        assertNull(cleared.getTime());
    }

    @Test
    void dateTextHasTheDateAndTheTime() {
        Activity activity = new Activity(course, "Examen final", ExamCall.ORDINARY,
                new BigDecimal("10"));
        activity.setDate(LocalDate.of(2027, 1, 15));
        activity.setTime(LocalTime.of(9, 0));

        assertEquals("15/01/2027 a las 09:00", activity.getDateText());
    }

    @Test
    void dateTextHasOnlyTheDateWithoutTime() {
        Activity activity = new Activity(course, "Examen final", ExamCall.ORDINARY,
                new BigDecimal("10"));
        activity.setDate(LocalDate.of(2027, 1, 15));

        assertEquals("15/01/2027", activity.getDateText());
    }

    @Test
    void dateTextIsNullWithoutDate() {
        Activity activity = new Activity(course, "Examen final", ExamCall.ORDINARY,
                new BigDecimal("10"));

        assertNull(activity.getDateText());
    }

    @Test
    void updateActivityDoesNotChangeTheCourse() {
        Activity activity = activitiesService.addActivity(new Activity(course, "Examen final",
                ExamCall.ORDINARY, new BigDecimal("10")), course);
        AcademicYear otherCourse = createCourse(2027);
        Activity form = new Activity(otherCourse, "Examen final corregido",
                ExamCall.EXTRAORDINARY_JUNE, new BigDecimal("7.5"));
        form.setId(activity.getId());
        form.setVersion(activity.getVersion());

        assertTrue(activitiesService.updateActivity(activity.getId(), form));

        Activity stored = activitiesService.getActivity(activity.getId());
        assertEquals(course.getId(), stored.getAcademicYear().getId());
        assertEquals("Examen final corregido", stored.getName());
        assertEquals(ExamCall.EXTRAORDINARY_JUNE, stored.getExamCall());
        assertEquals("7,5", stored.getMaxScoreText());
    }

    @Test
    void updateActivityWithOldVersionReturnsFalse() {
        Activity activity = activitiesService.addActivity(new Activity(course, "Examen parcial",
                ExamCall.ORDINARY, new BigDecimal("10")), course);
        Long oldVersion = activity.getVersion();
        Activity form = new Activity(course, "Examen parcial corregido", ExamCall.ORDINARY,
                new BigDecimal("9"));
        form.setId(activity.getId());
        form.setVersion(oldVersion);
        assertTrue(activitiesService.updateActivity(activity.getId(), form));
        // La versión de la entidad solo cambia al escribir en la base de datos
        entityManager.flush();

        Activity staleForm = new Activity(course, "Otro nombre", ExamCall.ORDINARY,
                new BigDecimal("8"));
        staleForm.setId(activity.getId());
        staleForm.setVersion(oldVersion);

        assertFalse(activitiesService.updateActivity(activity.getId(), staleForm));
        assertEquals("Examen parcial corregido",
                activitiesService.getActivity(activity.getId()).getName());
    }

    @Test
    void deleteActivityRemovesIt() {
        Activity activity = activitiesService.addActivity(new Activity(course, "Examen final",
                ExamCall.ORDINARY, new BigDecimal("10")), course);

        assertTrue(activitiesService.deleteActivity(activity));

        assertNull(activitiesService.getActivity(activity.getId()));
    }

    @Test
    void deleteWarningWithOneGradeUsesTheSingular() {
        Activity activity = activitiesService.addActivity(new Activity(course, "Examen final",
                ExamCall.ORDINARY, new BigDecimal("10")), course);
        Student student = studentsRepository.save(new Student("UO280044", "DNI8044", "Nuria",
                "Suárez Blanco", "uo280044@uniovi.es"));
        Enrollment enrollment = enrollmentsRepository.save(new Enrollment(student, course));
        User user = new User("profesor.actividades", "Profesor", "De Actividades",
                "profesor.actividades@uniovi.es");
        user.setPassword("ClaveActividades2026");
        User professor = usersService.createProfessor(user);
        gradesRepository.save(new Grade(enrollment, activity, new BigDecimal("7"), false,
                LocalDateTime.now(), professor));

        assertNull(activitiesService.getDeleteError(activity));
        assertEquals(List.of("También se borrará su nota guardada.",
                "Los resultados ya calculados de la convocatoria ordinaria quedarán desactualizados y habrá que volver a calcularlos."),
                activitiesService.getDeleteWarnings(activity));
    }

    @Test
    void deleteWarningsAreEmptyWithoutGradesOrCriteria() {
        Activity activity = activitiesService.addActivity(new Activity(course, "Examen final",
                ExamCall.ORDINARY, new BigDecimal("10")), course);

        assertTrue(activitiesService.getDeleteWarnings(activity).isEmpty());
    }

    @Test
    void courseWithoutStudentsIsDeletedWithItsActivities() {
        Activity activity = activitiesService.addActivity(new Activity(course, "Examen final",
                ExamCall.ORDINARY, new BigDecimal("10")), course);

        assertTrue(academicYearsService.deleteAcademicYear(course));

        assertNull(academicYearsService.getAcademicYear(course.getId()));
        assertNull(activitiesService.getActivity(activity.getId()));
    }

    @Test
    void activitiesAreOrderedByCallThenPartAndName() {
        createActivity("B teoría", ExamCall.ORDINARY, ActivityType.OTHER, "Teoría");
        createActivity("A práctica", ExamCall.ORDINARY, ActivityType.OTHER, "Prácticas");
        createActivity("A teoría", ExamCall.ORDINARY, ActivityType.OTHER, "Teoría");
        createActivity("Examen extraordinario", ExamCall.EXTRAORDINARY_JUNE, ActivityType.EXAM,
                "Prácticas");

        List<Activity> activities = activitiesService.getActivities(course);
        assertEquals(4, activities.size());
        assertEquals("A teoría", activities.get(0).getName());
        assertEquals("B teoría", activities.get(1).getName());
        assertEquals("A práctica", activities.get(2).getName());
        assertEquals("Examen extraordinario", activities.get(3).getName());

        List<Activity> ordinary = activitiesService.getActivities(course, ExamCall.ORDINARY);
        assertEquals(3, ordinary.size());
        assertEquals("A teoría", ordinary.get(0).getName());
        assertEquals("B teoría", ordinary.get(1).getName());
        assertEquals("A práctica", ordinary.get(2).getName());
    }

    @Test
    void updateActivityChangesThePart() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY,
                ActivityType.EXAM, "Teoría");
        Activity form = new Activity(course, "Examen final", ExamCall.ORDINARY,
                new BigDecimal("10"));
        form.setId(activity.getId());
        form.setVersion(activity.getVersion());
        form.setPartName("Prácticas");

        assertTrue(activitiesService.updateActivity(activity.getId(), form));

        assertEquals("Prácticas", activitiesService.getActivity(activity.getId()).getPartName());
    }

    @Test
    void activityGroupsAreOrderedByCallThenPart() {
        Activity theory = createActivity("A teoría", ExamCall.ORDINARY, ActivityType.OTHER,
                "Teoría");
        Activity practice = createActivity("A práctica", ExamCall.ORDINARY,
                ActivityType.OTHER, "Prácticas");
        Activity extraordinary = createActivity("Examen extraordinario",
                ExamCall.EXTRAORDINARY_JUNE, ActivityType.EXAM, "Teoría");

        Map<String, List<Activity>> groups = activitiesService.getActivityGroups(course);

        assertEquals(List.of("Ordinaria - Teoría", "Ordinaria - Prácticas",
                "Extraordinaria de junio - Teoría"), new ArrayList<>(groups.keySet()));
        assertEquals(List.of(theory), groups.get("Ordinaria - Teoría"));
        assertEquals(List.of(practice), groups.get("Ordinaria - Prácticas"));
        assertEquals(List.of(extraordinary), groups.get("Extraordinaria de junio - Teoría"));
    }

    @Test
    void activityWithoutPartIsGroupedAsNoPart() {
        Activity activity = createActivity("Actividad antigua", ExamCall.ORDINARY,
                ActivityType.OTHER, null);

        Map<String, List<Activity>> groups = activitiesService.getActivityGroups(course);

        assertEquals(List.of("Ordinaria - Sin parte"), new ArrayList<>(groups.keySet()));
        assertEquals(List.of(activity), groups.get("Ordinaria - Sin parte"));
    }

    @Test
    void getPartNamesGivesTheDefaultPartsWithoutCriteria() {
        assertEquals(List.of("Teoría", "Prácticas"),
                activitiesService.getPartNames(course, ExamCall.ORDINARY));
    }

    @Test
    void getPartNamesGivesTheCriteriaPartsInOrder() {
        saveCriteriaParts("Asistencia", "Exámenes");

        assertEquals(List.of("Asistencia", "Exámenes"),
                activitiesService.getPartNames(course, ExamCall.ORDINARY));
    }

    @Test
    void changingThePartOfAnActivityRemovesItFromTheCriteriaAndLeavesThemAsDraft() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY,
                ActivityType.EXAM, "Teoría");
        saveCriteriaInPart(activity, "Teoría");

        Activity form = new Activity(course, "Examen final", ExamCall.ORDINARY,
                new BigDecimal("10"));
        form.setId(activity.getId());
        form.setVersion(activity.getVersion());
        form.setPartName("Prácticas");
        assertTrue(activitiesService.updateActivity(activity.getId(), form));
        entityManager.flush();

        assertEquals("Prácticas", activitiesService.getActivity(activity.getId()).getPartName());
        assertEquals(0, evaluationCriteriaService.countUses(activity));
        assertFalse(evaluationCriteriaService.getCriteria(course, ExamCall.ORDINARY).isValid());
    }

    private AcademicYear createCourse(int startYear) {
        return academicYearsService.addAcademicYear(new AcademicYear(course.getSubject(),
                startYear, startYear + 1, LocalDate.of(startYear, 9, 7),
                LocalDate.of(startYear + 1, 7, 9)));
    }

    private Activity createActivity(String name, ExamCall examCall, ActivityType type,
            String partName) {
        Activity activity = new Activity(course, name, examCall, new BigDecimal("10"));
        activity.setType(type);
        activity.setPartName(partName);
        return activitiesService.addActivity(activity, course);
    }

    private void saveCriteriaInPart(Activity activity, String partName) {
        User user = new User("profesor.partes", "Profesor", "De Partes",
                "profesor.partes@uniovi.es");
        user.setPassword("ClavePartes2026");
        User professor = usersService.createProfessor(user);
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
        ItemForm item = new ItemForm();
        item.setActivityId(activity.getId());
        item.setWeight(new BigDecimal("100"));
        form.getItems().add(item);
        evaluationCriteriaService.saveCriteria(course, CriteriaScope.ORDINARY, form, true,
                professor);
        entityManager.flush();
    }

    private void saveCriteriaParts(String... names) {
        User user = new User("profesor.partes.lista", "Profesor", "De Partes",
                "profesor.partes.lista@uniovi.es");
        user.setPassword("ClavePartes2026");
        User professor = usersService.createProfessor(user);
        CriteriaForm form = new CriteriaForm();
        form.setScope(CriteriaScope.ORDINARY.name());
        form.setAction("draft");
        form.setFailedCap(new BigDecimal("4"));
        form.setPresentedThreshold(new BigDecimal("50"));
        form.setAcademicYear(course);
        for (String name : names) {
            PartForm part = new PartForm();
            part.setName(name);
            part.setWeight(new BigDecimal("100"));
            form.getParts().add(part);
        }
        evaluationCriteriaService.saveCriteria(course, CriteriaScope.ORDINARY, form, false,
                professor);
        entityManager.flush();
    }

}
