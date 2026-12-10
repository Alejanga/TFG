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
import com.uniovi.tfg.entities.ExamReassignment;
import com.uniovi.tfg.entities.ScannedExam;
import com.uniovi.tfg.entities.ScannedExamVersion;
import com.uniovi.tfg.entities.Student;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.repositories.EnrollmentsRepository;
import com.uniovi.tfg.repositories.StudentsRepository;

import jakarta.persistence.EntityManager;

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

    @Autowired
    private EntityManager entityManager;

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
                ExamCall.EXTRAORDINARY_JUNE, null, null, PageRequest.of(0, 10));
        Page<ScannedExam> ofEnrollment = scannedExamsService.searchScannedExams(course, null, null,
                enrollment, PageRequest.of(0, 10));

        assertTrue(extraordinary.getContent().isEmpty());
        assertEquals(1, ofEnrollment.getContent().size());
        assertEquals(activity.getId(), ofEnrollment.getContent().get(0).getActivity().getId());
    }

    @Test
    void movingExamToAnotherStudentChangesEnrollmentAndKeepsVersions() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY);
        ScannedExamVersion version = scannedExamsService.archiveScannedExam(activity, enrollment,
                pdfFile("examen.pdf"), professor);
        entityManager.flush();
        ScannedExam scannedExam = version.getScannedExam();
        Long fileId = version.getFile().getId();
        Enrollment other = createEnrollment("UO280028", "DNI8028", "Marta", "Pérez Alonso");

        assertTrue(scannedExamsService.moveScannedExam(scannedExam.getId(),
                scannedExam.getVersion(), activity, other, professor));

        ScannedExam moved = scannedExamsService.getScannedExam(scannedExam.getId());
        assertEquals(other.getId(), moved.getEnrollment().getId());
        assertEquals(activity.getId(), moved.getActivity().getId());
        List<ExamReassignment> reassignments = scannedExamsService.getReassignments(moved);
        assertEquals(1, reassignments.size());
        ExamReassignment reassignment = reassignments.get(0);
        assertEquals(enrollment.getId(), reassignment.getPreviousEnrollment().getId());
        assertEquals(other.getId(), reassignment.getNewEnrollment().getId());
        assertEquals(activity.getId(), reassignment.getPreviousActivity().getId());
        assertEquals(activity.getId(), reassignment.getNewActivity().getId());
        assertEquals(professor.getId(), reassignment.getChangedBy().getId());
        assertEquals(1, moved.getLastVersion());
        assertEquals(fileId, scannedExamsService.getVersion(moved, 1).getFile().getId());
    }

    @Test
    void movingToAnAssociationWithAnotherExamIsRejected() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY);
        Activity otherActivity = createActivity("Examen parcial", ExamCall.EXTRAORDINARY_JUNE);
        Enrollment other = createEnrollment("UO280028", "DNI8028", "Marta", "Pérez Alonso");
        ScannedExam scannedExam = scannedExamsService
                .archiveScannedExam(activity, enrollment, pdfFile("examen.pdf"), professor)
                .getScannedExam();
        scannedExamsService.archiveScannedExam(otherActivity, other, pdfFile("otro.pdf"),
                professor);
        entityManager.flush();

        assertTrue(scannedExamsService.getMoveError(scannedExam, otherActivity, other)
                .contains("Ya hay un examen subido"));
        assertFalse(scannedExamsService.moveScannedExam(scannedExam.getId(),
                scannedExam.getVersion(), otherActivity, other, professor));

        ScannedExam stored = scannedExamsService.getScannedExam(scannedExam.getId());
        assertEquals(activity.getId(), stored.getActivity().getId());
        assertEquals(enrollment.getId(), stored.getEnrollment().getId());
        assertTrue(scannedExamsService.getReassignments(stored).isEmpty());
    }

    @Test
    void movingToAnActivityOfAnotherCourseIsRejected() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY);
        ScannedExam scannedExam = scannedExamsService
                .archiveScannedExam(activity, enrollment, pdfFile("examen.pdf"), professor)
                .getScannedExam();
        entityManager.flush();
        AcademicYear otherCourse = academicYearsService.addAcademicYear(new AcademicYear(
                course.getSubject(), 2027, 2028, LocalDate.of(2027, 9, 6),
                LocalDate.of(2028, 7, 7)));
        Activity otherActivity = activitiesService.addActivity(new Activity(otherCourse,
                "Examen final", ExamCall.ORDINARY, new BigDecimal("10")), otherCourse);

        assertTrue(scannedExamsService.getMoveError(scannedExam, otherActivity, enrollment)
                .contains("mismo curso"));
        assertFalse(scannedExamsService.moveScannedExam(scannedExam.getId(),
                scannedExam.getVersion(), otherActivity, enrollment, professor));
    }

    @Test
    void movingWithAnOldVersionIsRejected() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY);
        Enrollment other = createEnrollment("UO280028", "DNI8028", "Marta", "Pérez Alonso");
        ScannedExam scannedExam = scannedExamsService
                .archiveScannedExam(activity, enrollment, pdfFile("examen.pdf"), professor)
                .getScannedExam();
        entityManager.flush();
        Long oldVersion = scannedExam.getVersion();
        assertTrue(scannedExamsService.moveScannedExam(scannedExam.getId(), oldVersion, activity,
                other, professor));
        entityManager.flush();

        assertFalse(scannedExamsService.moveScannedExam(scannedExam.getId(), oldVersion, activity,
                enrollment, professor));
        assertEquals(other.getId(),
                scannedExamsService.getScannedExam(scannedExam.getId()).getEnrollment().getId());
    }

    @Test
    void movingToTheSameAssociationDoesNothing() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY);
        ScannedExam scannedExam = scannedExamsService
                .archiveScannedExam(activity, enrollment, pdfFile("examen.pdf"), professor)
                .getScannedExam();
        entityManager.flush();

        assertTrue(scannedExamsService.moveScannedExam(scannedExam.getId(),
                scannedExam.getVersion(), activity, enrollment, professor));
        assertTrue(scannedExamsService.getReassignments(scannedExam).isEmpty());
    }

    @Test
    void previousStudentCannotBeRemovedAfterMovingTheExam() {
        Activity activity = createActivity("Examen final", ExamCall.ORDINARY);
        Enrollment other = createEnrollment("UO280028", "DNI8028", "Marta", "Pérez Alonso");
        ScannedExam scannedExam = scannedExamsService
                .archiveScannedExam(activity, enrollment, pdfFile("examen.pdf"), professor)
                .getScannedExam();
        entityManager.flush();

        assertTrue(scannedExamsService.moveScannedExam(scannedExam.getId(),
                scannedExam.getVersion(), activity, other, professor));
        entityManager.flush();

        assertNotNull(enrollmentsService.getDeleteError(enrollment));
    }

    private Activity createActivity(String name, ExamCall examCall) {
        return activitiesService.addActivity(new Activity(course, name, examCall,
                new BigDecimal("10")), course);
    }

    private Enrollment createEnrollment(String uo, String dni, String name, String lastName) {
        Student student = studentsRepository
                .save(new Student(uo, dni, name, lastName, uo.toLowerCase() + "@uniovi.es"));
        return enrollmentsRepository.save(new Enrollment(student, course));
    }

    private MockMultipartFile pdfFile(String name) {
        return new MockMultipartFile("file", name, "application/pdf", PDF);
    }

    private MockMultipartFile pngFile(String name) {
        return new MockMultipartFile("file", name, "image/png", PNG);
    }

}
