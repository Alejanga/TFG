package com.uniovi.tfg.imports;

public enum ImportChangeType {

    NEW("Alta"), GROUP_CHANGE("Cambio de grupo"), DATA_CHANGE("Cambio de datos"),
    UNCHANGED("Sin cambios");

    private final String name;

    ImportChangeType(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

}
