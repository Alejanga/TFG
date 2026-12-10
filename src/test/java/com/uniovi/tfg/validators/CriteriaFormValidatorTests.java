package com.uniovi.tfg.validators;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BeanPropertyBindingResult;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.CriteriaScope;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.forms.CriteriaForm;
import com.uniovi.tfg.forms.ItemForm;
import com.uniovi.tfg.forms.PartForm;
import com.uniovi.tfg.services.AcademicYearsService;
import com.uniovi.tfg.services.ActivitiesService;
import com.uniovi.tfg.services.EvaluationCriteriaService;
import com.uniovi.tfg.services.SubjectsService;
import com.uniovi.tfg.services.UsersService;

import jakarta.persistence.EntityManager;

@SpringBootTest
@Transactional
class CriteriaFormValidatorTests {

    @Autowired
    private CriteriaFormValidator criteriaFormValidator;

    @Autowired
    private ActivitiesService activitiesService;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private AcademicYearsService academicYearsService;

    @Autowired
    private EvaluationCriteriaService evaluationCriteriaService;

    @Autowired
    private UsersService usersService;

    @Autowired
    private EntityManager entityManager;

    private AcademicYear course;
    private Activity ordinary1;
    private Activity ordinary2;
    private Activity ordinary3;
    private Activity extraordinary;
    private User professor;

    // Se comprueban las reglas del formulario de criterios de evaluación

    @BeforeEach
    void createCourse() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-40", "Criterios",
                null));
        course = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
        ordinary1 = createActivity("Examen 1", ExamCall.ORDINARY, "Teoría");
        ordinary2 = createActivity("Examen 2", ExamCall.ORDINARY, "Teoría");
        ordinary3 = createActivity("Examen 3", ExamCall.ORDINARY, "Prácticas");
        extraordinary = createActivity("Examen extraordinario", ExamCall.EXTRAORDINARY_JUNE,
                "Teoría");
        User user = new User("profesor.criterios", "Profesor", "De Criterios",
                "profesor.criterios@uniovi.es");
        user.setPassword("ClaveCriterios2026");
        professor = usersService.createProfessor(user);
    }

    @Test
    void draftWithPartsThatDoNotSumOneHundredHasNoErrors() {
        CriteriaForm form = createForm(CriteriaScope.ORDINARY, "draft");
        form.getParts().add(part("Teoría", "50"));
        form.getParts().add(part("Prácticas", "30"));
        form.getItems().add(item(ordinary1, "100"));
        form.getItems().add(item(ordinary2, "50"));

        assertFalse(validate(form).hasErrors());
    }

    @Test
    void validatingPartsThatSumNinetyGivesGlobalError() {
        CriteriaForm form = createForm(CriteriaScope.ORDINARY, "validate");
        form.getParts().add(part("Teoría", "50"));
        form.getParts().add(part("Prácticas", "40"));
        form.getItems().add(item(ordinary1, "100"));
        form.getItems().add(item(ordinary2, "100"));

        BeanPropertyBindingResult result = validate(form);

        assertTrue(result.hasGlobalErrors());
        assertTrue(result.getGlobalErrors().stream()
                .anyMatch(error -> "Error.criteria.parts.sum".equals(error.getCode())));
    }

    @Test
    void activitiesOfAPartThatSumEightyGiveErrorOnThatPart() {
        CriteriaForm form = createForm(CriteriaScope.ORDINARY, "validate");
        form.getParts().add(part("Teoría", "50"));
        form.getParts().add(part("Prácticas", "50"));
        form.getItems().add(item(ordinary1, "40"));
        form.getItems().add(item(ordinary2, "40"));
        form.getItems().add(item(ordinary3, "100"));

        BeanPropertyBindingResult result = validate(form);

        assertTrue(result.hasFieldErrors("parts[0].name"));
    }

    @Test
    void eachExtraordinaryCallNeedsItsOwnHundredPercent() {
        Activity may = createActivity("Examen de mayo", ExamCall.EXTRAORDINARY_MAY, "Teoría");
        CriteriaForm form = createForm(CriteriaScope.EXTRAORDINARY, "validate");
        form.getParts().add(part("Teoría", "100"));
        form.getItems().add(item(may, "80"));
        form.getItems().add(item(extraordinary, "100"));

        BeanPropertyBindingResult result = validate(form);

        assertEquals("Error.criteria.part.items.sum.call",
                result.getFieldError("parts[0].name").getCode());
    }

    @Test
    void partWithoutActivitiesHasNoErrors() {
        CriteriaForm form = createForm(CriteriaScope.ORDINARY, "validate");
        form.getParts().add(part("Teoría", "40"));
        form.getParts().add(part("Prácticas", "40"));
        form.getParts().add(part("Asistencia", "20"));
        form.getItems().add(item(ordinary1, "50"));
        form.getItems().add(item(ordinary2, "50"));
        form.getItems().add(item(ordinary3, "100"));

        assertFalse(validate(form).hasErrors());
    }

    @Test
    void twoPartsWithTheSameNameGiveError() {
        CriteriaForm form = createForm(CriteriaScope.ORDINARY, "draft");
        form.getParts().add(part("Teoría", "50"));
        form.getParts().add(part("teoría", "50"));

        BeanPropertyBindingResult result = validate(form);

        assertTrue(result.hasFieldErrors("parts[1].name"));
    }

    @Test
    void itemMinimumOverTheMaximumScoreGivesError() {
        CriteriaForm form = createForm(CriteriaScope.ORDINARY, "draft");
        form.getParts().add(part("Teoría", "100"));
        ItemForm item = item(ordinary1, "100");
        item.setMinimum(new BigDecimal("11"));
        form.getItems().add(item);

        BeanPropertyBindingResult result = validate(form);

        assertTrue(result.hasFieldErrors("items[0].minimum"));
    }

    @Test
    void keepingAPartInTheOrdinaryCallGivesError() {
        CriteriaForm form = createForm(CriteriaScope.ORDINARY, "draft");
        PartForm part = part("Teoría", "100");
        part.setKeepFromOrdinary(true);
        part.setKeepThreshold(new BigDecimal("5"));
        form.getParts().add(part);

        BeanPropertyBindingResult result = validate(form);

        assertTrue(result.hasFieldErrors("parts[0].keepFromOrdinary"));
    }

    @Test
    void keepingTeoriaInTheExtraordinaryCallNeedsTheOrdinaryPart() {
        CriteriaForm form = createForm(CriteriaScope.EXTRAORDINARY, "validate");
        PartForm part = part("Teoría", "100");
        part.setKeepFromOrdinary(true);
        part.setKeepThreshold(new BigDecimal("5"));
        form.getParts().add(part);
        form.getItems().add(item(extraordinary, "100"));

        BeanPropertyBindingResult result = validate(form);
        assertTrue(result.hasFieldErrors("parts[0].keepFromOrdinary"));

        CriteriaForm ordinaryForm = createForm(CriteriaScope.ORDINARY, "draft");
        ordinaryForm.getParts().add(part("teoría", "100"));
        ordinaryForm.getItems().add(item(ordinary1, "100"));
        assertTrue(evaluationCriteriaService.saveCriteria(course, CriteriaScope.ORDINARY,
                ordinaryForm, false, professor));
        entityManager.flush();

        result = validate(form);
        assertFalse(result.hasFieldErrors("parts[0].keepFromOrdinary"));
    }

    @Test
    void extraordinaryPartThatIsNotKeptDoesNotNeedThreshold() {
        extraordinary.setPartName("Prácticas");
        CriteriaForm form = createForm(CriteriaScope.EXTRAORDINARY, "validate");
        form.getParts().add(part("Prácticas", "100"));
        form.getItems().add(item(extraordinary, "100"));

        BeanPropertyBindingResult result = validate(form);

        assertFalse(result.hasErrors());
    }

    @Test
    void validCriteriaWithPartsOfFiftyAndFiftyHasNoErrors() {
        CriteriaForm form = createForm(CriteriaScope.ORDINARY, "validate");
        form.getParts().add(part("Teoría", "50"));
        form.getParts().add(part("Prácticas", "50"));
        form.getItems().add(item(ordinary1, "40"));
        form.getItems().add(item(ordinary2, "60"));
        form.getItems().add(item(ordinary3, "100"));

        assertFalse(validate(form).hasErrors());
    }

    @Test
    void partWithEmptyNameGivesTheEmptyError() {
        CriteriaForm form = createForm(CriteriaScope.ORDINARY, "draft");
        form.getParts().add(part("", "100"));

        BeanPropertyBindingResult result = validate(form);

        assertEquals("Error.empty", result.getFieldError("parts[0].name").getCode());
    }

    @Test
    void validatingAnActivityWithoutWeightGivesTheWeightEmptyError() {
        CriteriaForm form = createForm(CriteriaScope.ORDINARY, "validate");
        form.getParts().add(part("Teoría", "100"));
        form.getItems().add(item(ordinary1, null));

        BeanPropertyBindingResult result = validate(form);

        assertEquals("Error.criteria.item.weight.empty",
                result.getFieldError("items[0].weight").getCode());
    }

    @Test
    void savingADraftWithAnActivityWithoutWeightHasNoError() {
        CriteriaForm form = createForm(CriteriaScope.ORDINARY, "draft");
        form.getParts().add(part("Teoría", "100"));
        form.getItems().add(item(ordinary1, null));

        assertFalse(validate(form).hasErrors());
    }

    private CriteriaForm createForm(CriteriaScope scope, String action) {
        CriteriaForm form = new CriteriaForm();
        form.setScope(scope.name());
        form.setAction(action);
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
        if (weight != null) {
            item.setWeight(new BigDecimal(weight));
        }
        return item;
    }

    private Activity createActivity(String name, ExamCall examCall, String partName) {
        Activity activity = new Activity(course, name, examCall, new BigDecimal("10"));
        activity.setPartName(partName);
        return activitiesService.addActivity(activity, course);
    }

    private BeanPropertyBindingResult validate(CriteriaForm form) {
        BeanPropertyBindingResult result = new BeanPropertyBindingResult(form, "criteriaForm");
        criteriaFormValidator.validate(form, result);
        return result;
    }

}
