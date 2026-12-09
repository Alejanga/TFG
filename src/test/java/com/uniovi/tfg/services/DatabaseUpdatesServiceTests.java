package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Material;
import com.uniovi.tfg.entities.MaterialType;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;

import jakarta.persistence.EntityManager;

@SpringBootTest
@Transactional
class DatabaseUpdatesServiceTests {

    private static final byte[] PDF = "%PDF-1.4\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

    @Autowired
    private DatabaseUpdatesService databaseUpdatesService;

    @Autowired
    private MaterialsService materialsService;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private AcademicYearsService academicYearsService;

    @Autowired
    private UsersService usersService;

    @Autowired
    private EntityManager entityManager;

    private AcademicYear course;
    private User professor;

    // Se prueba que las actualizaciones de datos antiguos se pueden repetir sin errores

    @BeforeEach
    void createData() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-54", "Actualizaciones",
                null));
        course = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
        User user = new User("profesor.actualizaciones", "Profesor", "De Actualizaciones",
                "profesor.actualizaciones@uniovi.es");
        user.setPassword("ClaveActualizaciones2026");
        professor = usersService.createProfessor(user);
    }

    @Test
    void updatingOldDataTwiceDoesNotFailAndKeepsNewTypes() {
        Material material = materialsService.addMaterial(new Material(course, "Tema 1",
                MaterialType.THEORY, null), course,
                new MockMultipartFile("file", "tema1.pdf", "application/pdf", PDF), professor);
        entityManager.flush();

        assertDoesNotThrow(() -> databaseUpdatesService.updateOldData());
        assertDoesNotThrow(() -> databaseUpdatesService.updateOldData());
        entityManager.clear();

        assertEquals(MaterialType.THEORY,
                materialsService.getMaterial(material.getId()).getType());
    }

}
