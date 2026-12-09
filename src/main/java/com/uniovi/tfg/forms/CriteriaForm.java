package com.uniovi.tfg.forms;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.uniovi.tfg.entities.AcademicYear;

public class CriteriaForm {

    private String examCall;
    private Long version;
    private BigDecimal failedCap;
    private BigDecimal presentedThreshold;
    private String action;
    private Integer removePart;
    private List<PartForm> parts = new ArrayList<>();
    private List<ItemForm> items = new ArrayList<>();
    private AcademicYear academicYear;

    public CriteriaForm() {
    }

    public String getExamCall() {
        return examCall;
    }

    public void setExamCall(String examCall) {
        this.examCall = examCall;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public BigDecimal getFailedCap() {
        return failedCap;
    }

    public void setFailedCap(BigDecimal failedCap) {
        this.failedCap = failedCap;
    }

    public BigDecimal getPresentedThreshold() {
        return presentedThreshold;
    }

    public void setPresentedThreshold(BigDecimal presentedThreshold) {
        this.presentedThreshold = presentedThreshold;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public Integer getRemovePart() {
        return removePart;
    }

    public void setRemovePart(Integer removePart) {
        this.removePart = removePart;
    }

    public List<PartForm> getParts() {
        return parts;
    }

    public void setParts(List<PartForm> parts) {
        this.parts = parts;
    }

    public List<ItemForm> getItems() {
        return items;
    }

    public void setItems(List<ItemForm> items) {
        this.items = items;
    }

    public AcademicYear getAcademicYear() {
        return academicYear;
    }

    public void setAcademicYear(AcademicYear academicYear) {
        this.academicYear = academicYear;
    }

}
