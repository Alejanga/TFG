package com.uniovi.tfg.forms;

import java.math.BigDecimal;

public class PartForm {

    private String originalName;
    private String name;
    private BigDecimal weight;
    private BigDecimal minimum;
    private boolean keepFromOrdinary;
    private BigDecimal keepThreshold;

    public PartForm() {
    }

    public String getOriginalName() {
        return originalName;
    }

    public void setOriginalName(String originalName) {
        this.originalName = originalName;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getWeight() {
        return weight;
    }

    public void setWeight(BigDecimal weight) {
        this.weight = weight;
    }

    public BigDecimal getMinimum() {
        return minimum;
    }

    public void setMinimum(BigDecimal minimum) {
        this.minimum = minimum;
    }

    public boolean isKeepFromOrdinary() {
        return keepFromOrdinary;
    }

    public void setKeepFromOrdinary(boolean keepFromOrdinary) {
        this.keepFromOrdinary = keepFromOrdinary;
    }

    public BigDecimal getKeepThreshold() {
        return keepThreshold;
    }

    public void setKeepThreshold(BigDecimal keepThreshold) {
        this.keepThreshold = keepThreshold;
    }

}
