package com.uniovi.tfg.services;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.ScannedExam;
import com.uniovi.tfg.entities.ScannedExamVersion;
import com.uniovi.tfg.entities.StoredFile;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.repositories.ScannedExamVersionsRepository;
import com.uniovi.tfg.repositories.ScannedExamsRepository;

import jakarta.persistence.EntityManager;

@Service
public class ScannedExamsService {

    private final ScannedExamsRepository scannedExamsRepository;
    private final ScannedExamVersionsRepository scannedExamVersionsRepository;
    private final FileStorageService fileStorageService;
    private final EntityManager entityManager;

    public ScannedExamsService(ScannedExamsRepository scannedExamsRepository,
            ScannedExamVersionsRepository scannedExamVersionsRepository,
            FileStorageService fileStorageService, EntityManager entityManager) {
        this.scannedExamsRepository = scannedExamsRepository;
        this.scannedExamVersionsRepository = scannedExamVersionsRepository;
        this.fileStorageService = fileStorageService;
        this.entityManager = entityManager;
    }

    public ScannedExam getScannedExam(Long id) {
        return scannedExamsRepository.findById(id).orElse(null);
    }

    public ScannedExam getScannedExam(Activity activity, Enrollment enrollment) {
        return scannedExamsRepository.findByActivityAndEnrollment(activity, enrollment);
    }

    public List<ScannedExam> getScannedExams(Enrollment enrollment) {
        return scannedExamsRepository.findByEnrollment(enrollment);
    }

    public List<ScannedExam> getScannedExams(Activity activity) {
        return scannedExamsRepository.findByActivity(activity);
    }

    public List<ScannedExamVersion> getVersions(ScannedExam scannedExam) {
        return scannedExamVersionsRepository.findByScannedExamOrderByNumberDesc(scannedExam);
    }

    public ScannedExamVersion getVersion(ScannedExam scannedExam, int number) {
        return scannedExamVersionsRepository.findByScannedExamAndNumber(scannedExam, number);
    }

    public long countScannedExams(Activity activity) {
        return scannedExamsRepository.countByActivity(activity);
    }

    public long countScannedExams(Enrollment enrollment) {
        return scannedExamsRepository.countByEnrollment(enrollment);
    }

    public Page<ScannedExam> searchScannedExams(AcademicYear academicYear, ExamCall examCall,
            Activity activity, Enrollment enrollment, Pageable pageable) {
        if (examCall == null && activity == null && enrollment == null) {
            return scannedExamsRepository.searchScannedExams(academicYear, pageable);
        }
        // Los cursos tienen como mucho unos cientos de exámenes: se filtran en memoria
        List<ScannedExam> filtered = new ArrayList<>();
        for (ScannedExam scannedExam : scannedExamsRepository.findByAcademicYear(academicYear)) {
            if (examCall != null && scannedExam.getActivity().getExamCall() != examCall) {
                continue;
            }
            if (activity != null
                    && !scannedExam.getActivity().getId().equals(activity.getId())) {
                continue;
            }
            if (enrollment != null
                    && !scannedExam.getEnrollment().getId().equals(enrollment.getId())) {
                continue;
            }
            filtered.add(scannedExam);
        }
        int from = (int) pageable.getOffset();
        if (from >= filtered.size()) {
            return new PageImpl<ScannedExam>(new ArrayList<>(), pageable, filtered.size());
        }
        int to = Math.min(from + pageable.getPageSize(), filtered.size());
        return new PageImpl<ScannedExam>(filtered.subList(from, to), pageable, filtered.size());
    }

    @Transactional
    public ScannedExamVersion archiveScannedExam(Activity activity, Enrollment enrollment,
            MultipartFile file, User user) {
        if (!activity.getAcademicYear().getId().equals(enrollment.getAcademicYear().getId())) {
            throw new IllegalArgumentException(
                    "La actividad y el alumno no son del mismo curso.");
        }
        // Si el archivo no es válido, no se guarda nada del examen
        StoredFile storedFile = fileStorageService.store(file, FileStorageService.SCAN_FORMATS,
                user);
        LocalDateTime now = LocalDateTime.now();
        ScannedExam scannedExam = scannedExamsRepository
                .findByActivityAndEnrollment(activity, enrollment);
        if (scannedExam == null) {
            scannedExam = new ScannedExam(activity, enrollment, now, user, 1, now);
            scannedExam = scannedExamsRepository.save(scannedExam);
            ScannedExamVersion version = new ScannedExamVersion(scannedExam, 1, storedFile, now,
                    user);
            scannedExamVersionsRepository.save(version);
            return version;
        }
        // Un examen que ya estaba archivado no se sustituye: el nuevo archivo es otra versión
        // Se bloquea el examen para que dos subidas a la vez no se lleven el mismo número
        ScannedExam stored = scannedExamsRepository.findByIdForUpdate(scannedExam.getId());
        // Con la sesión abierta durante la petición puede estar desactualizado: se vuelve a leer ya bloqueado
        entityManager.refresh(stored);
        int number = stored.getLastVersion() + 1;
        ScannedExamVersion version = new ScannedExamVersion(stored, number, storedFile, now, user);
        scannedExamVersionsRepository.save(version);
        stored.setLastVersion(number);
        stored.setLastVersionDate(now);
        scannedExamsRepository.save(stored);
        return version;
    }

}
