package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.GroupType;
import com.uniovi.tfg.entities.ImportRecord;
import com.uniovi.tfg.entities.Student;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.imports.ImportChangeType;
import com.uniovi.tfg.imports.ImportConflictException;
import com.uniovi.tfg.imports.ImportPreview;
import com.uniovi.tfg.imports.ImportRow;
import com.uniovi.tfg.imports.SiesFile;
import com.uniovi.tfg.repositories.EnrollmentsRepository;
import com.uniovi.tfg.repositories.StudentsRepository;

@SpringBootTest
@Transactional
class StudentsImportServiceTests {

    @Autowired
    private StudentsImportService studentsImportService;

    @Autowired
    private ClassGroupsService classGroupsService;

    @Autowired
    private UsersService usersService;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private AcademicYearsService academicYearsService;

    @Autowired
    private StudentsRepository studentsRepository;

    @Autowired
    private EnrollmentsRepository enrollmentsRepository;

    private AcademicYear course;
    private User importer;

    // Se prueba la importación del alumnado desde un archivo de SIES

    @BeforeEach
    void createData() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-20", "Importación", null));
        course = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
        classGroupsService.addGroup(new ClassGroup(course, "T-01", "Teoría 1", GroupType.THEORY));
        classGroupsService.addGroup(new ClassGroup(course, "PL-01", "Prácticas 1",
                GroupType.PRACTICE));
        classGroupsService.addGroup(new ClassGroup(course, "PL-02", "Prácticas 2",
                GroupType.PRACTICE));
        User user = new User("importador.prueba", "Importador", "De Prueba",
                "importador.prueba@uniovi.es");
        user.setPassword("ClaveImportador2026");
        importer = usersService.createProfessor(user);
    }

    @Test
    void threeRowsInEmptyCourseAreNewAndConfirmable() {
        SiesFile file = file("2026-2027",
                row("UO270001", "DNI9001", "Lucía", "García Fernández", "PL-01"),
                row("UO270002", "DNI9002", "Marta", "Pérez Alonso", "PL-02"),
                row("UO270003", "DNI9003", "Pablo", "Suárez Menéndez", "T-01"));

        ImportPreview preview = studentsImportService.compare(course, file, "sies.xls");

        assertEquals(3, preview.countOf(ImportChangeType.NEW));
        assertTrue(preview.isConfirmable());
    }

    @Test
    void confirmCreatesStudentsEnrollmentsAndImportRecord() {
        SiesFile file = file("2026-2027",
                row("UO270001", "DNI9001", "Lucía", "García Fernández", "T-01", "PL-01"),
                row("UO270002", "DNI9002", "Marta", "Pérez Alonso", "PL-02"));
        ImportPreview preview = studentsImportService.compare(course, file, "sies.xls");

        ImportRecord record = studentsImportService.confirm(preview, course, importer);

        Student student = studentsRepository.findByUo("UO270001");
        assertEquals("García Fernández", student.getLastName());
        Enrollment enrollment = enrollmentsRepository.findByStudentAndAcademicYear(student, course);
        assertEquals("PL-01, T-01", enrollment.getGroupCodes());
        assertEquals(2, record.getNewCount());
        assertEquals(0, record.getChangedCount());
        assertEquals(0, record.getUnchangedCount());
        assertEquals(0, record.getMissingCount());
    }

    @Test
    void comparingAgainAfterConfirmingHasNoChanges() {
        SiesFile file = file("2026-2027",
                row("UO270001", "DNI9001", "Lucía", "García Fernández", "PL-01"),
                row("UO270002", "DNI9002", "Marta", "Pérez Alonso", "PL-02"));
        studentsImportService.confirm(studentsImportService.compare(course, file, "sies.xls"),
                course, importer);

        ImportPreview preview = studentsImportService.compare(course, file, "sies.xls");

        assertEquals(0, preview.countOf(ImportChangeType.NEW));
        assertEquals(2, preview.countOf(ImportChangeType.UNCHANGED));
    }

    @Test
    void changingTheGroupIsDetectedAndSaved() {
        SiesFile firstFile = file("2026-2027",
                row("UO270001", "DNI9001", "Lucía", "García Fernández", "PL-01"));
        studentsImportService.confirm(studentsImportService.compare(course, firstFile, "sies.xls"),
                course, importer);

        SiesFile movedFile = file("2026-2027",
                row("UO270001", "DNI9001", "Lucía", "García Fernández", "PL-02"));
        ImportPreview preview = studentsImportService.compare(course, movedFile, "sies.xls");

        assertEquals(1, preview.countOf(ImportChangeType.GROUP_CHANGE));
        assertEquals("PL-01", preview.changesOf(ImportChangeType.GROUP_CHANGE).get(0)
                .getOldGroups());

        studentsImportService.confirm(preview, course, importer);

        Student student = studentsRepository.findByUo("UO270001");
        Enrollment enrollment = enrollmentsRepository.findByStudentAndAcademicYear(student, course);
        assertEquals("PL-02", enrollment.getGroupCodes());
    }

    @Test
    void groupThatDoesNotExistBlocksTheReview() {
        SiesFile file = file("2026-2027",
                row("UO270001", "DNI9001", "Lucía", "García Fernández", "PL-09"));

        ImportPreview preview = studentsImportService.compare(course, file, "sies.xls");

        assertFalse(preview.isConfirmable());
        assertTrue(preview.getMissingGroupCodes().contains("PL-09"));
    }

    @Test
    void createMissingGroupsFixesTheReview() {
        SiesFile file = file("2026-2027",
                row("UO270001", "DNI9001", "Lucía", "García Fernández", "PL-09"));
        ImportPreview preview = studentsImportService.compare(course, file, "sies.xls");

        List<String> created = studentsImportService.createMissingGroups(course, preview);
        ImportPreview updated = studentsImportService.compare(course, file, "sies.xls");

        assertTrue(created.contains("PL-09"));
        assertNotNull(classGroupsService.getGroupByCode(course, "PL-09"));
        assertTrue(updated.getMissingGroupCodes().isEmpty());
        assertTrue(updated.isConfirmable());
    }

    @Test
    void fileFromAnotherCourseCannotBeConfirmed() {
        SiesFile file = file("2025-2026",
                row("UO270001", "DNI9001", "Lucía", "García Fernández", "PL-01"));

        ImportPreview preview = studentsImportService.compare(course, file, "sies.xls");

        assertFalse(preview.isConfirmable());
    }

    @Test
    void studentMissingFromFileIsNotDeleted() {
        SiesFile firstFile = file("2026-2027",
                row("UO270001", "DNI9001", "Lucía", "García Fernández", "PL-01"),
                row("UO270002", "DNI9002", "Marta", "Pérez Alonso", "PL-02"));
        studentsImportService.confirm(studentsImportService.compare(course, firstFile, "sies.xls"),
                course, importer);

        SiesFile secondFile = file("2026-2027",
                row("UO270001", "DNI9001", "Lucía", "García Fernández", "PL-01"));
        ImportPreview preview = studentsImportService.compare(course, secondFile, "sies.xls");

        assertTrue(preview.getMissing().contains("UO270002 Pérez Alonso, Marta"));

        studentsImportService.confirm(preview, course, importer);

        Student student = studentsRepository.findByUo("UO270002");
        assertNotNull(enrollmentsRepository.findByStudentAndAcademicYear(student, course));
    }

    @Test
    void sameUoWithAnotherDniIsAnIssue() {
        SiesFile firstFile = file("2026-2027",
                row("UO270001", "DNI9001", "Lucía", "García Fernández", "PL-01"));
        studentsImportService.confirm(studentsImportService.compare(course, firstFile, "sies.xls"),
                course, importer);

        SiesFile changedFile = file("2026-2027",
                row("UO270001", "DNI9002", "Lucía", "García Fernández", "PL-01"));
        ImportPreview preview = studentsImportService.compare(course, changedFile, "sies.xls");

        assertFalse(preview.isConfirmable());
        assertEquals("DNI", preview.getIssues().get(0).getField());
    }

    @Test
    void confirmingAnOldReviewThrowsConflict() {
        SiesFile file = file("2026-2027",
                row("UO270001", "DNI9001", "Lucía", "García Fernández", "PL-01"),
                row("UO270002", "DNI9002", "Marta", "Pérez Alonso", "PL-02"));
        ImportPreview first = studentsImportService.compare(course, file, "sies.xls");
        ImportPreview second = studentsImportService.compare(course, file, "sies.xls");

        studentsImportService.confirm(second, course, importer);

        assertThrows(ImportConflictException.class,
                () -> studentsImportService.confirm(first, course, importer));
    }

    private SiesFile file(String academicYearName, ImportRow... rows) {
        SiesFile file = new SiesFile();
        file.setReadable(true);
        file.setAcademicYearName(academicYearName);
        file.setRows(List.of(rows));
        return file;
    }

    private ImportRow row(String uo, String dni, String name, String lastName, String... groups) {
        ImportRow row = new ImportRow();
        row.setUo(uo);
        row.setDni(dni);
        row.setName(name);
        row.setLastName(lastName);
        row.setEmail(uo.toLowerCase(Locale.ROOT) + "@uniovi.es");
        row.setCallsUsed(1);
        row.setEnrollmentCount(1);
        row.setGroupCodes(List.of(groups));
        return row;
    }

}
