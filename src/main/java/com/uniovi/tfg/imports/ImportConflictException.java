package com.uniovi.tfg.imports;

public class ImportConflictException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ImportConflictException(String message) {
        super(message);
    }

}
