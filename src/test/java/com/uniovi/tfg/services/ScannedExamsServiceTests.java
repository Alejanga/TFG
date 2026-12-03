package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.ScannedExam;
import com.uniovi.tfg.entities.ScannedExamVersion;
import com.uniovi.tfg.entities.Student;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.repositories.EnrollmentsRepository;
import com.uniovi.tfg.repositories.StudentsRepository;

@SpringBootTest
@Transactional
class ScannedExamsServiceTests {

    private static final byte[] PDF = "%PDF-1.4\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] PNG = new byte[] { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A,
            0x0A };
    private static final byte[] DOCX = new byte[] { 'P', 'K', 0x03, 0x04 };

    @Autowired
    private ScannedExamsService scannedExamsService;

    @Autowired
    private ActivitiesService activitiesService;

    @Autowired
    private EnrollmentsService enrollmentsService;

    @Autowired
    private AcademicYearsService academicYearsService;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private UsersService usersService;

    @Autowired
    private StudentsRepository studentsRepository;

    @Autowired
    private EnrollmentsRepository enrollmentsRepository;

    private AcademicYear course;
    private User professor;
    private Enrollment enrollment;

    // Se prueba el archivo de exámenes escaneados y sus versiones

    @BeforeEach
    void createData() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-26", "Escaneados",
                null));
        course = academicYearsService.addAcademicYear(new AcademicYear(subject, 2026, 2027,
                LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
        User user = new User("profesor.escaneados", "Profesor", "De Escaneados",
                "profesor.escaneados@uniovi.es");
        user.setPassword("ClaveEscaneados2026");
        professor = usersService.createProfessor(user);
        Student student = studentsRepository.save(new Student("UO280026", "DNI8026", "Lucía",
                "García Fernández", "uo280026@uniovi.es"));
        enrollment = enrollmentsRepository.save(new Enrollment(student, course));
    }

    @Test
    void archivingPdfCreatesScanWithFirstVersion() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY);

        ScannedExamVersion version = scannedExamsService.archiveScannedExam(activity, enrollment,
                pdfFile("examen.pdf"), professor);

        assertEquals(1, version.getNumber());
        assertEquals("examen.pdf", version.getFile().getOriginalName());
        assertEquals(professor.getId(), version.getUploadedBy().getId());
        ScannedExam scannedExam = scannedExamsService
                .getScannedExam(version.getScannedExam().getId());
        assertEquals(activity.getId(), scannedExam.getActivity().getId());
        assertEquals(enrollment.getId(), scannedExam.getEnrollment().getId());
        assertEquals(1, scannedExam.getLastVersion());
        assertEquals(1, scannedExamsService.getVersions(scannedExam).size());
    }

    @Test
    void archivingSecondFileCreatesSecondVersionAndKeepsFirst() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY);
        scannedExamsService.archiveScannedExam(activity, enrollment, pdfFile("examen.pdf"),
                professor);

        ScannedExamVersion second = scannedExamsService.archiveScannedExam(activity, enrollment,
                pngFile("examen-v2.png"), professor);

        assertEquals(2, second.getNumber());
        List<ScannedExam> scans = scannedExamsService.getScannedExams(activity);
        assertEquals(1, scans.size());
        assertEquals(2, scans.get(0).getLastVersion());
        assertEquals(2, scannedExamsService.getVersions(scans.get(0)).size());
        assertNotNull(scannedExamsService.getVersion(scans.get(0), 1));
    }

    @Test
    void docxIsRejectedAndNothingIsCreated() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY);
        MockMultipartFile file = new MockMultipartFile("file", "examen.docx",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document", DOCX);

        assertThrows(StorageException.class, () -> scannedExamsService
                .archiveScannedExam(activity, enrollment, file, professor));
        assertEquals(0, scannedExamsService.countScannedExams(activity));
    }

    @Test
    void enrollmentFromAnotherCourseIsRejected() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY);
        AcademicYear otherCourse = academicYearsService.addAcademicYear(new AcademicYear(
                course.getSubject(), 2027, 2028, LocalDate.of(2027, 9, 6),
                LocalDate.of(2028, 7, 7)));
        Student student = studentsRepository.save(new Student("UO280027", "DNI8027", "Marta",
                "Pérez Alonso", "uo280027@uniovi.es"));
        Enrollment otherEnrollment = enrollmentsRepository
                .save(new Enrollment(student, otherCourse));

        assertThrows(IllegalArgumentException.class, () -> scannedExamsService
                .archiveScannedExam(activity, otherEnrollment, pdfFile("examen.pdf"), professor));
    }

    @Test
    void studentWithScanCannotBeRemovedAndActivityCannotBeDeleted() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY);
        scannedExamsService.archiveScannedExam(activity, enrollment, pdfFile("examen.pdf"),
                professor);

        assertNotNull(enrollmentsService.getDeleteError(enrollment));
        assertFalse(enrollmentsService.deleteEnrollment(enrollment));
        assertNotNull(activitiesService.getDeleteError(activity));
        assertFalse(activitiesService.deleteActivity(activity));
    }

    @Test
    void searchFiltersByExamCallAndEnrollment() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY);
        scannedExamsService.archiveScannedExam(activity, enrollment, pdfFile("examen.pdf"),
                professor);

        Page<ScannedExam> extraordinary = scannedExamsService.searchScannedExams(course,
                ExamCall.EXTRAORDINARY, null, null, PageRequest.of(0, 10));
        Page<ScannedExam> ofEnrollment = scannedExamsService.searchScannedExams(course, null, null,
                enrollment, PageRequest.of(0, 10));

        assertTrue(extraordinary.getContent().isEmpty());
        assertEquals(1, ofEnrollment.getContent().size());
        assertEquals(activity.getId(), ofEnrollment.getContent().get(0).getActivity().getId());
    }

    private Activity createActivity(String name, ExamCall examCall) {
        return activitiesService.addActivity(new Activity(course, name, examCall,
                new BigDecimal("10")), course);
    }

    private MockMultipartFile pdfFile(String name) {
        return new MockMultipartFile("file", name, "application/pdf", PDF);
    }

    private MockMultipartFile pngFile(String name) {
        return new MockMultipartFile("file", name, "image/png", PNG);
    }

}
