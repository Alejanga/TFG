package com.uniovi.tfg.entities;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

@Entity
@Table(name = "evaluation_result", uniqueConstraints = @UniqueConstraint(columnNames = {
        "enrollment_id", "exam_call" }))
public class EvaluationResult {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "enrollment_id")
    private Enrollment enrollment;

    @Enumerated(EnumType.STRING)
    @Column(name = "exam_call", nullable = false)
    private ExamCall examCall;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ResultStatus status;

    private boolean notPresented;

    @Column(precision = 4, scale = 1)
    private BigDecimal finalScore;

    @Column(precision = 10, scale = 4)
    private BigDecimal rawScore;

    @Column(precision = 7, scale = 4)
    private BigDecimal presentedPercentage;

    private boolean minimumsMet;

    @Column(length = 2000)
    private String issues;

    private int criteriaVersion;

    private LocalDateTime calculatedAt;

    @ManyToOne
    @JoinColumn(name = "calculated_by_id")
    private User calculatedBy;

    @OneToMany(mappedBy = "result", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<ResultPart> parts = new ArrayList<>();

    @OneToMany(mappedBy = "result", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<ResultDetail> details = new ArrayList<>();

    @Version
    private Long version;

    public EvaluationResult() {
    }

    public EvaluationResult(Enrollment enrollment, ExamCall examCall) {
        this.enrollment = enrollment;
        this.examCall = examCall;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Enrollment getEnrollment() {
        return enrollment;
    }

    public void setEnrollment(Enrollment enrollment) {
        this.enrollment = enrollment;
    }

    public ExamCall getExamCall() {
        return examCall;
    }

    public void setExamCall(ExamCall examCall) {
        this.examCall = examCall;
    }

    public ResultStatus getStatus() {
        return status;
    }

    public void setStatus(ResultStatus status) {
        this.status = status;
    }

    public boolean isNotPresented() {
        return notPresented;
    }

    public void setNotPresented(boolean notPresented) {
        this.notPresented = notPresented;
    }

    public BigDecimal getFinalScore() {
        return finalScore;
    }

    public void setFinalScore(BigDecimal finalScore) {
        this.finalScore = finalScore;
    }

    public BigDecimal getRawScore() {
        return rawScore;
    }

    public void setRawScore(BigDecimal rawScore) {
        this.rawScore = rawScore;
    }

    public BigDecimal getPresentedPercentage() {
        return presentedPercentage;
    }

    public void setPresentedPercentage(BigDecimal presentedPercentage) {
        this.presentedPercentage = presentedPercentage;
    }

    public boolean isMinimumsMet() {
        return minimumsMet;
    }

    public void setMinimumsMet(boolean minimumsMet) {
        this.minimumsMet = minimumsMet;
    }

    public String getIssues() {
        return issues;
    }

    public void setIssues(String issues) {
        this.issues = issues;
    }

    public int getCriteriaVersion() {
        return criteriaVersion;
    }

    public void setCriteriaVersion(int criteriaVersion) {
        this.criteriaVersion = criteriaVersion;
    }

    public LocalDateTime getCalculatedAt() {
        return calculatedAt;
    }

    public void setCalculatedAt(LocalDateTime calculatedAt) {
        this.calculatedAt = calculatedAt;
    }

    public User getCalculatedBy() {
        return calculatedBy;
    }

    public void setCalculatedBy(User calculatedBy) {
        this.calculatedBy = calculatedBy;
    }

    public List<ResultPart> getParts() {
        return parts;
    }

    public void setParts(List<ResultPart> parts) {
        this.parts = parts;
    }

    public List<ResultDetail> getDetails() {
        return details;
    }

    public void setDetails(List<ResultDetail> details) {
        this.details = details;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public String getFinalText() {
        if (notPresented) {
            return "NP";
        }
        if (finalScore == null) {
            return "";
        }
        return finalScore.setScale(1, RoundingMode.HALF_UP).toPlainString().replace(".", ",");
    }

    public List<String> getIssuesList() {
        if (issues == null || issues.isEmpty()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Arrays.asList(issues.split("\n")));
    }

    public boolean isPassed() {
        // Sin cumplir los mínimos no se aprueba aunque el tope sea 5 o más
        return status == ResultStatus.CALCULATED && !notPresented && minimumsMet
                && finalScore != null && finalScore.compareTo(new BigDecimal("5")) >= 0;
    }

    public boolean hasKeptParts() {
        for (ResultPart part : parts) {
            if (part.isKept()) {
                return true;
            }
        }
        return false;
    }

    public ResultPart getPart(String name) {
        if (name == null) {
            return null;
        }
        for (ResultPart part : parts) {
            if (name.equalsIgnoreCase(part.getName())) {
                return part;
            }
        }
        return null;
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
        EvaluationResult other = (EvaluationResult) obj;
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
