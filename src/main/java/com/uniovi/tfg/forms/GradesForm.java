package com.uniovi.tfg.forms;

import java.util.HashMap;
import java.util.Map;

public class GradesForm {

    private Long activityId;
    private Long groupId;
    private boolean confirmRemovals;
    private Map<Long, String> values = new HashMap<>();
    private Map<Long, Long> versions = new HashMap<>();

    public GradesForm() {
    }

    public Long getActivityId() {
        return activityId;
    }

    public void setActivityId(Long activityId) {
        this.activityId = activityId;
    }

    public Long getGroupId() {
        return groupId;
    }

    public void setGroupId(Long groupId) {
        this.groupId = groupId;
    }

    public boolean isConfirmRemovals() {
        return confirmRemovals;
    }

    public void setConfirmRemovals(boolean confirmRemovals) {
        this.confirmRemovals = confirmRemovals;
    }

    public Map<Long, String> getValues() {
        return values;
    }

    public void setValues(Map<Long, String> values) {
        this.values = values;
    }

    public Map<Long, Long> getVersions() {
        return versions;
    }

    public void setVersions(Map<Long, Long> versions) {
        this.versions = versions;
    }

}
