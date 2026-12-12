package com.uniovi.tfg.entities;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import org.hibernate.annotations.ColumnDefault;
import org.springframework.format.annotation.DateTimeFormat;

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
    @Column(name = "part_name", length = 100)
    private String partName;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal maxScore;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @Column(name = "activity_date")
    private LocalDate date;

    @DateTimeFormat(pattern = "HH:mm")
    @Column(name = "activity_time")
    private LocalTime time;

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

    public String getPartName() {
        return partName;
    }

    public void setPartName(String partName) {
        this.partName = partName;
    }

    public BigDecimal getMaxScore() {
        return maxScore;
    }

    public void setMaxScore(BigDecimal maxScore) {
        this.maxScore = maxScore;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public LocalTime getTime() {
        return time;
    }

    public void setTime(LocalTime time) {
        this.time = time;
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

    public String getDateLabel() {
        if (type == ActivityType.EXAM) {
            return "Fecha del examen";
        }
        if (type == ActivityType.OTHER) {
            return "Fecha de entrega";
        }
        return "Fecha";
    }

    public String getTimeLabel() {
        if (type == ActivityType.EXAM) {
            return "Hora del examen";
        }
        if (type == ActivityType.OTHER) {
            return "Hora límite de entrega";
        }
        return "Hora";
    }

    public String getDateText() {
        if (date == null) {
            return null;
        }
        String text = date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        if (time != null) {
            text += " a las " + time.format(DateTimeFormatter.ofPattern("HH:mm"));
        }
        return text;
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
