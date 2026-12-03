package com.uniovi.tfg.entities;

public enum MaterialType {

    SLIDES("Diapositivas"), SCRIPT("Guion"), OTHER("Otro");

    private final String name;

    MaterialType(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

}
