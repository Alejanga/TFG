package com.uniovi.tfg.entities;

public enum ActivityType {

    EXAM("Examen"), OTHER("Otra actividad");

    private final String name;

    ActivityType(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

}
