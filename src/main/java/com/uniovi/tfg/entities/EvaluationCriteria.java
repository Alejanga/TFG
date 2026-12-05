package com.uniovi.tfg.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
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
@Table(name = "evaluation_criteria", uniqueConstraints = @UniqueConstraint(columnNames = {
        "academic_year_id", "exam_call" }))
public class EvaluationCriteria {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "academic_year_id", updatable = false)
    private AcademicYear academicYear;

    @Enumerated(EnumType.STRING)
    @Column(name = "exam_call", nullable = false, updatable = false)
    private ExamCall examCall;

    @Column(nullable = false, precision = 4, scale = 2)
    private BigDecimal failedCap;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal presentedThreshold;

    private boolean valid;

    private int criteriaVersion;

    private LocalDateTime updatedAt;

    @ManyToOne
    @JoinColumn(name = "updated_by_id")
    private User updatedBy;

    @OneToMany(mappedBy = "criteria", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<EvaluationPart> parts = new ArrayList<>();

    @Version
    private Long version;

    public EvaluationCriteria() {
    }

    public EvaluationCriteria(AcademicYear academicYear, ExamCall examCall) {
        this.academicYear = academicYear;
        this.examCall = examCall;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public AcademicYear getAcademicYear() {
        return academicYear;
    }

    public void setAcademicYear(AcademicYear academicYear) {
        this.academicYear = academicYear;
    }

    public ExamCall getExamCall() {
        return examCall;
    }

    public void setExamCall(ExamCall examCall) {
        this.examCall = examCall;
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

    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }

    public int getCriteriaVersion() {
        return criteriaVersion;
    }

    public void setCriteriaVersion(int criteriaVersion) {
        this.criteriaVersion = criteriaVersion;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public User getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(User updatedBy) {
        this.updatedBy = updatedBy;
    }

    public List<EvaluationPart> getParts() {
        return parts;
    }

    public void setParts(List<EvaluationPart> parts) {
        this.parts = parts;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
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
        EvaluationCriteria other = (EvaluationCriteria) obj;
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
