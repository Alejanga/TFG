package com.uniovi.tfg.imports;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ImportRow implements Serializable {

    private static final long serialVersionUID = 1L;

    private int rowNumber;
    private String uo;
    private String dni;
    private String name;
    private String lastName;
    private String email;
    private Integer callsUsed;
    private Integer enrollmentCount;
    private boolean differentiatedEvaluation;
    private boolean erasmus;
    private List<String> groupCodes = new ArrayList<>();

    public ImportRow() {
    }

    public boolean sameData(ImportRow other) {
        if (other == null) {
            return false;
        }
        return Objects.equals(uo, other.uo)
                && Objects.equals(dni, other.dni)
                && Objects.equals(name, other.name)
                && Objects.equals(lastName, other.lastName)
                && Objects.equals(email, other.email)
                && Objects.equals(callsUsed, other.callsUsed)
                && Objects.equals(enrollmentCount, other.enrollmentCount)
                && differentiatedEvaluation == other.differentiatedEvaluation
                && erasmus == other.erasmus
                && Objects.equals(groupCodes, other.groupCodes);
    }

    public int getRowNumber() {
        return rowNumber;
    }

    public void setRowNumber(int rowNumber) {
        this.rowNumber = rowNumber;
    }

    public String getUo() {
        return uo;
    }

    public void setUo(String uo) {
        this.uo = uo;
    }

    public String getDni() {
        return dni;
    }

    public void setDni(String dni) {
        this.dni = dni;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Integer getCallsUsed() {
        return callsUsed;
    }

    public void setCallsUsed(Integer callsUsed) {
        this.callsUsed = callsUsed;
    }

    public Integer getEnrollmentCount() {
        return enrollmentCount;
    }

    public void setEnrollmentCount(Integer enrollmentCount) {
        this.enrollmentCount = enrollmentCount;
    }

    public boolean isDifferentiatedEvaluation() {
        return differentiatedEvaluation;
    }

    public void setDifferentiatedEvaluation(boolean differentiatedEvaluation) {
        this.differentiatedEvaluation = differentiatedEvaluation;
    }

    public boolean isErasmus() {
        return erasmus;
    }

    public void setErasmus(boolean erasmus) {
        this.erasmus = erasmus;
    }

    public List<String> getGroupCodes() {
        return groupCodes;
    }

    public void setGroupCodes(List<String> groupCodes) {
        this.groupCodes = groupCodes;
    }

}
