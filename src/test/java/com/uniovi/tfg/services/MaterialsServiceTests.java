package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

    private AcademicYear course;
    private User professor;

    // Se prueba la incorporación de materiales y su búsqueda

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

    private MockMultipartFile pdfFile(String name) {
        return new MockMultipartFile("file", name, "application/pdf", PDF);
    }

}
