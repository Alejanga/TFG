package com.uniovi.tfg.entities;

public enum AttendanceStatus {

    PRESENT("Presente"), ABSENT("Ausente"), PENDING("Pendiente");

    private final String name;

    AttendanceStatus(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

}
