package com.uniovi.tfg.entities;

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

    public CriteriaScope getScope() {
        return isExtraordinary() ? CriteriaScope.EXTRAORDINARY : CriteriaScope.ORDINARY;
    }

}
