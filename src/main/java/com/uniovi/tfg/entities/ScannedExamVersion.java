package com.uniovi.tfg.entities;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "scanned_exam_version", uniqueConstraints = @UniqueConstraint(columnNames = {
        "scanned_exam_id", "number" }))
public class ScannedExamVersion {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "scanned_exam_id")
    private ScannedExam scannedExam;

    @Column(nullable = false)
    private int number;

    @ManyToOne(optional = false)
    @JoinColumn(name = "stored_file_id")
    private StoredFile file;

    @Column(nullable = false)
    private LocalDateTime uploadDate;

    @ManyToOne(optional = false)
    @JoinColumn(name = "uploaded_by_id")
    private User uploadedBy;

    public ScannedExamVersion() {
    }

    public ScannedExamVersion(ScannedExam scannedExam, int number, StoredFile file,
            LocalDateTime uploadDate, User uploadedBy) {
        this.scannedExam = scannedExam;
        this.number = number;
        this.file = file;
        this.uploadDate = uploadDate;
        this.uploadedBy = uploadedBy;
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

    public int getNumber() {
        return number;
    }

    public void setNumber(int number) {
        this.number = number;
    }

    public StoredFile getFile() {
        return file;
    }

    public void setFile(StoredFile file) {
        this.file = file;
    }

    public LocalDateTime getUploadDate() {
        return uploadDate;
    }

    public void setUploadDate(LocalDateTime uploadDate) {
        this.uploadDate = uploadDate;
    }

    public User getUploadedBy() {
        return uploadedBy;
    }

    public void setUploadedBy(User uploadedBy) {
        this.uploadedBy = uploadedBy;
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
        ScannedExamVersion other = (ScannedExamVersion) obj;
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
