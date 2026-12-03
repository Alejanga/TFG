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
import com.uniovi.tfg.forms.MaterialReuseForm;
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
    private TeacherAssignmentsService teacherAssignmentsService;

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

    @Test
    void reusedVersionCreatesIndependentMaterialInAnotherCourse() {
        Material source = materialsService.addMaterial(new Material(course, "Tema 6",
                MaterialType.SLIDES, null), course, pdfFile("tema6.pdf"), professor);
        MaterialVersion sourceVersion = materialsService.getVersion(source, 1);
        AcademicYear otherCourse = createCourse(2027);
        MaterialReuseForm form = new MaterialReuseForm();
        form.setTitle("  Tema 6  ");
        form.setType(MaterialType.SCRIPT);
        form.setDescription("  Apuntes  ");

        Material reused = materialsService.reuseVersion(sourceVersion, otherCourse, form,
                professor);

        assertEquals(otherCourse.getId(), reused.getAcademicYear().getId());
        assertEquals("Tema 6", reused.getTitle());
        assertEquals(MaterialType.SCRIPT, reused.getType());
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
                MaterialType.SLIDES, null), course, pdfFile("tema7.pdf"), professor);
        MaterialVersion sourceVersion = materialsService.getVersion(source, 1);
        AcademicYear otherCourse = createCourse(2027);
        MaterialReuseForm form = reuseForm("Tema 7");
        Material reused = materialsService.reuseVersion(sourceVersion, otherCourse, form,
                professor);

        materialsService.addVersion(reused, pdfFile("tema7-v2.pdf"), null, professor);

        assertEquals(1, materialsService.getMaterial(source.getId()).getLastVersion());
        assertEquals(2, materialsService.getMaterial(reused.getId()).getLastVersion());
    }

    @Test
    void isAlreadyReusedOnlyForTheTargetCourse() {
        Material source = materialsService.addMaterial(new Material(course, "Tema 8",
                MaterialType.SLIDES, null), course, pdfFile("tema8.pdf"), professor);
        MaterialVersion sourceVersion = materialsService.getVersion(source, 1);
        AcademicYear otherCourse = createCourse(2027);
        AcademicYear thirdCourse = createCourse(2028);
        assertFalse(materialsService.isAlreadyReused(sourceVersion, otherCourse));

        materialsService.reuseVersion(sourceVersion, otherCourse, reuseForm("Tema 8"),
                professor);

        assertTrue(materialsService.isAlreadyReused(sourceVersion, otherCourse));
        assertFalse(materialsService.isAlreadyReused(sourceVersion, thirdCourse));
    }

    @Test
    void sourceCannotBeDeletedButReusedMaterialCanAndKeepsSharedFile() {
        Material source = materialsService.addMaterial(new Material(course, "Tema 9",
                MaterialType.SLIDES, null), course, pdfFile("tema9.pdf"), professor);
        MaterialVersion sourceVersion = materialsService.getVersion(source, 1);
        AcademicYear otherCourse = createCourse(2027);
        Material reused = materialsService.reuseVersion(sourceVersion, otherCourse,
                reuseForm("Tema 9"), professor);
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
    void reuseTargetsOnlyIncludeAssignedCourses() {
        Material source = materialsService.addMaterial(new Material(course, "Tema 10",
                MaterialType.SLIDES, null), course, pdfFile("tema10.pdf"), professor);
        AcademicYear otherCourse = createCourse(2027);
        teacherAssignmentsService.assignProfessor(professor, course);

        assertTrue(materialsService.getReuseTargets(source, professor).isEmpty());

        teacherAssignmentsService.assignProfessor(professor, otherCourse);

        List<AcademicYear> targets = materialsService.getReuseTargets(source, professor);
        assertEquals(1, targets.size());
        assertEquals(otherCourse.getId(), targets.get(0).getId());
    }

    private AcademicYear createCourse(int startYear) {
        return academicYearsService.addAcademicYear(new AcademicYear(course.getSubject(),
                startYear, startYear + 1, LocalDate.of(startYear, 9, 7),
                LocalDate.of(startYear + 1, 7, 9)));
    }

    private MaterialReuseForm reuseForm(String title) {
        MaterialReuseForm form = new MaterialReuseForm();
        form.setTitle(title);
        form.setType(MaterialType.SLIDES);
        return form;
    }

    private MockMultipartFile pdfFile(String name) {
        return new MockMultipartFile("file", name, "application/pdf", PDF);
    }

}
