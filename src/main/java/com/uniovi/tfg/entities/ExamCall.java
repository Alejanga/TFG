package com.uniovi.tfg.entities;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public enum ExamCall {

    ORDINARY("Ordinaria", "Convocatoria ordinaria"),
    EARLY_GRADUATION("Adelantada por finalización de estudios",
            "Convocatoria adelantada por finalización de estudios"),
    EARLY_JANUARY("Adelantada de enero", "Convocatoria adelantada de enero"),
    EXTRAORDINARY_MAY("Extraordinaria de mayo", "Convocatoria extraordinaria de mayo"),
    EXTRAORDINARY_JUNE("Extraordinaria de junio", "Convocatoria extraordinaria de junio");

    private final String name;
    private final String title;

    ExamCall(String name, String title) {
        this.name = name;
        this.title = title;
    }

    public String getName() {
        return name;
    }

    public String getTitle() {
        return title;
    }

    public boolean isExtraordinary() {
        return this != ORDINARY;
    }

    public boolean dependsOnOrdinary() {
        return this == EXTRAORDINARY_MAY || this == EXTRAORDINARY_JUNE;
    }

    // Convocatorias anteriores en el tiempo, de la primera a la última
    public List<ExamCall> getPreviousCalls() {
        if (this == EARLY_JANUARY) {
            return List.of(EARLY_GRADUATION);
        }
        if (this == ORDINARY) {
            return List.of(EARLY_GRADUATION, EARLY_JANUARY);
        }
        if (this == EXTRAORDINARY_MAY || this == EXTRAORDINARY_JUNE) {
            return List.of(EARLY_GRADUATION, EARLY_JANUARY, ORDINARY);
        }
        return List.of();
    }

    public List<ExamCall> getLaterCalls() {
        List<ExamCall> laterCalls = new ArrayList<>();
        for (ExamCall call : values()) {
            if (call.getPreviousCalls().contains(this)) {
                laterCalls.add(call);
            }
        }
        return laterCalls;
    }

    public String getPassedText() {
        return "Aprobado en la " + name.substring(0, 1).toLowerCase(Locale.ROOT)
                + name.substring(1);
    }

    public CriteriaScope getScope() {
        return isExtraordinary() ? CriteriaScope.EXTRAORDINARY : CriteriaScope.ORDINARY;
    }

}
