package com.uniovi.tfg.entities;

public enum ExamCall {

    ORDINARY("Ordinaria"), EXTRAORDINARY("Extraordinaria");

    private final String name;

    ExamCall(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

}
