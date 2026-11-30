package com.uniovi.tfg.entities;

public enum GroupType {

    THEORY("Teoría"), PRACTICE("Prácticas"), OTHER("Otro");

    private final String name;

    GroupType(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

}
