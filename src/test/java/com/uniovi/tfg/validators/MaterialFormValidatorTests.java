package com.uniovi.tfg.validators;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BeanPropertyBindingResult;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Material;
import com.uniovi.tfg.entities.MaterialType;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.services.AcademicYearsService;
import com.uniovi.tfg.services.MaterialsService;
import com.uniovi.tfg.services.SubjectsService;
import com.uniovi.tfg.services.UsersService;

@SpringBootTest
@Transactional
class MaterialFormValidatorTests {

    private static final byte[] PDF = "%PDF-1.4\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

    @Autowired
    private MaterialFormValidator materialFormValidator;

    @Autowired
    private MaterialsService materialsService;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private AcademicYearsService academicYearsService;

    @Autowired
    private UsersService usersService;

    private AcademicYear course;
    private User professor;

    // Se comprueban las reglas del formulario de materiales

    @BeforeEach
    void createData() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-22", "Materiales",
                null));
        course = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
        User user = new User("profesor.validador", "Profesor", "Validador",
                "profesor.validador@uniovi.es");
        user.setPassword("ClaveValidador2026");
        professor = usersService.createProfessor(user);
    }

    @Test
    void emptyTitleIsRejected() {
        BeanPropertyBindingResult result = validate(
                new Material(course, "   ", MaterialType.THEORY, null));

        assertTrue(result.hasFieldErrors("title"));
    }

    @Test
    void titleWithTwoHundredOneCharactersIsRejected() {
        BeanPropertyBindingResult result = validate(
                new Material(course, "A".repeat(201), MaterialType.THEORY, null));

        assertTrue(result.hasFieldErrors("title"));
    }

    @Test
    void nullTypeIsRejected() {
        BeanPropertyBindingResult result = validate(
                new Material(course, "Tema 1", null, null));

        assertTrue(result.hasFieldErrors("type"));
    }

    @Test
    void existingTitleInSameCourseInAnotherCaseIsRejected() {
        save("Presentación de la asignatura");
        BeanPropertyBindingResult result = validate(new Material(course,
                " presentación de la asignatura ", MaterialType.PRACTICE, null));

        assertTrue(result.hasFieldErrors("title"));
    }

    @Test
    void sameTitleInAnotherCourseIsAccepted() {
        AcademicYear otherCourse = academicYearsService.addAcademicYear(new AcademicYear(
                course.getSubject(), 2025, 2026, LocalDate.of(2025, 9, 8),
                LocalDate.of(2026, 7, 10)));
        saveIn(otherCourse, "Presentación de la asignatura");

        BeanPropertyBindingResult result = validate(new Material(course,
                "Presentación de la asignatura", MaterialType.THEORY, null));

        assertFalse(result.hasErrors());
    }

    private void save(String title) {
        saveIn(course, title);
    }

    private void saveIn(AcademicYear academicYear, String title) {
        MockMultipartFile file = new MockMultipartFile("file", "tema.pdf", "application/pdf",
                PDF);
        materialsService.addMaterial(
                new Material(academicYear, title, MaterialType.THEORY, null), academicYear, file,
                professor);
    }

    private BeanPropertyBindingResult validate(Material material) {
        BeanPropertyBindingResult result = new BeanPropertyBindingResult(material, "material");
        materialFormValidator.validate(material, result);
        return result;
    }

}
