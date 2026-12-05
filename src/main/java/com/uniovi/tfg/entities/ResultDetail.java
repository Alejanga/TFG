package com.uniovi.tfg.entities;

import java.math.BigDecimal;
import java.math.RoundingMode;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "result_detail")
public class ResultDetail {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "result_id")
    private EvaluationResult result;

    private int position;

    @Column(length = 100)
    private String partName;

    @Column(length = 150)
    private String activityName;

    @Column(precision = 6, scale = 2)
    private BigDecimal maxScore;

    @Column(precision = 5, scale = 2)
    private BigDecimal weightInPart;

    @Column(precision = 7, scale = 4)
    private BigDecimal weightInFinal;

    @Column(length = 30)
    private String gradeText;

    @Column(precision = 10, scale = 4)
    private BigDecimal contribution;

    @Column(precision = 10, scale = 4)
    private BigDecimal minimum;

    private boolean minimumMet;

    public ResultDetail() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public EvaluationResult getResult() {
        return result;
    }

    public void setResult(EvaluationResult result) {
        this.result = result;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    public String getPartName() {
        return partName;
    }

    public void setPartName(String partName) {
        this.partName = partName;
    }

    public String getActivityName() {
        return activityName;
    }

    public void setActivityName(String activityName) {
        this.activityName = activityName;
    }

    public BigDecimal getMaxScore() {
        return maxScore;
    }

    public void setMaxScore(BigDecimal maxScore) {
        this.maxScore = maxScore;
    }

    public BigDecimal getWeightInPart() {
        return weightInPart;
    }

    public void setWeightInPart(BigDecimal weightInPart) {
        this.weightInPart = weightInPart;
    }

    public BigDecimal getWeightInFinal() {
        return weightInFinal;
    }

    public void setWeightInFinal(BigDecimal weightInFinal) {
        this.weightInFinal = weightInFinal;
    }

    public String getGradeText() {
        return gradeText;
    }

    public void setGradeText(String gradeText) {
        this.gradeText = gradeText;
    }

    public BigDecimal getContribution() {
        return contribution;
    }

    public void setContribution(BigDecimal contribution) {
        this.contribution = contribution;
    }

    public BigDecimal getMinimum() {
        return minimum;
    }

    public void setMinimum(BigDecimal minimum) {
        this.minimum = minimum;
    }

    public boolean isMinimumMet() {
        return minimumMet;
    }

    public void setMinimumMet(boolean minimumMet) {
        this.minimumMet = minimumMet;
    }

    public String getContributionText() {
        return twoDecimals(contribution);
    }

    public String getWeightInFinalText() {
        return twoDecimals(weightInFinal);
    }

    // Las notas numéricas se muestran con su escala: "7,2 de 12"
    public String getGradeLabel() {
        if (gradeText == null || gradeText.isEmpty()
                || !Character.isDigit(gradeText.charAt(0)) || maxScore == null) {
            return gradeText;
        }
        return gradeText + " de "
                + maxScore.stripTrailingZeros().toPlainString().replace(".", ",");
    }

    private String twoDecimals(BigDecimal value) {
        if (value == null) {
            return "";
        }
        return value.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
                .replace(".", ",");
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((id == null) ? 0 : id.hashCode());
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        ResultDetail other = (ResultDetail) obj;
        if (id == null) {
            if (other.id != null) {
                return false;
            }
        } else if (!id.equals(other.id)) {
            return false;
        }
        return true;
    }

}
