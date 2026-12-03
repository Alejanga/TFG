package com.uniovi.tfg.entities;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "exam_reassignment")
public class ExamReassignment {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "scanned_exam_id")
    private ScannedExam scannedExam;

    @ManyToOne(optional = false)
    @JoinColumn(name = "previous_activity_id")
    private Activity previousActivity;

    @ManyToOne(optional = false)
    @JoinColumn(name = "new_activity_id")
    private Activity newActivity;

    @ManyToOne(optional = false)
    @JoinColumn(name = "previous_enrollment_id")
    private Enrollment previousEnrollment;

    @ManyToOne(optional = false)
    @JoinColumn(name = "new_enrollment_id")
    private Enrollment newEnrollment;

    @Column(nullable = false)
    private LocalDateTime changeDate;

    @ManyToOne(optional = false)
    @JoinColumn(name = "changed_by_id")
    private User changedBy;

    public ExamReassignment() {
    }

    public ExamReassignment(ScannedExam scannedExam, Activity previousActivity,
            Activity newActivity, Enrollment previousEnrollment, Enrollment newEnrollment,
            LocalDateTime changeDate, User changedBy) {
        this.scannedExam = scannedExam;
        this.previousActivity = previousActivity;
        this.newActivity = newActivity;
        this.previousEnrollment = previousEnrollment;
        this.newEnrollment = newEnrollment;
        this.changeDate = changeDate;
        this.changedBy = changedBy;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public ScannedExam getScannedExam() {
        return scannedExam;
    }

    public void setScannedExam(ScannedExam scannedExam) {
        this.scannedExam = scannedExam;
    }

    public Activity getPreviousActivity() {
        return previousActivity;
    }

    public void setPreviousActivity(Activity previousActivity) {
        this.previousActivity = previousActivity;
    }

    public Activity getNewActivity() {
        return newActivity;
    }

    public void setNewActivity(Activity newActivity) {
        this.newActivity = newActivity;
    }

    public Enrollment getPreviousEnrollment() {
        return previousEnrollment;
    }

    public void setPreviousEnrollment(Enrollment previousEnrollment) {
        this.previousEnrollment = previousEnrollment;
    }

    public Enrollment getNewEnrollment() {
        return newEnrollment;
    }

    public void setNewEnrollment(Enrollment newEnrollment) {
        this.newEnrollment = newEnrollment;
    }

    public LocalDateTime getChangeDate() {
        return changeDate;
    }

    public void setChangeDate(LocalDateTime changeDate) {
        this.changeDate = changeDate;
    }

    public User getChangedBy() {
        return changedBy;
    }

    public void setChangedBy(User changedBy) {
        this.changedBy = changedBy;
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
        ExamReassignment other = (ExamReassignment) obj;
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
