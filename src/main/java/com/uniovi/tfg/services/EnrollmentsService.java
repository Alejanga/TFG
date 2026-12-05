package com.uniovi.tfg.services;

import java.util.Comparator;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.Student;
import com.uniovi.tfg.repositories.AttendanceRecordsRepository;
import com.uniovi.tfg.repositories.EnrollmentsRepository;
import com.uniovi.tfg.repositories.EvaluationResultsRepository;
import com.uniovi.tfg.repositories.ExamReassignmentsRepository;
import com.uniovi.tfg.repositories.GradesRepository;
import com.uniovi.tfg.repositories.ScannedExamsRepository;
import com.uniovi.tfg.repositories.StudentsRepository;
import com.uniovi.tfg.util.SearchText;

@Service
public class EnrollmentsService {

    private final EnrollmentsRepository enrollmentsRepository;
    private final StudentsRepository studentsRepository;
    private final AttendanceRecordsRepository attendanceRecordsRepository;
    private final ScannedExamsRepository scannedExamsRepository;
    private final ExamReassignmentsRepository examReassignmentsRepository;
    private final GradesRepository gradesRepository;
    private final EvaluationResultsRepository evaluationResultsRepository;

    public EnrollmentsService(EnrollmentsRepository enrollmentsRepository,
            StudentsRepository studentsRepository,
            AttendanceRecordsRepository attendanceRecordsRepository,
            ScannedExamsRepository scannedExamsRepository,
            ExamReassignmentsRepository examReassignmentsRepository,
            GradesRepository gradesRepository,
            EvaluationResultsRepository evaluationResultsRepository) {
        this.enrollmentsRepository = enrollmentsRepository;
        this.studentsRepository = studentsRepository;
        this.attendanceRecordsRepository = attendanceRecordsRepository;
        this.scannedExamsRepository = scannedExamsRepository;
        this.examReassignmentsRepository = examReassignmentsRepository;
        this.gradesRepository = gradesRepository;
        this.evaluationResultsRepository = evaluationResultsRepository;
    }

    public Enrollment getEnrollment(Long id) {
        return enrollmentsRepository.findById(id).orElse(null);
    }

    public long countEnrollments(AcademicYear academicYear) {
        return enrollmentsRepository.countByAcademicYear(academicYear);
    }

    public List<Enrollment> getEnrollmentsOfAcademicYear(AcademicYear academicYear) {
        List<Enrollment> enrollments = enrollmentsRepository.findByAcademicYear(academicYear);
        enrollments.sort(Comparator
                .comparing((Enrollment enrollment) -> enrollment.getStudent().getLastName())
                .thenComparing(enrollment -> enrollment.getStudent().getName()));
        return enrollments;
    }

    public Page<Enrollment> searchEnrollments(AcademicYear academicYear, String searchText,
            ClassGroup group, String sort, Pageable pageable) {
        String text = SearchText.likePattern(searchText);
        Sort order;
        if ("uo".equals(sort)) {
            order = Sort.by("student.uo");
        } else {
            order = Sort.by("student.lastName").and(Sort.by("student.name"));
        }
        Pageable sorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), order);
        if (group == null) {
            return enrollmentsRepository.searchEnrollments(academicYear, text, sorted);
        }
        return enrollmentsRepository.searchEnrollmentsOfGroup(academicYear, text, group, sorted);
    }

    public String getDeleteError(Enrollment enrollment) {
        if (gradesRepository.countByEnrollment(enrollment) > 0) {
            return "No se puede quitar al alumno porque tiene notas en este curso.";
        }
        if (attendanceRecordsRepository.countByEnrollment(enrollment) > 0) {
            return "No se puede quitar al alumno porque tiene asistencia registrada en este curso.";
        }
        if (scannedExamsRepository.countByEnrollment(enrollment) > 0) {
            if (examReassignmentsRepository.countByEnrollment(enrollment) > 0) {
                return "No se puede quitar al alumno porque tiene exámenes archivados o correcciones de exámenes en este curso.";
            }
            return "No se puede quitar al alumno porque tiene exámenes archivados en este curso.";
        }
        if (examReassignmentsRepository.countByEnrollment(enrollment) > 0) {
            return "No se puede quitar al alumno porque tiene exámenes archivados o correcciones de exámenes en este curso.";
        }
        return null;
    }

    @Transactional
    public boolean deleteEnrollment(Enrollment enrollment) {
        if (getDeleteError(enrollment) != null) {
            return false;
        }
        Student student = enrollment.getStudent();
        boolean lastEnrollment = enrollmentsRepository.countByStudent(student) <= 1;
        // Los resultados son datos calculados que se pueden volver a obtener
        evaluationResultsRepository
                .deleteAll(evaluationResultsRepository.findByEnrollment(enrollment));
        enrollmentsRepository.delete(enrollment);
        // Si no queda matrícula en ningún curso se borra también el alumno
        if (lastEnrollment) {
            studentsRepository.delete(student);
        }
        return true;
    }

}
