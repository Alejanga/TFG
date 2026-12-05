package com.uniovi.tfg.evaluation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.CriteriaItem;
import com.uniovi.tfg.entities.EvaluationCriteria;
import com.uniovi.tfg.entities.EvaluationPart;
import com.uniovi.tfg.entities.EvaluationResult;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.Grade;
import com.uniovi.tfg.entities.ResultDetail;
import com.uniovi.tfg.entities.ResultStatus;

class EvaluationCalculatorTests {

    private final EvaluationCalculator calculator = new EvaluationCalculator();
    private long activityId = 1;

    // Se prueba el cálculo de la nota final con criterios, mínimos y notas conservadas

    @Test
    void calculatesTheScoreOfTheCriteria() {
        CriteriaA a = criteriaA();
        EvaluationResult result = calculator.calculate(a.criteria,
                grades(grade(a.act1, "8"), absent(a.act2), grade(a.ex1, "6"),
                        grade(a.ex2, "5"), grade(a.proyecto, "7"), grade(a.asistencia, "10")),
                new HashMap<>(), false, false);

        assertEquals(0, result.getPart("Teoría").getScore().compareTo(new BigDecimal("5.2")));
        assertEquals(0, result.getRawScore().compareTo(new BigDecimal("6.25")));
        assertEquals(new BigDecimal("6.3"), result.getFinalScore());
        assertEquals(0,
                result.getPresentedPercentage().compareTo(new BigDecimal("95")));
        assertTrue(result.isMinimumsMet());
        assertEquals(ResultStatus.CALCULATED, result.getStatus());
    }

    @Test
    void failingPartMinimumCapsTheScore() {
        CriteriaA a = criteriaA();
        EvaluationResult result = calculator.calculate(a.criteria,
                grades(grade(a.act1, "3"), grade(a.act2, "3"), grade(a.ex1, "3"),
                        grade(a.ex2, "3"), grade(a.proyecto, "9"), grade(a.asistencia, "10")),
                new HashMap<>(), false, false);

        assertEquals(0, result.getPart("Teoría").getScore().compareTo(new BigDecimal("3")));
        assertEquals(0, result.getRawScore().compareTo(new BigDecimal("6.05")));
        assertEquals(new BigDecimal("4.0"), result.getFinalScore());
        assertFalse(result.isMinimumsMet());
        assertTrue(result.getIssuesList().get(0).startsWith("Teoría: 3 sobre 10"));
    }

    @Test
    void scoreBelowTheCapKeepsItsOwnValue() {
        CriteriaA a = criteriaA();
        EvaluationResult result = calculator.calculate(a.criteria,
                grades(grade(a.act1, "2"), grade(a.act2, "2"), grade(a.ex1, "2"),
                        grade(a.ex2, "2"), grade(a.proyecto, "5"), grade(a.asistencia, "0")),
                new HashMap<>(), false, false);

        assertEquals(0, result.getRawScore().compareTo(new BigDecimal("3.25")));
        assertEquals(new BigDecimal("3.3"), result.getFinalScore());
        assertFalse(result.isMinimumsMet());
    }

    @Test
    void notEnoughPresentedWeightIsNotPresented() {
        CriteriaA a = criteriaA();
        EvaluationResult result = calculator.calculate(a.criteria,
                grades(grade(a.act1, "8"), absent(a.act2), grade(a.ex1, "6"),
                        absent(a.ex2), absent(a.proyecto), grade(a.asistencia, "10")),
                new HashMap<>(), false, false);

        assertEquals(0,
                result.getPresentedPercentage().compareTo(new BigDecimal("30")));
        assertTrue(result.isNotPresented());
        assertNull(result.getFinalScore());
        assertEquals(ResultStatus.CALCULATED, result.getStatus());
    }

    @Test
    void reachingTheThresholdIsPresentedEvenWithFailedMinimum() {
        CriteriaA a = criteriaA();
        EvaluationResult result = calculator.calculate(a.criteria,
                grades(grade(a.act1, "10"), grade(a.act2, "10"), grade(a.ex1, "10"),
                        grade(a.ex2, "10"), absent(a.proyecto), absent(a.asistencia)),
                new HashMap<>(), false, false);

        assertEquals(0,
                result.getPresentedPercentage().compareTo(new BigDecimal("50")));
        assertFalse(result.isNotPresented());
        assertEquals(0, result.getRawScore().compareTo(new BigDecimal("5")));
        assertEquals(new BigDecimal("4.0"), result.getFinalScore());
    }

    @Test
    void missingGradeIsPendingUnlessBlanksCountAsAbsent() {
        CriteriaA a = criteriaA();
        Map<Long, Grade> grades = grades(grade(a.act1, "8"), absent(a.act2),
                grade(a.ex1, "6"), grade(a.proyecto, "7"), grade(a.asistencia, "10"));

        EvaluationResult pending = calculator.calculate(a.criteria, grades, new HashMap<>(),
                false, false);
        assertEquals(ResultStatus.PENDING, pending.getStatus());
        assertTrue(pending.getIssuesList().contains("Falta la nota de ex2."));
        assertTrue(pending.getParts().isEmpty());

        EvaluationResult calculated = calculator.calculate(a.criteria, grades,
                new HashMap<>(), false, true);
        assertEquals(0,
                calculated.getPart("Teoría").getScore().compareTo(new BigDecimal("3.2")));
        assertEquals(new BigDecimal("4.0"), calculated.getFinalScore());
        assertEquals(0,
                calculated.getPresentedPercentage().compareTo(new BigDecimal("75")));
        ResultDetail ex2 = null;
        for (ResultDetail detail : calculated.getDetails()) {
            if ("ex2".equals(detail.getActivityName())) {
                ex2 = detail;
            }
        }
        assertEquals("Sin nota (NP)", ex2.getGradeText());
    }

    @Test
    void roundsOnceAtTheEndWithHalfUp() {
        CriteriaB b = criteriaB();

        assertEquals(new BigDecimal("4.6"),
                calculator.calculate(b.criteria, grades(grade(b.examen, "4.55")),
                        new HashMap<>(), false, false).getFinalScore());
        assertEquals(new BigDecimal("4.5"),
                calculator.calculate(b.criteria, grades(grade(b.examen, "4.54")),
                        new HashMap<>(), false, false).getFinalScore());
        assertEquals(new BigDecimal("4.5"),
                calculator.calculate(b.criteria, grades(grade(b.examen, "4.549")),
                        new HashMap<>(), false, false).getFinalScore());
    }

    @Test
    void activityMinimumIsCheckedInItsOwnScale() {
        CriteriaC c = criteriaC();

        EvaluationResult failed = calculator.calculate(c.criteria,
                grades(grade(c.examen, "7"), grade(c.asistencia, "70")), new HashMap<>(),
                false, false);
        assertEquals(new BigDecimal("4.0"), failed.getFinalScore());
        assertFalse(failed.isMinimumsMet());
        assertTrue(failed.getIssuesList()
                .contains("Asistencia a prácticas: 70 sobre 100, el mínimo es 80."));

        EvaluationResult passed = calculator.calculate(c.criteria,
                grades(grade(c.examen, "7"), grade(c.asistencia, "85")), new HashMap<>(),
                false, false);
        assertEquals(new BigDecimal("7.0"), passed.getFinalScore());
        assertEquals(0,
                passed.getPresentedPercentage().compareTo(new BigDecimal("100")));

        EvaluationResult pending = calculator.calculate(c.criteria,
                grades(grade(c.examen, "7")), new HashMap<>(), false, false);
        assertEquals(ResultStatus.PENDING, pending.getStatus());
        assertTrue(pending.getIssuesList().contains("Falta la nota de Asistencia a prácticas."));
    }

    @Test
    void scoreIsScaledToTen() {
        CriteriaD d = criteriaD();

        EvaluationResult result = calculator.calculate(d.criteria,
                grades(grade(d.practica, "1.5")), new HashMap<>(), false, false);

        assertEquals(0, result.getPart("Prácticas").getScore()
                .compareTo(new BigDecimal("7.5")));
        assertEquals(new BigDecimal("7.5"), result.getFinalScore());
    }

    @Test
    void keptPartFromOrdinaryIsUsedWhenThereIsNoNewGrade() {
        CriteriaE e = criteriaE();
        Map<String, BigDecimal> kept = new HashMap<>();
        kept.put("teoría", new BigDecimal("6.5"));

        EvaluationResult result = calculator.calculate(e.criteria,
                grades(grade(e.examenPractico, "7")), kept, false, false);

        assertTrue(result.getPart("Teoría").isKept());
        assertEquals(0,
                result.getPart("Teoría").getScore().compareTo(new BigDecimal("6.5")));
        assertEquals(0,
                result.getPresentedPercentage().compareTo(new BigDecimal("100")));
        assertEquals(0, result.getRawScore().compareTo(new BigDecimal("6.75")));
        assertEquals(new BigDecimal("6.8"), result.getFinalScore());
    }

    @Test
    void newGradeReplacesTheKeptPart() {
        CriteriaE e = criteriaE();
        Map<String, BigDecimal> kept = new HashMap<>();
        kept.put("teoría", new BigDecimal("6.5"));

        EvaluationResult result = calculator.calculate(e.criteria,
                grades(grade(e.examenTeoria, "5"), grade(e.examenPractico, "7")), kept,
                false, false);

        assertFalse(result.getPart("Teoría").isKept());
        assertEquals(new BigDecimal("6.0"), result.getFinalScore());
    }

    @Test
    void outdatedOrdinaryGradeIsPending() {
        CriteriaE e = criteriaE();

        EvaluationResult result = calculator.calculate(e.criteria,
                grades(grade(e.examenPractico, "7")), new HashMap<>(), true, false);

        assertEquals(ResultStatus.PENDING, result.getStatus());
        assertTrue(result.getIssuesList().contains(
                "La nota de Teoría de la convocatoria ordinaria está desactualizada: vuelve a calcular antes la ordinaria."));
    }

    @Test
    void missingOrdinaryGradeIsPending() {
        CriteriaE e = criteriaE();

        EvaluationResult result = calculator.calculate(e.criteria,
                grades(grade(e.examenPractico, "7")), new HashMap<>(), false, false);

        assertEquals(ResultStatus.PENDING, result.getStatus());
        assertTrue(result.getIssuesList().contains("Falta la nota de examen de teoría."));
    }

    private Activity activity(String name, String maxScore) {
        Activity activity = new Activity();
        activity.setId(activityId);
        activityId++;
        activity.setName(name);
        activity.setExamCall(ExamCall.ORDINARY);
        activity.setMaxScore(new BigDecimal(maxScore));
        return activity;
    }

    private EvaluationCriteria criteria() {
        EvaluationCriteria criteria = new EvaluationCriteria();
        criteria.setFailedCap(new BigDecimal("4"));
        criteria.setPresentedThreshold(new BigDecimal("50"));
        criteria.setValid(true);
        criteria.setCriteriaVersion(1);
        return criteria;
    }

    private EvaluationPart part(EvaluationCriteria criteria, int position, String name,
            String weight, String minimum) {
        EvaluationPart part = new EvaluationPart(criteria, position, name,
                new BigDecimal(weight), minimum == null ? null : new BigDecimal(minimum));
        criteria.getParts().add(part);
        return part;
    }

    private void item(EvaluationPart part, Activity activity, String weight, String minimum) {
        part.getItems().add(new CriteriaItem(part, activity, new BigDecimal(weight),
                minimum == null ? null : new BigDecimal(minimum)));
    }

    private Grade grade(Activity activity, String score) {
        Grade grade = new Grade();
        grade.setActivity(activity);
        grade.setScore(new BigDecimal(score));
        return grade;
    }

    private Grade absent(Activity activity) {
        Grade grade = new Grade();
        grade.setActivity(activity);
        grade.setAbsent(true);
        return grade;
    }

    private Map<Long, Grade> grades(Grade... grades) {
        Map<Long, Grade> map = new HashMap<>();
        for (Grade grade : grades) {
            map.put(grade.getActivity().getId(), grade);
        }
        return map;
    }

    private CriteriaA criteriaA() {
        CriteriaA a = new CriteriaA();
        a.criteria = criteria();
        EvaluationPart teoria = part(a.criteria, 0, "Teoría", "50", "4");
        a.act1 = activity("act1", "10");
        item(teoria, a.act1, "10", null);
        a.act2 = activity("act2", "10");
        item(teoria, a.act2, "10", null);
        a.ex1 = activity("ex1", "10");
        item(teoria, a.ex1, "40", null);
        a.ex2 = activity("ex2", "10");
        item(teoria, a.ex2, "40", null);
        EvaluationPart practicas = part(a.criteria, 1, "Prácticas", "45", "3");
        a.proyecto = activity("proyecto", "10");
        item(practicas, a.proyecto, "100", null);
        EvaluationPart asistencia = part(a.criteria, 2, "Asistencia", "5", null);
        a.asistencia = activity("asistencia", "10");
        item(asistencia, a.asistencia, "100", null);
        return a;
    }

    private CriteriaB criteriaB() {
        CriteriaB b = new CriteriaB();
        b.criteria = criteria();
        EvaluationPart examen = part(b.criteria, 0, "Examen", "100", null);
        b.examen = activity("examen", "10");
        item(examen, b.examen, "100", null);
        return b;
    }

    private CriteriaC criteriaC() {
        CriteriaC c = new CriteriaC();
        c.criteria = criteria();
        EvaluationPart teoria = part(c.criteria, 0, "Teoría", "100", null);
        c.examen = activity("examen", "10");
        item(teoria, c.examen, "100", null);
        c.asistencia = activity("Asistencia a prácticas", "100");
        item(teoria, c.asistencia, "0", "80");
        return c;
    }

    private CriteriaD criteriaD() {
        CriteriaD d = new CriteriaD();
        d.criteria = criteria();
        EvaluationPart practicas = part(d.criteria, 0, "Prácticas", "100", null);
        d.practica = activity("práctica", "2");
        item(practicas, d.practica, "100", null);
        return d;
    }

    private CriteriaE criteriaE() {
        CriteriaE e = new CriteriaE();
        e.criteria = criteria();
        EvaluationPart teoria = part(e.criteria, 0, "Teoría", "50", null);
        teoria.setKeepFromOrdinary(true);
        teoria.setKeepThreshold(new BigDecimal("5"));
        e.examenTeoria = activity("examen de teoría", "10");
        item(teoria, e.examenTeoria, "100", null);
        EvaluationPart practicas = part(e.criteria, 1, "Prácticas", "50", "5");
        e.examenPractico = activity("examen práctico", "10");
        item(practicas, e.examenPractico, "100", null);
        return e;
    }

    private static class CriteriaA {
        private EvaluationCriteria criteria;
        private Activity act1;
        private Activity act2;
        private Activity ex1;
        private Activity ex2;
        private Activity proyecto;
        private Activity asistencia;
    }

    private static class CriteriaB {
        private EvaluationCriteria criteria;
        private Activity examen;
    }

    private static class CriteriaC {
        private EvaluationCriteria criteria;
        private Activity examen;
        private Activity asistencia;
    }

    private static class CriteriaD {
        private EvaluationCriteria criteria;
        private Activity practica;
    }

    private static class CriteriaE {
        private EvaluationCriteria criteria;
        private Activity examenTeoria;
        private Activity examenPractico;
    }

}
