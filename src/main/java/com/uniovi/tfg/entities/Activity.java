package com.uniovi.tfg.entities;

import java.math.BigDecimal;

import org.hibernate.annotations.ColumnDefault;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

@Entity
@Table(name = "activity", uniqueConstraints = @UniqueConstraint(columnNames = { "academic_year_id",
        "exam_call", "name" }))
public class Activity {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "academic_year_id", updatable = false)
    private AcademicYear academicYear;

    @Column(length = 150, nullable = false)
    private String name;

    @Column(length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "exam_call", nullable = false)
    private ExamCall examCall;

    // Las actividades que ya existían quedan como otra actividad.
    @Enumerated(EnumType.STRING)
    @ColumnDefault("'OTHER'")
    @Column(name = "activity_type", length = 10, nullable = false)
    private ActivityType type = ActivityType.OTHER;

    // Puede ser null en la base de datos solo en las actividades creadas antes de que existiera la parte
    @Enumerated(EnumType.STRING)
    @Column(name = "activity_part", length = 10)
    private ActivityPart part;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal maxScore;

    @Version
    private Long version;

    public Activity() {
    }

    public Activity(AcademicYear academicYear, String name, ExamCall examCall,
            BigDecimal maxScore) {
        this.academicYear = academicYear;
        this.name = name;
        this.examCall = examCall;
        this.maxScore = maxScore;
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public ExamCall getExamCall() {
        return examCall;
    }

    public void setExamCall(ExamCall examCall) {
        this.examCall = examCall;
    }

    public ActivityType getType() {
        return type;
    }

    public void setType(ActivityType type) {
        this.type = type;
    }

    public ActivityPart getPart() {
        return part;
    }

    public void setPart(ActivityPart part) {
        this.part = part;
    }

    public BigDecimal getMaxScore() {
        return maxScore;
    }

    public void setMaxScore(BigDecimal maxScore) {
        this.maxScore = maxScore;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public String getMaxScoreText() {
        return maxScore.stripTrailingZeros().toPlainString().replace(".", ",");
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
        Activity other = (Activity) obj;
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
