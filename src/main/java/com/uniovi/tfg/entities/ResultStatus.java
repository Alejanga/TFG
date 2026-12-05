package com.uniovi.tfg.entities;

public enum ResultStatus {

    CALCULATED("Calculado"), PENDING("Pendiente"), OUTDATED("Desactualizado");

    private final String name;

    ResultStatus(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

}
