package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Material;
import com.uniovi.tfg.entities.MaterialType;
import com.uniovi.tfg.entities.MaterialVersion;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.repositories.MaterialsRepository;

import jakarta.persistence.EntityManager;

@SpringBootTest
@Transactional
class MaterialsServiceTests {

    private static final byte[] PDF = "%PDF-1.4\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

    @Autowired
    private MaterialsService materialsService;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private AcademicYearsService academicYearsService;

    @Autowired
    private UsersService usersService;

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private MaterialsRepository materialsRepository;

    @Autowired
    private EntityManager entityManager;

    private AcademicYear course;
    private User professor;

    // Se prueba la incorporación de materiales, sus versiones y su eliminación

    @BeforeEach
    void createData() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-21", "Materiales",
                null));
        course = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
        User user = new User("profesor.materiales", "Profesor", "De Materiales",
                "profesor.materiales@uniovi.es");
        user.setPassword("ClaveMateriales2026");
        professor = usersService.createProfessor(user);
    }

    @Test
    void addedMaterialHasFirstVersionAndAuthor() {
        Material material = new Material(course, "Presentación de la asignatura",
                MaterialType.SLIDES, null);

        material = materialsService.addMaterial(material, course, pdfFile("tema1.pdf"),
                professor);

        assertEquals(1, material.getLastVersion());
        List<MaterialVersion> versions = materialsService.getVersions(material);
        assertEquals(1, versions.size());
        assertEquals(1, versions.get(0).getNumber());
        assertEquals("tema1.pdf", versions.get(0).getFile().getOriginalName());
        assertEquals(professor.getId(), versions.get(0).getUploadedBy().getId());
    }

    @Test
    void fileWithPdfNameButTextContentIsRejected() {
        Material material = new Material(course, "Tema 1", MaterialType.SLIDES, null);
        MockMultipartFile file = new MockMultipartFile("file", "tema1.pdf", "application/pdf",
                "Esto no es un PDF".getBytes(StandardCharsets.UTF_8));

        assertThrows(StorageException.class,
                () -> materialsService.addMaterial(material, course, file, professor));
        assertEquals(0, materialsService.countMaterials(course));
    }

    @Test
    void searchIgnoresAccentsAndTypeFilterExcludesOtherTypes() {
        materialsService.addMaterial(new Material(course, "Presentación de la asignatura",
                MaterialType.SLIDES, null), course, pdfFile("presentacion.pdf"), professor);

        Page<Material> search = materialsService.searchMaterials(course, "presentacion", null,
                PageRequest.of(0, 10));
        Page<Material> scripts = materialsService.searchMaterials(course, null,
                MaterialType.SCRIPT, PageRequest.of(0, 10));

        assertEquals(1, search.getTotalElements());
        assertTrue(scripts.isEmpty());
    }

    @Test
    void addVersionCreatesSecondVersionAndKeepsFirstFile() {
        Material material = materialsService.addMaterial(new Material(course, "Tema 2",
                MaterialType.SLIDES, null), course, pdfFile("tema2.pdf"), professor);
        MaterialVersion first = materialsService.getVersion(material, 1);

        MaterialVersion second = materialsService.addVersion(material, pdfFile("tema2-v2.pdf"),
                "  Correcciones  ", professor);

        assertEquals(2, second.getNumber());
        assertEquals("Correcciones", second.getComment());
        Material stored = materialsService.getMaterial(material.getId());
        assertEquals(2, stored.getLastVersion());
        List<MaterialVersion> versions = materialsService.getVersions(stored);
        assertEquals(2, versions.size());
        assertNotNull(fileStorageService.getResource(first.getFile()));
    }

    @Test
    void updateMaterialWithOldVersionDoesNotChangeTitle() {
        Material material = materialsService.addMaterial(new Material(course, "Tema 3",
                MaterialType.SLIDES, null), course, pdfFile("tema3.pdf"), professor);
        Long oldVersion = material.getVersion();
        materialsService.addVersion(material, pdfFile("tema3-v2.pdf"), null, professor);
        // La versión de la entidad solo cambia al escribir en la base de datos
        entityManager.flush();

        Material form = new Material(course, "Título nuevo", MaterialType.OTHER, null);
        form.setId(material.getId());
        form.setVersion(oldVersion);

        assertFalse(materialsService.updateMaterial(material.getId(), form));
        assertEquals("Tema 3", materialsService.getMaterial(material.getId()).getTitle());
    }

    @Test
    void deleteMaterialRemovesIt() {
        Material material = materialsService.addMaterial(new Material(course, "Tema 4",
                MaterialType.SCRIPT, null), course, pdfFile("tema4.pdf"), professor);

        assertTrue(materialsService.deleteMaterial(material));
        assertNull(materialsService.getMaterial(material.getId()));
    }

    @Test
    void materialReusedInAnotherCourseIsNotDeleted() {
        Material source = materialsService.addMaterial(new Material(course, "Tema 5",
                MaterialType.SLIDES, null), course, pdfFile("tema5.pdf"), professor);
        MaterialVersion sourceVersion = materialsService.getVersion(source, 1);
        AcademicYear otherCourse = academicYearsService.addAcademicYear(
                new AcademicYear(course.getSubject(), 2027, 2028, LocalDate.of(2027, 9, 6),
                        LocalDate.of(2028, 7, 7)));
        Material reused = materialsService.addMaterial(new Material(otherCourse, "Tema 5",
                MaterialType.SLIDES, null), otherCourse, pdfFile("tema5-reuso.pdf"), professor);
        reused.setSourceVersion(sourceVersion);
        materialsRepository.save(reused);

        assertNotNull(materialsService.getDeleteError(source));
        assertFalse(materialsService.deleteMaterial(source));
        assertNotNull(materialsService.getMaterial(source.getId()));
    }

    private MockMultipartFile pdfFile(String name) {
        return new MockMultipartFile("file", name, "application/pdf", PDF);
    }

}
