package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.CriteriaScope;
import com.uniovi.tfg.entities.EvaluationCriteria;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.forms.CriteriaForm;
import com.uniovi.tfg.forms.ItemForm;
import com.uniovi.tfg.forms.PartForm;
import com.uniovi.tfg.repositories.EvaluationCriteriaRepository;

import jakarta.persistence.EntityManager;

@SpringBootTest
@Transactional
class EvaluationCriteriaServiceTests {

    @Autowired
    private EvaluationCriteriaService evaluationCriteriaService;

    @Autowired
    private ActivitiesService activitiesService;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private AcademicYearsService academicYearsService;

    @Autowired
    private UsersService usersService;

    @Autowired
    private EvaluationCriteriaRepository evaluationCriteriaRepository;

    @Autowired
    private EntityManager entityManager;

    private AcademicYear course;
    private Activity ordinary1;
    private Activity ordinary2;
    private Activity ordinary3;
    private User professor;

    // Se prueban el guardado, la versión y el reparto de los criterios de evaluación

    @BeforeEach
    void createCourse() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-41", "Criterios",
                null));
        course = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
        ordinary1 = createActivity("Examen 1", "Teoría");
        ordinary2 = createActivity("Examen 2", "Teoría");
        ordinary3 = createActivity("Examen 3", "Prácticas");
        User user = new User("profesor.criterios.servicio", "Profesor", "De Criterios",
                "profesor.criterios.servicio@uniovi.es");
        user.setPassword("ClaveCriterios2026");
        professor = usersService.createProfessor(user);
    }

    @Test
    void saveCriteriaStoresThePartsInOrderWithTheirActivities() {
        CriteriaForm form = createForm();
        form.getParts().add(part("Teoría", "50"));
        form.getParts().add(part("Prácticas", "50"));
        form.getItems().add(item(ordinary1, "40"));
        form.getItems().add(item(ordinary2, "60"));
        form.getItems().add(item(ordinary3, "100"));

        assertTrue(evaluationCriteriaService.saveCriteria(course, CriteriaScope.ORDINARY, form,
                true, professor));
        entityManager.flush();

        EvaluationCriteria criteria = evaluationCriteriaService.getCriteria(course,
                CriteriaScope.ORDINARY);
        assertNotNull(criteria);
        assertEquals(1, criteria.getCriteriaVersion());
        assertTrue(criteria.isValid());
        assertNotNull(criteria.getUpdatedAt());
        assertEquals(professor.getId(), criteria.getUpdatedBy().getId());
        assertEquals(2, criteria.getParts().size());
        assertEquals("Teoría", criteria.getParts().get(0).getName());
        assertEquals(0, criteria.getParts().get(0).getPosition());
        assertEquals("Prácticas", criteria.getParts().get(1).getName());
        assertEquals(1, criteria.getParts().get(1).getPosition());
        assertEquals(2, criteria.getParts().get(0).getItems().size());
        assertEquals(ordinary1.getId(),
                criteria.getParts().get(0).getItems().get(0).getActivity().getId());
        assertEquals(ordinary3.getId(),
                criteria.getParts().get(1).getItems().get(0).getActivity().getId());
    }

    @Test
    void savingAgainWithTheVersionChangesThePartsAndIncreasesTheVersion() {
        CriteriaForm first = createForm();
        first.getParts().add(part("Teoría", "50"));
        first.getParts().add(part("Prácticas", "50"));
        first.getItems().add(item(ordinary1, "100"));
        first.getItems().add(item(ordinary3, "100"));
        assertTrue(evaluationCriteriaService.saveCriteria(course, CriteriaScope.ORDINARY, first,
                true, professor));
        entityManager.flush();
        Long version = evaluationCriteriaService.getCriteria(course, CriteriaScope.ORDINARY)
                .getVersion();

        CriteriaForm second = createForm();
        second.setVersion(version);
        second.getParts().add(part("Teoría", "60"));
        second.getParts().add(part("Prácticas", "40"));
        second.getItems().add(item(ordinary2, "100"));
        second.getItems().add(item(ordinary3, "100"));

        assertTrue(evaluationCriteriaService.saveCriteria(course, CriteriaScope.ORDINARY, second,
                false, professor));
        entityManager.flush();

        EvaluationCriteria criteria = evaluationCriteriaService.getCriteria(course,
                CriteriaScope.ORDINARY);
        assertEquals(2, criteria.getCriteriaVersion());
        assertFalse(criteria.isValid());
        assertEquals(2, criteria.getParts().size());
        assertEquals("Teoría", criteria.getParts().get(0).getName());
        assertEquals(0, criteria.getParts().get(0).getWeight().compareTo(new BigDecimal("60")));
        assertEquals(ordinary2.getId(),
                criteria.getParts().get(0).getItems().get(0).getActivity().getId());
        assertEquals("Prácticas", criteria.getParts().get(1).getName());
        assertEquals(0, criteria.getParts().get(1).getWeight().compareTo(new BigDecimal("40")));
        assertEquals(ordinary3.getId(),
                criteria.getParts().get(1).getItems().get(0).getActivity().getId());
    }

    @Test
    void savingWithAnOldVersionReturnsFalse() {
        CriteriaForm first = createForm();
        first.getParts().add(part("Teoría", "100"));
        first.getItems().add(item(ordinary1, "100"));
        assertTrue(evaluationCriteriaService.saveCriteria(course, CriteriaScope.ORDINARY, first,
                true, professor));
        entityManager.flush();
        Long oldVersion = evaluationCriteriaService.getCriteria(course, CriteriaScope.ORDINARY)
                .getVersion();

        CriteriaForm second = createForm();
        second.setVersion(oldVersion);
        second.getParts().add(part("Teoría", "100"));
        second.getItems().add(item(ordinary2, "100"));
        assertTrue(evaluationCriteriaService.saveCriteria(course, CriteriaScope.ORDINARY, second,
                true, professor));
        entityManager.flush();

        CriteriaForm third = createForm();
        third.setVersion(oldVersion);
        third.getParts().add(part("Otra", "100"));
        third.getItems().add(item(ordinary3, "100"));

        assertFalse(evaluationCriteriaService.saveCriteria(course, CriteriaScope.ORDINARY, third,
                true, professor));
        EvaluationCriteria criteria = evaluationCriteriaService.getCriteria(course,
                CriteriaScope.ORDINARY);
        assertEquals(2, criteria.getCriteriaVersion());
        assertEquals("Teoría", criteria.getParts().get(0).getName());
        assertEquals(ordinary2.getId(),
                criteria.getParts().get(0).getItems().get(0).getActivity().getId());
    }

    @Test
    void getFormReturnsTheSavedPartsAndOneItemPerActivity() {
        CriteriaForm empty = evaluationCriteriaService.getForm(course, CriteriaScope.ORDINARY);
        assertEquals(2, empty.getParts().size());
        assertEquals(3, empty.getItems().size());
        assertNull(empty.getVersion());
        assertEquals(0, empty.getFailedCap().compareTo(new BigDecimal("4")));
        assertEquals(0, empty.getPresentedThreshold().compareTo(new BigDecimal("50")));

        CriteriaForm form = createForm();
        form.getParts().add(part("Teoría", "100"));
        form.getItems().add(item(ordinary1, "100"));
        assertTrue(evaluationCriteriaService.saveCriteria(course, CriteriaScope.ORDINARY, form,
                true, professor));
        entityManager.flush();

        CriteriaForm loaded = evaluationCriteriaService.getForm(course, CriteriaScope.ORDINARY);
        assertEquals(1, loaded.getParts().size());
        assertEquals(3, loaded.getItems().size());
        assertNotNull(loaded.getVersion());
        assertEquals("Teoría", loaded.getParts().get(0).getName());
        assertEquals("Teoría", loaded.getParts().get(0).getOriginalName());
        assertEquals(0, loaded.getParts().get(0).getWeight().compareTo(new BigDecimal("100")));
        assertEquals(0, loaded.getItems().get(0).getWeight().compareTo(new BigDecimal("100")));
        assertEquals(ordinary1.getId(), loaded.getItems().get(0).getActivityId());
        assertNull(loaded.getItems().get(1).getWeight());
    }

    @Test
    void getFormWithoutCriteriaUsesTheDefaultParts() {
        CriteriaForm form = evaluationCriteriaService.getForm(course, CriteriaScope.ORDINARY);

        assertEquals(2, form.getParts().size());
        assertEquals("Teoría", form.getParts().get(0).getName());
        assertEquals("Teoría", form.getParts().get(0).getOriginalName());
        assertEquals("Prácticas", form.getParts().get(1).getName());
        assertEquals("Prácticas", form.getParts().get(1).getOriginalName());
        assertNull(itemOf(form, ordinary1).getWeight());
        assertNull(itemOf(form, ordinary3).getWeight());
    }

    @Test
    void savingCriteriaWithARenamedPartMovesItsActivitiesToTheNewName() {
        CriteriaForm first = createForm();
        first.getParts().add(part("Teoría", "100"));
        first.getItems().add(item(ordinary1, "60"));
        assertTrue(evaluationCriteriaService.saveCriteria(course, CriteriaScope.ORDINARY, first,
                true, professor));
        entityManager.flush();
        Long version = evaluationCriteriaService.getCriteria(course, CriteriaScope.ORDINARY)
                .getVersion();

        CriteriaForm second = createForm();
        second.setVersion(version);
        PartForm renamed = part("Exámenes", "100");
        renamed.setOriginalName("Teoría");
        second.getParts().add(renamed);
        second.getItems().add(item(ordinary1, "60"));
        assertTrue(evaluationCriteriaService.saveCriteria(course, CriteriaScope.ORDINARY, second,
                true, professor));
        entityManager.flush();

        assertEquals("Exámenes", activitiesService.getActivity(ordinary1.getId()).getPartName());
        assertEquals("Exámenes", activitiesService.getActivity(ordinary2.getId()).getPartName());
        EvaluationCriteria criteria = evaluationCriteriaService.getCriteria(course,
                CriteriaScope.ORDINARY);
        assertEquals("Exámenes", criteria.getParts().get(0).getName());
        assertEquals(1, criteria.getParts().get(0).getItems().size());
        assertEquals(ordinary1.getId(),
                criteria.getParts().get(0).getItems().get(0).getActivity().getId());
        assertEquals(0, criteria.getParts().get(0).getItems().get(0).getWeight()
                .compareTo(new BigDecimal("60")));
    }

    @Test
    void activityUsedInTheCriteriaIsDeletedAndLeavesThemAsDraft() {
        CriteriaForm form = createForm();
        form.getParts().add(part("Teoría", "100"));
        form.getItems().add(item(ordinary1, "100"));
        assertTrue(evaluationCriteriaService.saveCriteria(course, CriteriaScope.ORDINARY, form,
                true, professor));
        entityManager.flush();

        assertNull(activitiesService.getDeleteError(ordinary1));
        assertTrue(activitiesService.deleteActivity(ordinary1));
        entityManager.flush();

        assertNull(activitiesService.getActivity(ordinary1.getId()));
        assertEquals(0, evaluationCriteriaService.countUses(ordinary1));
        assertFalse(evaluationCriteriaService.getCriteria(course, ExamCall.ORDINARY).isValid());
    }

    @Test
    void courseWithoutStudentsIsDeletedWithItsCriteria() {
        CriteriaForm form = createForm();
        form.getParts().add(part("Teoría", "100"));
        form.getItems().add(item(ordinary1, "100"));
        assertTrue(evaluationCriteriaService.saveCriteria(course, CriteriaScope.ORDINARY, form,
                true, professor));
        entityManager.flush();
        Long criteriaId = evaluationCriteriaService.getCriteria(course, CriteriaScope.ORDINARY)
                .getId();

        assertTrue(academicYearsService.deleteAcademicYear(course));
        assertFalse(evaluationCriteriaRepository.findById(criteriaId).isPresent());
        assertNull(activitiesService.getActivity(ordinary1.getId()));
    }

    private CriteriaForm createForm() {
        CriteriaForm form = new CriteriaForm();
        form.setScope(CriteriaScope.ORDINARY.name());
        form.setAction("validate");
        form.setFailedCap(new BigDecimal("4"));
        form.setPresentedThreshold(new BigDecimal("50"));
        form.setAcademicYear(course);
        return form;
    }

    private PartForm part(String name, String weight) {
        PartForm part = new PartForm();
        part.setName(name);
        part.setWeight(new BigDecimal(weight));
        return part;
    }

    private ItemForm item(Activity activity, String weight) {
        ItemForm item = new ItemForm();
        item.setActivityId(activity.getId());
        item.setWeight(new BigDecimal(weight));
        return item;
    }

    private ItemForm itemOf(CriteriaForm form, Activity activity) {
        for (ItemForm item : form.getItems()) {
            if (activity.getId().equals(item.getActivityId())) {
                return item;
            }
        }
        return null;
    }

    private Activity createActivity(String name, String partName) {
        Activity activity = new Activity(course, name, ExamCall.ORDINARY, new BigDecimal("10"));
        activity.setPartName(partName);
        return activitiesService.addActivity(activity, course);
    }

}
