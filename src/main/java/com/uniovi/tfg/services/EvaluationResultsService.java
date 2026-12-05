package com.uniovi.tfg.services;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.EvaluationCriteria;
import com.uniovi.tfg.entities.EvaluationResult;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.Grade;
import com.uniovi.tfg.entities.ResultDetail;
import com.uniovi.tfg.entities.ResultPart;
import com.uniovi.tfg.entities.ResultStatus;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.evaluation.CalculationSummary;
import com.uniovi.tfg.evaluation.EvaluationCalculator;
import com.uniovi.tfg.repositories.AcademicYearsRepository;
import com.uniovi.tfg.repositories.EnrollmentsRepository;
import com.uniovi.tfg.repositories.EvaluationCriteriaRepository;
import com.uniovi.tfg.repositories.EvaluationResultsRepository;
import com.uniovi.tfg.repositories.GradesRepository;

import jakarta.persistence.EntityManager;

@Service
public class EvaluationResultsService {

    private final EvaluationResultsRepository evaluationResultsRepository;
    private final EvaluationCriteriaRepository evaluationCriteriaRepository;
    private final GradesRepository gradesRepository;
    private final EnrollmentsRepository enrollmentsRepository;
    private final AcademicYearsRepository academicYearsRepository;
    private final EvaluationCalculator evaluationCalculator;
    private final EntityManager entityManager;

    public EvaluationResultsService(
            EvaluationResultsRepository evaluationResultsRepository,
            EvaluationCriteriaRepository evaluationCriteriaRepository,
            GradesRepository gradesRepository,
            EnrollmentsRepository enrollmentsRepository,
            AcademicYearsRepository academicYearsRepository,
            EvaluationCalculator evaluationCalculator, EntityManager entityManager) {
        this.evaluationResultsRepository = evaluationResultsRepository;
        this.evaluationCriteriaRepository = evaluationCriteriaRepository;
        this.gradesRepository = gradesRepository;
        this.enrollmentsRepository = enrollmentsRepository;
        this.academicYearsRepository = academicYearsRepository;
        this.evaluationCalculator = evaluationCalculator;
        this.entityManager = entityManager;
    }

    public EvaluationResult getResult(Long id) {
        return evaluationResultsRepository.findById(id).orElse(null);
    }

    public List<EvaluationResult> getResults(Enrollment enrollment) {
        return evaluationResultsRepository.findByEnrollment(enrollment);
    }

    public Map<Long, EvaluationResult> getResultsTable(AcademicYear academicYear,
            ExamCall examCall) {
        Map<Long, EvaluationResult> table = new HashMap<>();
        for (EvaluationResult result : evaluationResultsRepository
                .findByAcademicYearAndExamCall(academicYear, examCall)) {
            table.put(result.getEnrollment().getId(), result);
        }
        return table;
    }

    public String getCalculateError(AcademicYear academicYear, ExamCall examCall) {
        EvaluationCriteria criteria = evaluationCriteriaRepository
                .findByAcademicYearAndExamCall(academicYear, examCall);
        if (criteria == null) {
            return "Todavía no hay criterios de evaluación para esta convocatoria.";
        }
        if (!criteria.isValid()) {
            return "Los criterios de esta convocatoria son un borrador. Valídalos antes de calcular.";
        }
        return null;
    }

    @Transactional
    public CalculationSummary calculate(AcademicYear academicYear, ExamCall examCall,
            ClassGroup group, boolean blanksAsAbsent, User user) {
        // Con el curso bloqueado no puede cambiar ninguna nota mientras se calcula
        academicYearsRepository.findByIdForUpdate(academicYear.getId());
        EvaluationCriteria criteria = evaluationCriteriaRepository
                .findByAcademicYearAndExamCall(academicYear, examCall);
        if (criteria != null) {
            entityManager.refresh(criteria);
        }
        if (getCalculateError(academicYear, examCall) != null) {
            return null;
        }
        List<Enrollment> enrollments = group == null
                ? enrollmentsRepository.findByAcademicYear(academicYear)
                : enrollmentsRepository.findByGroup(group);
        Map<Long, Map<Long, Grade>> gradesTable = new HashMap<>();
        for (Grade grade : gradesRepository.findByAcademicYearAndExamCall(academicYear,
                examCall)) {
            gradesTable.computeIfAbsent(grade.getEnrollment().getId(), id -> new HashMap<>())
                    .put(grade.getActivity().getId(), grade);
        }
        Map<Long, EvaluationResult> storedResults = getResultsTable(academicYear, examCall);
        CalculationSummary summary = new CalculationSummary();
        LocalDateTime now = LocalDateTime.now();
        for (Enrollment enrollment : enrollments) {
            Map<Long, Grade> grades = gradesTable.get(enrollment.getId());
            if (grades == null) {
                grades = new HashMap<>();
            }
            EvaluationResult calculated = evaluationCalculator.calculate(criteria, grades,
                    new HashMap<>(), false, blanksAsAbsent);
            EvaluationResult stored = storedResults.get(enrollment.getId());
            if (stored == null) {
                stored = new EvaluationResult(enrollment, examCall);
            }
            stored.setStatus(calculated.getStatus());
            stored.setNotPresented(calculated.isNotPresented());
            stored.setFinalScore(calculated.getFinalScore());
            stored.setRawScore(calculated.getRawScore());
            stored.setPresentedPercentage(calculated.getPresentedPercentage());
            stored.setMinimumsMet(calculated.isMinimumsMet());
            stored.setIssues(calculated.getIssues());
            stored.getParts().clear();
            stored.getDetails().clear();
            for (ResultPart part : calculated.getParts()) {
                part.setResult(stored);
                stored.getParts().add(part);
            }
            for (ResultDetail detail : calculated.getDetails()) {
                detail.setResult(stored);
                stored.getDetails().add(detail);
            }
            stored.setCriteriaVersion(criteria.getCriteriaVersion());
            stored.setCalculatedAt(now);
            stored.setCalculatedBy(user);
            evaluationResultsRepository.save(stored);
            if (stored.getStatus() == ResultStatus.PENDING) {
                summary.addPending();
            } else if (stored.isNotPresented()) {
                summary.addNotPresented();
            } else {
                summary.addCalculated();
                if (stored.isPassed()) {
                    summary.addPassed();
                }
                if (!stored.isMinimumsMet()) {
                    summary.addFailedMinimums();
                }
            }
        }
        return summary;
    }

    @Transactional
    public void markOutdated(Enrollment enrollment, ExamCall examCall) {
        EvaluationResult result = evaluationResultsRepository
                .findByEnrollmentAndExamCall(enrollment, examCall);
        if (result != null && result.getStatus() != ResultStatus.OUTDATED) {
            result.setStatus(ResultStatus.OUTDATED);
            evaluationResultsRepository.save(result);
        }
    }

    @Transactional
    public void markOutdated(AcademicYear academicYear, ExamCall examCall) {
        for (EvaluationResult result : evaluationResultsRepository
                .findByAcademicYearAndExamCall(academicYear, examCall)) {
            if (result.getStatus() != ResultStatus.OUTDATED) {
                result.setStatus(ResultStatus.OUTDATED);
                evaluationResultsRepository.save(result);
            }
        }
    }

}
