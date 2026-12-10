package com.uniovi.tfg.evaluation;

import com.uniovi.tfg.util.CountText;

public class CalculationSummary {

    private int calculated;
    private int notPresented;
    private int pending;
    private int failedMinimums;
    private int passed;
    private int skipped;

    public int getCalculated() {
        return calculated;
    }

    public int getNotPresented() {
        return notPresented;
    }

    public int getPending() {
        return pending;
    }

    public int getFailedMinimums() {
        return failedMinimums;
    }

    public int getPassed() {
        return passed;
    }

    public int getSkipped() {
        return skipped;
    }

    public void addCalculated() {
        calculated++;
    }

    public void addNotPresented() {
        notPresented++;
    }

    public void addPending() {
        pending++;
    }

    public void addFailedMinimums() {
        failedMinimums++;
    }

    public void addPassed() {
        passed++;
    }

    public void addSkipped() {
        skipped++;
    }

    public String getText() {
        int total = calculated + notPresented + pending;
        StringBuilder text = new StringBuilder();
        text.append("Resultados calculados para ")
                .append(CountText.of(total, "alumno", "alumnos")).append(": ")
                .append(calculated).append(" con nota (")
                .append(CountText.of(passed, "aprobado", "aprobados")).append(" y ")
                .append(CountText.of(failedMinimums, "que no cumple algún mínimo",
                        "que no cumplen algún mínimo"))
                .append("), ")
                .append(CountText.of(notPresented, "no presentado", "no presentados"))
                .append(" y ")
                .append(CountText.of(pending, "pendiente de alguna nota",
                        "pendientes de alguna nota"))
                .append(".");
        if (skipped > 0) {
            text.append(skipped == 1 ? " No se calcula " : " No se calculan ")
                    .append(CountText.of(skipped, "alumno", "alumnos"))
                    .append(skipped == 1 ? " que ya aprobó en una convocatoria anterior."
                            : " que ya aprobaron en una convocatoria anterior.");
        }
        return text.toString();
    }

}
