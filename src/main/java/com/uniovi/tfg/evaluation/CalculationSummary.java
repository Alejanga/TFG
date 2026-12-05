package com.uniovi.tfg.evaluation;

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
        text.append("Resultados calculados para ").append(total).append(" alumnos: ")
                .append(calculated).append(" con nota (").append(passed)
                .append(" aprobados y ").append(failedMinimums)
                .append(" que no cumplen algún mínimo), ").append(notPresented)
                .append(" no presentados y ").append(pending)
                .append(" pendientes de alguna nota.");
        if (skipped > 0) {
            text.append(" No se calculan ").append(skipped)
                    .append(" alumnos que aprobaron en la convocatoria ordinaria.");
        }
        return text.toString();
    }

}
