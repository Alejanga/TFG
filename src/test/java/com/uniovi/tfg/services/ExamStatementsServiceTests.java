package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.ExamStatement;
import com.uniovi.tfg.entities.ExamStatementVersion;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;

@SpringBootTest
@Transactional
class ExamStatementsServiceTests {

    private static final byte[] PDF = "%PDF-1.4\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] PNG = new byte[] { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A,
            0x0A };

    @Autowired
    private ExamStatementsService examStatementsService;

    @Autowired
    private ActivitiesService activitiesService;

    @Autowired
    private AcademicYearsService academicYearsService;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private UsersService usersService;

    private AcademicYear course;
    private User professor;

    // Se prueba el archivo de enunciados de examen y sus versiones

    @BeforeEach
    void createData() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-25", "Enunciados",
                null));
        course = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
        User user = new User("profesor.enunciados", "Profesor", "De Enunciados",
                "profesor.enunciados@uniovi.es");
        user.setPassword("ClaveEnunciados2026");
        professor = usersService.createProfessor(user);
    }

    @Test
    void archivingPdfCreatesStatementWithFirstVersion() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY);

        ExamStatementVersion version = examStatementsService.archiveStatement(activity,
                "  Examen final  ", pdfFile("examen.pdf"), professor);

        assertEquals(1, version.getNumber());
        assertEquals("examen.pdf", version.getFile().getOriginalName());
        assertEquals(professor.getId(), version.getUploadedBy().getId());
        ExamStatement statement = examStatementsService
                .getStatement(version.getStatement().getId());
        assertEquals("Examen final", statement.getTitle());
        assertEquals(1, statement.getLastVersion());
        assertEquals(1, examStatementsService.getVersions(statement).size());
    }

    @Test
    void sameTitleWithDifferentCaseCreatesSecondVersionAndKeepsFirst() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY);
        examStatementsService.archiveStatement(activity, "Examen final", pdfFile("examen.pdf"),
                professor);

        ExamStatementVersion second = examStatementsService.archiveStatement(activity,
                "  eXaMeN FINAL  ", pdfFile("examen-v2.pdf"), professor);

        assertEquals(2, second.getNumber());
        List<ExamStatement> statements = examStatementsService.getStatements(activity);
        assertEquals(1, statements.size());
        assertEquals(2, statements.get(0).getLastVersion());
        assertEquals(2, examStatementsService.getVersions(statements.get(0)).size());
        assertNotNull(examStatementsService.getVersion(statements.get(0), 1));
    }

    @Test
    void pngIsRejectedAndNothingIsCreated() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY);
        MockMultipartFile file = new MockMultipartFile("file", "examen.png", "image/png", PNG);

        assertThrows(StorageException.class, () -> examStatementsService
                .archiveStatement(activity, "Examen final", file, professor));
        assertEquals(0, examStatementsService.countStatements(activity));
    }

    @Test
    void activityWithStatementCannotBeDeletedUntilStatementIsDeleted() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY);
        ExamStatementVersion version = examStatementsService.archiveStatement(activity,
                "Examen final", pdfFile("examen.pdf"), professor);

        assertNotNull(activitiesService.getDeleteError(activity));
        assertFalse(activitiesService.deleteActivity(activity));

        examStatementsService.deleteStatement(
                examStatementsService.getStatement(version.getStatement().getId()));

        assertNull(activitiesService.getDeleteError(activity));
        assertTrue(activitiesService.deleteActivity(activity));
    }

    @Test
    void courseWithStatementIsNotDeleted() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY);
        examStatementsService.archiveStatement(activity, "Examen final", pdfFile("examen.pdf"),
                professor);

        assertFalse(academicYearsService.deleteAcademicYear(course));
        assertNotNull(academicYearsService.getAcademicYear(course.getId()));
    }

    @Test
    void extraordinaryCallFilterExcludesOrdinaryStatements() {
        Activity ordinary = createActivity("Examen ordinaria", ExamCall.ORDINARY);
        Activity extraordinary = createActivity("Examen extraordinaria",
                ExamCall.EXTRAORDINARY_JUNE);
        examStatementsService.archiveStatement(ordinary, "Examen ordinaria",
                pdfFile("ordinaria.pdf"), professor);
        examStatementsService.archiveStatement(extraordinary, "Examen extraordinaria",
                pdfFile("extraordinaria.pdf"), professor);

        List<ExamStatement> statements = examStatementsService.getStatements(course,
                ExamCall.EXTRAORDINARY_JUNE, null);

        assertEquals(1, statements.size());
        assertEquals(extraordinary.getId(), statements.get(0).getActivity().getId());
    }

    private Activity createActivity(String name, ExamCall examCall) {
        return activitiesService.addActivity(new Activity(course, name, examCall,
                new BigDecimal("10")), course);
    }

    private MockMultipartFile pdfFile(String name) {
        return new MockMultipartFile("file", name, "application/pdf", PDF);
    }

}
