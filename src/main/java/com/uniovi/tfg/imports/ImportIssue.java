package com.uniovi.tfg.imports;

import java.io.Serializable;

public class ImportIssue implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer rowNumber;
    private String field;
    private String message;

    public ImportIssue(Integer rowNumber, String field, String message) {
        this.rowNumber = rowNumber;
        this.field = field;
        this.message = message;
    }

    public String getText() {
        if (rowNumber != null && field != null && !field.isEmpty()) {
            return "Fila " + rowNumber + ", " + field + ": " + message;
        }
        if (rowNumber != null) {
            return "Fila " + rowNumber + ": " + message;
        }
        return message;
    }

    public Integer getRowNumber() {
        return rowNumber;
    }

    public void setRowNumber(Integer rowNumber) {
        this.rowNumber = rowNumber;
    }

    public String getField() {
        return field;
    }

    public void setField(String field) {
        this.field = field;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

}
