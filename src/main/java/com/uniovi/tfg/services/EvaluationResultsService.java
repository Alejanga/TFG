package com.uniovi.tfg.services;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.entities.CriteriaItem;
import com.uniovi.tfg.entities.CriteriaScope;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.entities.EvaluationCriteria;
import com.uniovi.tfg.entities.EvaluationPart;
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
import com.uniovi.tfg.repositories.ActivitiesRepository;
import com.uniovi.tfg.repositories.CriteriaItemsRepository;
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
    private final ActivitiesRepository activitiesRepository;
    private final CriteriaItemsRepository criteriaItemsRepository;
    private final EvaluationCalculator evaluationCalculator;
    private final EntityManager entityManager;

    public EvaluationResultsService(
            EvaluationResultsRepository evaluationResultsRepository,
            EvaluationCriteriaRepository evaluationCriteriaRepository,
            GradesRepository gradesRepository,
            EnrollmentsRepository enrollmentsRepository,
            AcademicYearsRepository academicYearsRepository,
            ActivitiesRepository activitiesRepository,
            CriteriaItemsRepository criteriaItemsRepository,
            EvaluationCalculator evaluationCalculator, EntityManager entityManager) {
        this.evaluationResultsRepository = evaluationResultsRepository;
        this.evaluationCriteriaRepository = evaluationCriteriaRepository;
        this.gradesRepository = gradesRepository;
        this.enrollmentsRepository = enrollmentsRepository;
        this.academicYearsRepository = academicYearsRepository;
        this.activitiesRepository = activitiesRepository;
        this.criteriaItemsRepository = criteriaItemsRepository;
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

    // Primera convocatoria anterior en la que aprobó cada alumno
    public Map<Long, ExamCall> getPassedBefore(AcademicYear academicYear, ExamCall examCall) {
        Map<Long, ExamCall> passedBefore = new HashMap<>();
        for (ExamCall previous : examCall.getPreviousCalls()) {
            for (EvaluationResult result : evaluationResultsRepository
                    .findByAcademicYearAndExamCall(academicYear, previous)) {
                if (result.isPassed()) {
                    passedBefore.putIfAbsent(result.getEnrollment().getId(), previous);
                }
            }
        }
        return passedBefore;
    }

    public String getCalculateError(AcademicYear academicYear, ExamCall examCall) {
        EvaluationCriteria criteria = evaluationCriteriaRepository
                .findByAcademicYearAndScope(academicYear, examCall.getScope());
        if (criteria == null) {
            return "Todavía no hay criterios de evaluación para esta convocatoria.";
        }
        if (!criteria.isValid()) {
            return "Los criterios de esta convocatoria son un borrador. Valídalos antes de calcular.";
        }
        for (Activity activity : activitiesRepository
                .findByAcademicYearOrderByExamCallAscNameAsc(academicYear)) {
            if (activity.getExamCall() == examCall
                    && criteriaItemsRepository.countByActivity(activity) == 0) {
                return "La actividad " + activity.getName()
                        + " no tiene peso en los criterios. Pónselo (puede ser 0) y vuelve a validarlos.";
            }
        }
        for (EvaluationPart part : criteria.getParts()) {
            boolean hasActivity = false;
            for (CriteriaItem item : part.getItems()) {
                if (item.getActivity().getExamCall() == examCall) {
                    hasActivity = true;
                    break;
                }
            }
            if (!hasActivity) {
                return "La parte " + part.getName()
                        + " no tiene ninguna actividad en esta convocatoria. Crea alguna en esa parte y ponle su peso en los criterios antes de calcular.";
            }
        }
        return null;
    }

    @Transactional
    public CalculationSummary calculate(AcademicYear academicYear, ExamCall examCall,
            ClassGroup group, boolean blanksAsAbsent, User user) {
        // Con el curso bloqueado no puede cambiar ninguna nota mientras se calcula
        academicYearsRepository.findByIdForUpdate(academicYear.getId());
        EvaluationCriteria criteria = evaluationCriteriaRepository
                .findByAcademicYearAndScope(academicYear, examCall.getScope());
        if (criteria != null) {
            entityManager.refresh(criteria);
        }
        if (getCalculateError(academicYear, examCall) != null) {
            return null;
        }
        EvaluationCriteria calculationCriteria = copyCriteria(criteria, examCall);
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
        Map<ExamCall, Map<Long, EvaluationResult>> previousResults = new HashMap<>();
        for (ExamCall previous : examCall.getPreviousCalls()) {
            previousResults.put(previous, getResultsTable(academicYear, previous));
        }
        Map<ExamCall, Map<Long, EvaluationResult>> laterResults = new HashMap<>();
        for (ExamCall later : examCall.getLaterCalls()) {
            laterResults.put(later, getResultsTable(academicYear, later));
        }
        CalculationSummary summary = new CalculationSummary();
        LocalDateTime now = LocalDateTime.now();
        for (Enrollment enrollment : enrollments) {
            EvaluationResult stored = storedResults.get(enrollment.getId());
            EvaluationResult passedBefore = null;
            EvaluationResult notCalculatedBefore = null;
            for (ExamCall previous : examCall.getPreviousCalls()) {
                EvaluationResult previousResult = previousResults.get(previous)
                        .get(enrollment.getId());
                if (previousResult == null) {
                    continue;
                }
                if (passedBefore == null && previousResult.isPassed()) {
                    passedBefore = previousResult;
                }
                if (notCalculatedBefore == null
                        && previousResult.getStatus() != ResultStatus.CALCULATED) {
                    notCalculatedBefore = previousResult;
                }
            }
            if (passedBefore != null) {
                // Quien aprobó en una convocatoria anterior no se presenta a esta
                if (stored != null) {
                    evaluationResultsRepository.delete(stored);
                }
                markLaterCallsOutdated(enrollment, examCall, laterResults);
                summary.addSkipped();
                continue;
            }
            Map<Long, Grade> grades = gradesTable.get(enrollment.getId());
            if (grades == null) {
                grades = new HashMap<>();
            }
            EvaluationResult ordinary = examCall.dependsOnOrdinary()
                    ? previousResults.get(ExamCall.ORDINARY).get(enrollment.getId())
                    : null;
            EvaluationResult calculated;
            if (notCalculatedBefore != null) {
                // Sin la convocatoria anterior al día no se sabe si aprobó ni qué notas conserva
                String callName = lowerFirst(notCalculatedBefore.getExamCall().getTitle());
                calculated = new EvaluationResult();
                calculated.setStatus(ResultStatus.PENDING);
                calculated.setIssues(notCalculatedBefore.getStatus() == ResultStatus.OUTDATED
                        ? "El resultado de la " + callName
                                + " está desactualizado: vuelve a calcular antes esa convocatoria."
                        : "El resultado de la " + callName
                                + " está pendiente de alguna nota: complétalo antes de calcular esta convocatoria.");
            } else {
                calculated = evaluationCalculator.calculate(calculationCriteria, grades,
                        examCall.dependsOnOrdinary()
                                ? getKeptScores(calculationCriteria, ordinary)
                                : new HashMap<>(),
                        blanksAsAbsent);
            }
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
            // Al calcular una convocatoria dejan de valer los resultados de las posteriores
            markLaterCallsOutdated(enrollment, examCall, laterResults);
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

    // Copia sin guardar con solo las actividades de la convocatoria que se calcula
    private EvaluationCriteria copyCriteria(EvaluationCriteria criteria, ExamCall examCall) {
        EvaluationCriteria copy = new EvaluationCriteria(criteria.getAcademicYear(),
                criteria.getScope());
        copy.setFailedCap(criteria.getFailedCap());
        copy.setPresentedThreshold(criteria.getPresentedThreshold());
        copy.setValid(criteria.isValid());
        copy.setCriteriaVersion(criteria.getCriteriaVersion());
        int position = 0;
        for (EvaluationPart part : criteria.getParts()) {
            EvaluationPart copyPart = new EvaluationPart(copy, position, part.getName(),
                    part.getWeight(), part.getMinimum());
            copyPart.setKeepFromOrdinary(part.isKeepFromOrdinary());
            copyPart.setKeepThreshold(part.getKeepThreshold());
            for (CriteriaItem item : part.getItems()) {
                if (item.getActivity().getExamCall() == examCall) {
                    copyPart.getItems().add(new CriteriaItem(copyPart, item.getActivity(),
                            item.getWeight(), item.getMinimum()));
                }
            }
            copy.getParts().add(copyPart);
            position++;
        }
        return copy;
    }

    private void markOutdatedIfNeeded(EvaluationResult result) {
        if (result != null && result.getStatus() != ResultStatus.OUTDATED) {
            result.setStatus(ResultStatus.OUTDATED);
            evaluationResultsRepository.save(result);
        }
    }

    private void markLaterCallsOutdated(Enrollment enrollment, ExamCall examCall,
            Map<ExamCall, Map<Long, EvaluationResult>> laterResults) {
        for (ExamCall later : examCall.getLaterCalls()) {
            markOutdatedIfNeeded(laterResults.get(later).get(enrollment.getId()));
        }
    }

    private String lowerFirst(String text) {
        return text.substring(0, 1).toLowerCase(Locale.ROOT) + text.substring(1);
    }

    // Quien llegó a la nota pedida en una parte de la ordinaria y no repite ninguna de sus
    // actividades se queda con esa nota (aunque en la ordinaria fuera no presentado)
    private Map<String, BigDecimal> getKeptScores(EvaluationCriteria criteria,
            EvaluationResult ordinary) {
        Map<String, BigDecimal> keptScores = new HashMap<>();
        if (ordinary == null) {
            return keptScores;
        }
        for (EvaluationPart part : criteria.getParts()) {
            if (!part.isKeepFromOrdinary() || part.getKeepThreshold() == null) {
                continue;
            }
            ResultPart ordinaryPart = ordinary.getPart(part.getName());
            if (ordinaryPart != null && ordinaryPart.getScore() != null
                    && ordinaryPart.getScore().compareTo(part.getKeepThreshold()) >= 0) {
                keptScores.put(part.getName().toLowerCase(Locale.ROOT), ordinaryPart.getScore());
            }
        }
        return keptScores;
    }

    @Transactional
    public void markOutdated(Enrollment enrollment, ExamCall examCall) {
        markOutdatedIfNeeded(evaluationResultsRepository
                .findByEnrollmentAndExamCall(enrollment, examCall));
        // Las convocatorias posteriores dependen de esta
        for (ExamCall later : examCall.getLaterCalls()) {
            markOutdatedIfNeeded(evaluationResultsRepository
                    .findByEnrollmentAndExamCall(enrollment, later));
        }
    }

    @Transactional
    public void markOutdated(AcademicYear academicYear, ExamCall examCall) {
        for (EvaluationResult result : evaluationResultsRepository
                .findByAcademicYearAndExamCall(academicYear, examCall)) {
            markOutdatedIfNeeded(result);
        }
        // Las convocatorias posteriores dependen de esta
        for (ExamCall later : examCall.getLaterCalls()) {
            for (EvaluationResult result : evaluationResultsRepository
                    .findByAcademicYearAndExamCall(academicYear, later)) {
                markOutdatedIfNeeded(result);
            }
        }
    }

    @Transactional
    public void markOutdated(AcademicYear academicYear, CriteriaScope scope) {
        for (ExamCall examCall : scope.getCalls()) {
            markOutdated(academicYear, examCall);
        }
    }

}
