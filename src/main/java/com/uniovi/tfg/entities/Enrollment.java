package com.uniovi.tfg.entities;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

@Entity
@Table(name = "enrollment", uniqueConstraints = @UniqueConstraint(columnNames = { "student_id", "academic_year_id" }))
public class Enrollment {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "student_id")
    private Student student;

    @ManyToOne(optional = false)
    @JoinColumn(name = "academic_year_id")
    private AcademicYear academicYear;

    private Integer callsUsed;

    private Integer enrollmentCount;

    private boolean differentiatedEvaluation;

    private boolean erasmus;

    @ManyToMany
    @JoinTable(name = "enrollment_group", joinColumns = @JoinColumn(name = "enrollment_id"), inverseJoinColumns = @JoinColumn(name = "group_id"))
    private Set<ClassGroup> groups = new HashSet<>();

    @Version
    private Long version;

    // Orden alfabético en castellano, para que las tildes no queden al final
    public static Comparator<Enrollment> byStudentName() {
        Collator collator = Collator.getInstance(Locale.of("es", "ES"));
        return Comparator
                .comparing((Enrollment enrollment) -> enrollment.getStudent().getLastName(),
                        collator)
                .thenComparing(enrollment -> enrollment.getStudent().getName(), collator);
    }

    public Enrollment() {
    }

    public Enrollment(Student student, AcademicYear academicYear) {
        this.student = student;
        this.academicYear = academicYear;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Student getStudent() {
        return student;
    }

    public void setStudent(Student student) {
        this.student = student;
    }

    public AcademicYear getAcademicYear() {
        return academicYear;
    }

    public void setAcademicYear(AcademicYear academicYear) {
        this.academicYear = academicYear;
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

    public Set<ClassGroup> getGroups() {
        return groups;
    }

    public void setGroups(Set<ClassGroup> groups) {
        this.groups = groups;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public String getGroupCodes() {
        List<String> codes = new ArrayList<>();
        for (ClassGroup group : groups) {
            codes.add(group.getCode());
        }
        Collections.sort(codes);
        return String.join(", ", codes);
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
        Enrollment other = (Enrollment) obj;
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
