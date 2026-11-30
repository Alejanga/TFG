package com.uniovi.tfg.imports;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class ImportPreview implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long academicYearId;
    private String fileName;
    private SiesFile file;
    private List<ImportIssue> issues = new ArrayList<>();
    private List<String> warnings = new ArrayList<>();
    private List<ImportChange> changes = new ArrayList<>();
    private List<String> missing = new ArrayList<>();
    private Set<String> missingGroupCodes = new TreeSet<>();
    private String signature;

    public ImportPreview() {
    }

    public int countOf(ImportChangeType type) {
        int count = 0;
        for (ImportChange change : changes) {
            if (change.getType() == type) {
                count++;
            }
        }
        return count;
    }

    public List<ImportChange> changesOf(ImportChangeType type) {
        List<ImportChange> result = new ArrayList<>();
        for (ImportChange change : changes) {
            if (change.getType() == type) {
                result.add(change);
            }
        }
        return result;
    }

    public boolean isConfirmable() {
        return file != null && file.isReadable() && issues.isEmpty();
    }

    public Long getAcademicYearId() {
        return academicYearId;
    }

    public void setAcademicYearId(Long academicYearId) {
        this.academicYearId = academicYearId;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public SiesFile getFile() {
        return file;
    }

    public void setFile(SiesFile file) {
        this.file = file;
    }

    public List<ImportIssue> getIssues() {
        return issues;
    }

    public void setIssues(List<ImportIssue> issues) {
        this.issues = issues;
    }

    public List<String> getWarnings() {
        return warnings;
    }

    public void setWarnings(List<String> warnings) {
        this.warnings = warnings;
    }

    public List<ImportChange> getChanges() {
        return changes;
    }

    public void setChanges(List<ImportChange> changes) {
        this.changes = changes;
    }

    public List<String> getMissing() {
        return missing;
    }

    public void setMissing(List<String> missing) {
        this.missing = missing;
    }

    public Set<String> getMissingGroupCodes() {
        return missingGroupCodes;
    }

    public void setMissingGroupCodes(Set<String> missingGroupCodes) {
        this.missingGroupCodes = missingGroupCodes;
    }

    public String getSignature() {
        return signature;
    }

    public void setSignature(String signature) {
        this.signature = signature;
    }

}
