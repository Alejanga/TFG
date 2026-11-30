package com.uniovi.tfg.services;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.GroupType;
import com.uniovi.tfg.entities.ImportRecord;
import com.uniovi.tfg.entities.Student;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.imports.ImportChange;
import com.uniovi.tfg.imports.ImportChangeType;
import com.uniovi.tfg.imports.ImportConflictException;
import com.uniovi.tfg.imports.ImportIssue;
import com.uniovi.tfg.imports.ImportPreview;
import com.uniovi.tfg.imports.ImportRow;
import com.uniovi.tfg.imports.SiesFile;
import com.uniovi.tfg.repositories.EnrollmentsRepository;
import com.uniovi.tfg.repositories.ImportRecordsRepository;
import com.uniovi.tfg.repositories.StudentsRepository;

@Service
public class StudentsImportService {

    private final StudentsRepository studentsRepository;
    private final EnrollmentsRepository enrollmentsRepository;
    private final ImportRecordsRepository importRecordsRepository;
    private final ClassGroupsService classGroupsService;

    public StudentsImportService(StudentsRepository studentsRepository,
            EnrollmentsRepository enrollmentsRepository,
            ImportRecordsRepository importRecordsRepository,
            ClassGroupsService classGroupsService) {
        this.studentsRepository = studentsRepository;
        this.enrollmentsRepository = enrollmentsRepository;
        this.importRecordsRepository = importRecordsRepository;
        this.classGroupsService = classGroupsService;
    }

    public ImportPreview compare(AcademicYear academicYear, SiesFile file, String fileName) {
        ImportPreview preview = new ImportPreview();
        preview.setAcademicYearId(academicYear.getId());
        preview.setFileName(fileName);
        preview.setFile(file);
        preview.getIssues().addAll(file.getIssues());
        if (!file.isReadable()) {
            return preview;
        }

        if (file.getAcademicYearName() != null
                && !file.getAcademicYearName().trim().equals(academicYear.getName())) {
            preview.getIssues().add(new ImportIssue(null, null,
                    "El archivo es del curso " + file.getAcademicYearName()
                            + " y el curso activo es " + academicYear.getName() + "."));
        }
        if (file.getSubjectName() != null
                && !normalize(file.getSubjectName()).equals(
                        normalize(academicYear.getSubject().getName()))) {
            preview.getWarnings().add("El archivo es de la asignatura " + file.getSubjectName()
                    + " y el curso activo es de " + academicYear.getSubject().getName()
                    + ". Comprueba que es el archivo correcto.");
        }

        for (ImportRow row : file.getRows()) {
            boolean missingGroup = false;
            for (String code : row.getGroupCodes()) {
                if (classGroupsService.getGroupByCode(academicYear, code) == null) {
                    preview.getMissingGroupCodes().add(code);
                    missingGroup = true;
                }
            }
            if (missingGroup) {
                continue;
            }

            Student student = studentsRepository.findByUo(row.getUo());
            if (student != null && student.getDni() != null
                    && !student.getDni().equalsIgnoreCase(row.getDni())) {
                preview.getIssues().add(new ImportIssue(row.getRowNumber(), "DNI",
                        "El DNI no coincide con el que hay guardado para " + row.getUo() + "."));
                continue;
            }
            if (student == null) {
                Student other = studentsRepository.findByDni(row.getDni());
                if (other != null) {
                    preview.getIssues().add(new ImportIssue(row.getRowNumber(), "DNI",
                            "Ese DNI ya pertenece al alumno " + other.getUo() + "."));
                    continue;
                }
            }

            String newGroups = joinCodes(row.getGroupCodes());
            Enrollment enrollment = student == null ? null
                    : enrollmentsRepository.findByStudentAndAcademicYear(student, academicYear);
            if (enrollment == null) {
                preview.getChanges().add(new ImportChange(row, ImportChangeType.NEW, null,
                        newGroups));
            } else {
                String oldGroups = enrollment.getGroupCodes();
                if (!oldGroups.equals(newGroups)) {
                    preview.getChanges().add(new ImportChange(row, ImportChangeType.GROUP_CHANGE,
                            oldGroups, newGroups));
                } else if (!sameData(row, student, enrollment)) {
                    preview.getChanges().add(new ImportChange(row, ImportChangeType.DATA_CHANGE,
                            oldGroups, newGroups));
                } else {
                    preview.getChanges().add(new ImportChange(row, ImportChangeType.UNCHANGED,
                            oldGroups, newGroups));
                }
            }
        }

        for (String code : preview.getMissingGroupCodes()) {
            preview.getIssues().add(new ImportIssue(null, null,
                    "El grupo " + code + " no existe en este curso."));
        }

        Set<String> fileUos = new HashSet<>();
        for (ImportRow row : file.getRows()) {
            fileUos.add(row.getUo());
        }
        List<Enrollment> enrollments = new ArrayList<>(
                enrollmentsRepository.findByAcademicYear(academicYear));
        enrollments.sort(
                Comparator.comparing((Enrollment enrollment) -> enrollment.getStudent().getUo()));
        for (Enrollment enrollment : enrollments) {
            Student student = enrollment.getStudent();
            if (!fileUos.contains(student.getUo())) {
                preview.getMissing().add(student.getUo() + " " + student.getLastName() + ", "
                        + student.getName());
            }
        }

        preview.setSignature(computeSignature(academicYear));
        return preview;
    }

    public String computeSignature(AcademicYear academicYear) {
        List<Enrollment> enrollments = new ArrayList<>(
                enrollmentsRepository.findByAcademicYear(academicYear));
        enrollments.sort(Comparator.comparing(Enrollment::getId));
        StringBuilder signature = new StringBuilder();
        for (Enrollment enrollment : enrollments) {
            signature.append(enrollment.getId()).append(":")
                    .append(enrollment.getVersion()).append(":")
                    .append(enrollment.getStudent().getVersion()).append(";");
        }
        return signature.toString();
    }

    @Transactional
    public ImportRecord confirm(ImportPreview preview, AcademicYear academicYear, User user) {
        if (!computeSignature(academicYear).equals(preview.getSignature())) {
            throw new ImportConflictException("El alumnado del curso ha cambiado desde la revisión.");
        }

        for (ImportChange change : preview.getChanges()) {
            if (change.getType() == ImportChangeType.UNCHANGED) {
                continue;
            }
            ImportRow row = change.getRow();
            Student student = studentsRepository.findByUo(row.getUo());
            if (student == null) {
                student = new Student(row.getUo(), row.getDni(), row.getName(),
                        row.getLastName(), row.getEmail());
            } else {
                student.setName(row.getName());
                student.setLastName(row.getLastName());
                student.setEmail(row.getEmail());
                // El DNI guardado no se cambia si ya estaba puesto
                if (student.getDni() == null || student.getDni().isBlank()) {
                    student.setDni(row.getDni());
                }
            }
            student = studentsRepository.save(student);

            Enrollment enrollment = enrollmentsRepository
                    .findByStudentAndAcademicYear(student, academicYear);
            if (enrollment == null) {
                enrollment = new Enrollment(student, academicYear);
            }
            enrollment.setCallsUsed(row.getCallsUsed());
            enrollment.setEnrollmentCount(row.getEnrollmentCount());
            enrollment.setDifferentiatedEvaluation(row.isDifferentiatedEvaluation());
            enrollment.setErasmus(row.isErasmus());

            // Las notas y la asistencia cuelgan de la matrícula, no del grupo
            Set<ClassGroup> groups = new HashSet<>();
            for (String code : row.getGroupCodes()) {
                ClassGroup group = classGroupsService.getGroupByCode(academicYear, code);
                if (group == null) {
                    throw new ImportConflictException(
                            "Algún grupo del curso ha cambiado desde la revisión.");
                }
                groups.add(group);
            }
            enrollment.setGroups(groups);
            enrollmentsRepository.save(enrollment);
        }

        ImportRecord record = new ImportRecord(academicYear, user, LocalDateTime.now(),
                preview.getFileName());
        record.setNewCount(preview.countOf(ImportChangeType.NEW));
        record.setChangedCount(preview.countOf(ImportChangeType.GROUP_CHANGE)
                + preview.countOf(ImportChangeType.DATA_CHANGE));
        record.setUnchangedCount(preview.countOf(ImportChangeType.UNCHANGED));
        record.setMissingCount(preview.getMissing().size());
        return importRecordsRepository.save(record);
    }

    @Transactional
    public List<String> createMissingGroups(AcademicYear academicYear, ImportPreview preview) {
        List<String> created = new ArrayList<>();
        for (String code : preview.getMissingGroupCodes()) {
            if (classGroupsService.getGroupByCode(academicYear, code) != null) {
                continue;
            }
            String name = null;
            if (preview.getFile() != null) {
                name = preview.getFile().getGroupLabels().get(code);
            }
            if (name == null || name.isEmpty()) {
                name = code;
            }
            classGroupsService.addGroup(
                    new ClassGroup(academicYear, code, name, groupTypeOf(code)));
            created.add(code);
        }
        return created;
    }

    public ImportRecord getLastImport(AcademicYear academicYear) {
        return importRecordsRepository.findFirstByAcademicYearOrderByImportDateDesc(academicYear);
    }

    private boolean sameData(ImportRow row, Student student, Enrollment enrollment) {
        return Objects.equals(row.getName(), student.getName())
                && Objects.equals(row.getLastName(), student.getLastName())
                && Objects.equals(row.getEmail(), student.getEmail())
                && Objects.equals(row.getCallsUsed(), enrollment.getCallsUsed())
                && Objects.equals(row.getEnrollmentCount(), enrollment.getEnrollmentCount())
                && row.isDifferentiatedEvaluation() == enrollment.isDifferentiatedEvaluation()
                && row.isErasmus() == enrollment.isErasmus();
    }

    private GroupType groupTypeOf(String code) {
        String prefix = code;
        int dash = code.indexOf('-');
        if (dash >= 0) {
            prefix = code.substring(0, dash);
        }
        if (prefix.equals("T")) {
            return GroupType.THEORY;
        }
        if (prefix.equals("PA") || prefix.equals("PL")) {
            return GroupType.PRACTICE;
        }
        return GroupType.OTHER;
    }

    private String joinCodes(List<String> codes) {
        return String.join(", ", codes);
    }

    private String normalize(String text) {
        if (text == null) {
            return "";
        }
        String normalized = Normalizer.normalize(text.trim(), Normalizer.Form.NFD);
        normalized = normalized.replaceAll("\\p{M}", "");
        normalized = normalized.toLowerCase(Locale.ROOT);
        return normalized.replaceAll("\\s+", " ");
    }

}
