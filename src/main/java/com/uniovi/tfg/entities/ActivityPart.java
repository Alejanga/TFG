package com.uniovi.tfg.entities;

public enum ActivityPart {

    THEORY("Teoría"), PRACTICE("Prácticas");

    private final String name;

    ActivityPart(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public String getLowerName() {
        return this == THEORY ? "teoría" : "prácticas";
    }

}
