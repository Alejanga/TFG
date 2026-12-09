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
import com.uniovi.tfg.entities.StoredFile;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.repositories.MaterialsRepository;
import com.uniovi.tfg.repositories.StoredFilesRepository;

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
    private StoredFilesRepository storedFilesRepository;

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
                MaterialType.THEORY, null);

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
        Material material = new Material(course, "Tema 1", MaterialType.THEORY, null);
        MockMultipartFile file = new MockMultipartFile("file", "tema1.pdf", "application/pdf",
                "Esto no es un PDF".getBytes(StandardCharsets.UTF_8));

        assertThrows(StorageException.class,
                () -> materialsService.addMaterial(material, course, file, professor));
        assertEquals(0, materialsService.countMaterials(course));
    }

    @Test
    void searchIgnoresAccentsAndTypeFilterExcludesOtherTypes() {
        materialsService.addMaterial(new Material(course, "Presentación de la asignatura",
                MaterialType.THEORY, null), course, pdfFile("presentacion.pdf"), professor);
        materialsService.addMaterial(new Material(course, "Guion de prácticas",
                MaterialType.PRACTICE, null), course, pdfFile("practicas.pdf"), professor);

        Page<Material> search = materialsService.searchMaterials(course, "presentacion", null,
                PageRequest.of(0, 10));
        Page<Material> theories = materialsService.searchMaterials(course, null,
                MaterialType.THEORY, PageRequest.of(0, 10));
        Page<Material> practices = materialsService.searchMaterials(course, null,
                MaterialType.PRACTICE, PageRequest.of(0, 10));

        assertEquals(1, search.getTotalElements());
        assertEquals(1, theories.getTotalElements());
        assertEquals("Presentación de la asignatura", theories.getContent().get(0).getTitle());
        assertEquals(1, practices.getTotalElements());
        assertEquals("Guion de prácticas", practices.getContent().get(0).getTitle());
    }

    @Test
    void addVersionCreatesSecondVersionAndKeepsFirstFile() {
        Material material = materialsService.addMaterial(new Material(course, "Tema 2",
                MaterialType.THEORY, null), course, pdfFile("tema2.pdf"), professor);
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
                MaterialType.THEORY, null), course, pdfFile("tema3.pdf"), professor);
        Long oldVersion = material.getVersion();
        materialsService.addVersion(material, pdfFile("tema3-v2.pdf"), null, professor);
        // La versión de la entidad solo cambia al escribir en la base de datos
        entityManager.flush();

        Material form = new Material(course, "Título nuevo", MaterialType.PRACTICE, null);
        form.setId(material.getId());
        form.setVersion(oldVersion);

        assertFalse(materialsService.updateMaterial(material.getId(), form));
        assertEquals("Tema 3", materialsService.getMaterial(material.getId()).getTitle());
    }

    @Test
    void deleteMaterialRemovesIt() {
        Material material = materialsService.addMaterial(new Material(course, "Tema 4",
                MaterialType.PRACTICE, null), course, pdfFile("tema4.pdf"), professor);

        assertTrue(materialsService.deleteMaterial(material));
        assertNull(materialsService.getMaterial(material.getId()));
    }

    @Test
    void materialReusedInAnotherCourseIsNotDeleted() {
        Material source = materialsService.addMaterial(new Material(course, "Tema 5",
                MaterialType.THEORY, null), course, pdfFile("tema5.pdf"), professor);
        MaterialVersion sourceVersion = materialsService.getVersion(source, 1);
        AcademicYear otherCourse = academicYearsService.addAcademicYear(
                new AcademicYear(course.getSubject(), 2027, 2028, LocalDate.of(2027, 9, 6),
                        LocalDate.of(2028, 7, 7)));
        Material reused = materialsService.addMaterial(new Material(otherCourse, "Tema 5",
                MaterialType.THEORY, null), otherCourse, pdfFile("tema5-reuso.pdf"), professor);
        reused.setSourceVersion(sourceVersion);
        materialsRepository.save(reused);

        assertNotNull(materialsService.getDeleteError(source));
        assertFalse(materialsService.deleteMaterial(source));
        assertNotNull(materialsService.getMaterial(source.getId()));
    }

    @Test
    void reuseMaterialsCreatesIndependentMaterialInAnotherCourse() {
        Material source = materialsService.addMaterial(new Material(course, "Tema 6",
                MaterialType.THEORY, "  Apuntes  "), course, pdfFile("tema6.pdf"), professor);
        MaterialVersion sourceVersion = materialsService.getVersion(source, 1);
        AcademicYear otherCourse = createCourse(2027);

        List<Material> created = materialsService.reuseMaterials(List.of(source), otherCourse,
                professor);

        assertEquals(1, created.size());
        Material reused = created.get(0);
        assertEquals(otherCourse.getId(), reused.getAcademicYear().getId());
        assertEquals("Tema 6", reused.getTitle());
        assertEquals(MaterialType.THEORY, reused.getType());
        assertEquals("Apuntes", reused.getDescription());
        assertEquals(1, reused.getLastVersion());
        assertEquals(sourceVersion.getId(), reused.getSourceVersion().getId());
        MaterialVersion first = materialsService.getVersion(reused, 1);
        assertEquals(sourceVersion.getFile().getId(), first.getFile().getId());
        assertEquals("Reutilizado del curso 2026-2027, versión 1", first.getComment());
    }

    @Test
    void addingVersionToReusedMaterialDoesNotChangeSource() {
        Material source = materialsService.addMaterial(new Material(course, "Tema 7",
                MaterialType.THEORY, null), course, pdfFile("tema7.pdf"), professor);
        AcademicYear otherCourse = createCourse(2027);
        Material reused = materialsService.reuseMaterials(List.of(source), otherCourse,
                professor).get(0);

        materialsService.addVersion(reused, pdfFile("tema7-v2.pdf"), null, professor);

        assertEquals(1, materialsService.getMaterial(source.getId()).getLastVersion());
        assertEquals(2, materialsService.getMaterial(reused.getId()).getLastVersion());
    }

    @Test
    void sourceCannotBeDeletedButReusedMaterialCanAndKeepsSharedFile() {
        Material source = materialsService.addMaterial(new Material(course, "Tema 9",
                MaterialType.THEORY, null), course, pdfFile("tema9.pdf"), professor);
        MaterialVersion sourceVersion = materialsService.getVersion(source, 1);
        AcademicYear otherCourse = createCourse(2027);
        Material reused = materialsService.reuseMaterials(List.of(source), otherCourse,
                professor).get(0);
        Long fileId = sourceVersion.getFile().getId();

        assertNotNull(materialsService.getDeleteError(source));
        assertFalse(materialsService.deleteMaterial(source));
        assertTrue(materialsService.deleteMaterial(materialsService.getMaterial(reused.getId())));

        assertNull(materialsService.getMaterial(reused.getId()));
        assertTrue(storedFilesRepository.findById(fileId).isPresent());
        StoredFile sourceFile = materialsService.getVersion(source, 1).getFile();
        assertEquals(fileId, sourceFile.getId());
    }

    @Test
    void reuseMaterialsCopiesTheLastVersionOfEachMaterial() {
        Material first = materialsService.addMaterial(new Material(course, "Tema 11",
                MaterialType.THEORY, null), course, pdfFile("tema11.pdf"), professor);
        Material second = materialsService.addMaterial(new Material(course, "Tema 12",
                MaterialType.THEORY, null), course, pdfFile("tema12.pdf"), professor);
        materialsService.addVersion(first, pdfFile("tema11-v2.pdf"), null, professor);
        materialsService.addVersion(first, pdfFile("tema11-v3.pdf"), null, professor);
        AcademicYear otherCourse = createCourse(2027);

        List<Material> created = materialsService.reuseMaterials(
                List.of(materialsService.getMaterial(first.getId()), second), otherCourse,
                professor);

        assertEquals(2, created.size());
        assertEquals("Tema 11", created.get(0).getTitle());
        assertEquals(3, created.get(0).getSourceVersion().getNumber());
        MaterialVersion firstVersion = materialsService.getVersion(created.get(0), 1);
        assertEquals("tema11-v3.pdf", firstVersion.getFile().getOriginalName());
        assertTrue(firstVersion.getComment().endsWith("versión 3"));
        assertEquals("Tema 12", created.get(1).getTitle());
        assertEquals(1, created.get(1).getSourceVersion().getNumber());
    }

    private AcademicYear createCourse(int startYear) {
        return academicYearsService.addAcademicYear(new AcademicYear(course.getSubject(),
                startYear, startYear + 1, LocalDate.of(startYear, 9, 7),
                LocalDate.of(startYear + 1, 7, 9)));
    }

    private MockMultipartFile pdfFile(String name) {
        return new MockMultipartFile("file", name, "application/pdf", PDF);
    }

}
