package com.uniovi.tfg.imports;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SiesFile implements Serializable {

    private static final long serialVersionUID = 1L;

    private boolean readable;
    private String subjectName;
    private String academicYearName;
    private List<ImportRow> rows = new ArrayList<>();
    private List<ImportIssue> issues = new ArrayList<>();
    private Map<String, String> groupLabels = new LinkedHashMap<>();

    public SiesFile() {
    }

    public boolean isReadable() {
        return readable;
    }

    public void setReadable(boolean readable) {
        this.readable = readable;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public void setSubjectName(String subjectName) {
        this.subjectName = subjectName;
    }

    public String getAcademicYearName() {
        return academicYearName;
    }

    public void setAcademicYearName(String academicYearName) {
        this.academicYearName = academicYearName;
    }

    public List<ImportRow> getRows() {
        return rows;
    }

    public void setRows(List<ImportRow> rows) {
        this.rows = rows;
    }

    public List<ImportIssue> getIssues() {
        return issues;
    }

    public void setIssues(List<ImportIssue> issues) {
        this.issues = issues;
    }

    public Map<String, String> getGroupLabels() {
        return groupLabels;
    }

    public void setGroupLabels(Map<String, String> groupLabels) {
        this.groupLabels = groupLabels;
    }

}
