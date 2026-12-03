package com.uniovi.tfg.services;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.ExamStatement;
import com.uniovi.tfg.entities.ExamStatementVersion;
import com.uniovi.tfg.entities.StoredFile;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.repositories.ExamStatementVersionsRepository;
import com.uniovi.tfg.repositories.ExamStatementsRepository;

import jakarta.persistence.EntityManager;

@Service
public class ExamStatementsService {

    private final ExamStatementsRepository examStatementsRepository;
    private final ExamStatementVersionsRepository examStatementVersionsRepository;
    private final FileStorageService fileStorageService;
    private final EntityManager entityManager;

    public ExamStatementsService(ExamStatementsRepository examStatementsRepository,
            ExamStatementVersionsRepository examStatementVersionsRepository,
            FileStorageService fileStorageService, EntityManager entityManager) {
        this.examStatementsRepository = examStatementsRepository;
        this.examStatementVersionsRepository = examStatementVersionsRepository;
        this.fileStorageService = fileStorageService;
        this.entityManager = entityManager;
    }

    public ExamStatement getStatement(Long id) {
        return examStatementsRepository.findById(id).orElse(null);
    }

    public List<ExamStatement> getStatements(Activity activity) {
        return examStatementsRepository.findByActivityOrderByTitleAsc(activity);
    }

    public List<ExamStatement> getStatements(AcademicYear academicYear, ExamCall examCall,
            Activity activity) {
        List<ExamStatement> statements = new ArrayList<>();
        for (ExamStatement statement : examStatementsRepository
                .findByAcademicYear(academicYear)) {
            if (examCall != null && statement.getActivity().getExamCall() != examCall) {
                continue;
            }
            if (activity != null && !statement.getActivity().getId().equals(activity.getId())) {
                continue;
            }
            statements.add(statement);
        }
        return statements;
    }

    public List<ExamStatementVersion> getVersions(ExamStatement statement) {
        return examStatementVersionsRepository.findByStatementOrderByNumberDesc(statement);
    }

    public ExamStatementVersion getVersion(ExamStatement statement, int number) {
        return examStatementVersionsRepository.findByStatementAndNumber(statement, number);
    }

    public long countStatements(Activity activity) {
        return examStatementsRepository.countByActivity(activity);
    }

    public long countStatements(AcademicYear academicYear) {
        return examStatementsRepository.countByActivityAcademicYear(academicYear);
    }

    @Transactional
    public ExamStatementVersion archiveStatement(Activity activity, String title,
            MultipartFile file, User user) {
        // Si el archivo no es válido, no se guarda nada del enunciado
        StoredFile storedFile = fileStorageService.store(file,
                FileStorageService.STATEMENT_FORMATS, user);
        String trimmedTitle = title.trim();
        ExamStatement statement = examStatementsRepository
                .findFirstByActivityAndTitleIgnoreCase(activity, trimmedTitle);
        LocalDateTime now = LocalDateTime.now();
        if (statement == null) {
            statement = new ExamStatement(activity, trimmedTitle, now, user, 1, now);
            statement = examStatementsRepository.save(statement);
            ExamStatementVersion version = new ExamStatementVersion(statement, 1, storedFile, now,
                    user);
            examStatementVersionsRepository.save(version);
            return version;
        }
        // Un enunciado con el mismo título se guarda como versión nueva, sin sobrescribir el anterior
        // Se bloquea el enunciado para que dos subidas a la vez no se lleven el mismo número
        ExamStatement stored = examStatementsRepository.findByIdForUpdate(statement.getId());
        // Con la sesión abierta durante la petición puede estar desactualizado: se vuelve a leer ya bloqueado
        entityManager.refresh(stored);
        int number = stored.getLastVersion() + 1;
        ExamStatementVersion version = new ExamStatementVersion(stored, number, storedFile, now,
                user);
        examStatementVersionsRepository.save(version);
        stored.setLastVersion(number);
        stored.setLastVersionDate(now);
        examStatementsRepository.save(stored);
        return version;
    }

    @Transactional
    public void deleteStatement(ExamStatement statement) {
        List<ExamStatementVersion> versions = examStatementVersionsRepository
                .findByStatementOrderByNumberDesc(statement);
        List<StoredFile> files = new ArrayList<>();
        for (ExamStatementVersion version : versions) {
            files.add(version.getFile());
        }
        examStatementVersionsRepository.deleteAll(versions);
        examStatementsRepository.delete(statement);
        for (StoredFile file : files) {
            fileStorageService.delete(file);
        }
    }

}
