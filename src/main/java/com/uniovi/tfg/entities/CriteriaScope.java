package com.uniovi.tfg.entities;

import java.util.List;

public enum CriteriaScope {

    ORDINARY("Ordinaria", List.of(ExamCall.ORDINARY)),
    EXTRAORDINARY("Extraordinarias", List.of(ExamCall.EARLY_GRADUATION,
            ExamCall.EARLY_JANUARY, ExamCall.EXTRAORDINARY_MAY,
            ExamCall.EXTRAORDINARY_JUNE));

    private final String name;
    private final List<ExamCall> calls;

    CriteriaScope(String name, List<ExamCall> calls) {
        this.name = name;
        this.calls = calls;
    }

    public String getName() {
        return name;
    }

    public List<ExamCall> getCalls() {
        return calls;
    }

}
