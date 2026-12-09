package com.uniovi.tfg.entities;

public enum MaterialType {

    THEORY("Teoría"), PRACTICE("Prácticas");

    private final String name;

    MaterialType(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

}
