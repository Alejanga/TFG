package com.uniovi.tfg.evaluation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.uniovi.tfg.entities.CriteriaItem;
import com.uniovi.tfg.entities.EvaluationCriteria;
import com.uniovi.tfg.entities.EvaluationPart;
import com.uniovi.tfg.entities.EvaluationResult;
import com.uniovi.tfg.entities.Grade;
import com.uniovi.tfg.entities.ResultDetail;
import com.uniovi.tfg.entities.ResultPart;
import com.uniovi.tfg.entities.ResultStatus;

@Component
public class EvaluationCalculator {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal TEN = new BigDecimal("10");

    public EvaluationResult calculate(EvaluationCriteria criteria, Map<Long, Grade> grades,
            Map<String, BigDecimal> keptScores, boolean ordinaryOutdated,
            boolean blanksAsAbsent) {
        EvaluationResult result = new EvaluationResult();
        List<EvaluationPart> parts = criteria.getParts();
        boolean[] keptParts = new boolean[parts.size()];
        boolean[] waitingOrdinary = new boolean[parts.size()];
        List<String> pending = new ArrayList<>();
        for (int i = 0; i < parts.size(); i++) {
            EvaluationPart part = parts.get(i);
            boolean hasNumeric = false;
            for (CriteriaItem item : part.getItems()) {
                if (isNumeric(grades.get(item.getActivity().getId()))) {
                    hasNumeric = true;
                    break;
                }
            }
            String key = part.getName() == null ? "" : part.getName().toLowerCase(Locale.ROOT);
            BigDecimal keptScore = keptScores == null ? null : keptScores.get(key);
            if (part.isKeepFromOrdinary() && !hasNumeric && keptScore != null) {
                keptParts[i] = true;
            } else if (part.isKeepFromOrdinary() && !hasNumeric && keptScore == null
                    && ordinaryOutdated) {
                waitingOrdinary[i] = true;
                pending.add("La nota de " + part.getName()
                        + " de la convocatoria ordinaria está desactualizada: vuelve a calcular antes la ordinaria.");
            }
        }
        for (int i = 0; i < parts.size(); i++) {
            if (keptParts[i] || waitingOrdinary[i]) {
                continue;
            }
            EvaluationPart part = parts.get(i);
            for (CriteriaItem item : part.getItems()) {
                if (isNeeded(item) && isBlank(grades.get(item.getActivity().getId()))
                        && !blanksAsAbsent) {
                    pending.add("Falta la nota de " + item.getActivity().getName() + ".");
                }
            }
        }
        if (!pending.isEmpty()) {
            result.setStatus(ResultStatus.PENDING);
            result.setIssues(String.join("\n", pending));
            result.setMinimumsMet(false);
            return result;
        }

        BigDecimal rawScore = BigDecimal.ZERO;
        BigDecimal presented = BigDecimal.ZERO;
        List<String> warnings = new ArrayList<>();
        int detailPosition = 0;
        for (int i = 0; i < parts.size(); i++) {
            EvaluationPart part = parts.get(i);
            ResultPart resultPart = new ResultPart();
            resultPart.setResult(result);
            resultPart.setPosition(i);
            resultPart.setName(part.getName());
            resultPart.setWeight(part.getWeight());
            resultPart.setMinimum(part.getMinimum());
            resultPart.setKept(keptParts[i]);
            resultPart.setMinimumMet(true);
            BigDecimal partScore = BigDecimal.ZERO;
            if (keptParts[i]) {
                partScore = keptScores.get(part.getName().toLowerCase(Locale.ROOT));
                presented = presented.add(part.getWeight());
            }
            for (CriteriaItem item : part.getItems()) {
                ResultDetail detail = new ResultDetail();
                detail.setResult(result);
                detail.setPosition(detailPosition);
                detailPosition++;
                detail.setPartName(part.getName());
                detail.setActivityName(item.getActivity().getName());
                detail.setMaxScore(item.getActivity().getMaxScore());
                detail.setWeightInPart(item.getWeight());
                BigDecimal weightInFinal = part.getWeight().multiply(item.getWeight())
                        .divide(HUNDRED, 10, RoundingMode.HALF_UP);
                detail.setWeightInFinal(weightInFinal);
                detail.setMinimum(item.getMinimum());
                detail.setMinimumMet(true);
                if (keptParts[i]) {
                    detail.setGradeText("Conservada");
                    detail.setContribution(null);
                } else {
                    Grade grade = grades.get(item.getActivity().getId());
                    if (isNumeric(grade)) {
                        BigDecimal ratio = grade.getScore()
                                .divide(item.getActivity().getMaxScore(), 10,
                                        RoundingMode.HALF_UP);
                        BigDecimal inPart = ratio.multiply(item.getWeight()).multiply(TEN)
                                .divide(HUNDRED, 10, RoundingMode.HALF_UP);
                        partScore = partScore.add(inPart);
                        presented = presented.add(weightInFinal);
                        detail.setGradeText(grade.getScoreText());
                        detail.setContribution(inPart.multiply(part.getWeight())
                                .divide(HUNDRED, 10, RoundingMode.HALF_UP));
                        if (item.getMinimum() != null) {
                            boolean met = grade.getScore().compareTo(item.getMinimum()) >= 0;
                            detail.setMinimumMet(met);
                            if (!met) {
                                warnings.add(item.getActivity().getName() + ": "
                                        + text(grade.getScore()) + " sobre "
                                        + text(item.getActivity().getMaxScore())
                                        + ", el mínimo es " + text(item.getMinimum()) + ".");
                            }
                        }
                    } else {
                        boolean absent = isAbsent(grade) || blanksAsAbsent;
                        detail.setGradeText(absent
                                ? (isBlank(grade) ? "Sin nota (NP)" : "NP")
                                : "");
                        detail.setContribution(BigDecimal.ZERO);
                        if (item.getMinimum() != null) {
                            boolean met = BigDecimal.ZERO.compareTo(item.getMinimum()) >= 0;
                            detail.setMinimumMet(met);
                            if (!met) {
                                warnings.add(item.getActivity().getName()
                                        + ": NP, el mínimo es " + text(item.getMinimum())
                                        + ".");
                            }
                        }
                    }
                }
                result.getDetails().add(detail);
            }
            if (part.getMinimum() != null) {
                boolean met = partScore.setScale(6, RoundingMode.HALF_UP)
                        .compareTo(part.getMinimum()) >= 0;
                resultPart.setMinimumMet(met);
                if (!met) {
                    warnings.add(part.getName() + ": "
                            + text(partScore.setScale(2, RoundingMode.HALF_UP))
                            + " sobre 10, el mínimo es " + text(part.getMinimum()) + ".");
                }
            }
            rawScore = rawScore.add(partScore.multiply(part.getWeight())
                    .divide(HUNDRED, 10, RoundingMode.HALF_UP));
            resultPart.setScore(partScore);
            result.getParts().add(resultPart);
        }

        BigDecimal raw = rawScore.setScale(4, RoundingMode.HALF_UP);
        BigDecimal presentedScore = presented.setScale(4, RoundingMode.HALF_UP);
        result.setRawScore(raw);
        result.setPresentedPercentage(presentedScore);
        boolean minimumsMet = warnings.isEmpty();
        result.setMinimumsMet(minimumsMet);
        result.setStatus(ResultStatus.CALCULATED);
        if (presented.compareTo(criteria.getPresentedThreshold()) < 0) {
            result.setNotPresented(true);
            result.setFinalScore(null);
            warnings.add("Se ha presentado a actividades que suman un "
                    + text(presentedScore.setScale(2, RoundingMode.HALF_UP))
                    + " % de la nota final y hace falta un "
                    + text(criteria.getPresentedThreshold()) + " %.");
        } else {
            result.setNotPresented(false);
            BigDecimal rounded = rawScore.setScale(6, RoundingMode.HALF_UP);
            if (!minimumsMet) {
                rounded = rounded.min(criteria.getFailedCap());
                warnings.add("No cumple algún mínimo: la nota no puede pasar de "
                        + text(criteria.getFailedCap()) + ".");
            }
            result.setFinalScore(rounded.setScale(1, RoundingMode.HALF_UP));
        }
        if (!warnings.isEmpty()) {
            result.setIssues(String.join("\n", warnings));
        }
        return result;
    }

    private boolean isNeeded(CriteriaItem item) {
        return (item.getWeight() != null && item.getWeight().compareTo(BigDecimal.ZERO) > 0)
                || item.getMinimum() != null;
    }

    private boolean isNumeric(Grade grade) {
        return grade != null && !grade.isAbsent() && grade.getScore() != null;
    }

    private boolean isAbsent(Grade grade) {
        return grade != null && grade.isAbsent();
    }

    private boolean isBlank(Grade grade) {
        return grade == null || (!grade.isAbsent() && grade.getScore() == null);
    }

    public static String text(BigDecimal value) {
        if (value == null) {
            return "";
        }
        return value.stripTrailingZeros().toPlainString().replace(".", ",");
    }

}
