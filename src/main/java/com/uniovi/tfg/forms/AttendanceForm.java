package com.uniovi.tfg.forms;

import java.util.HashMap;
import java.util.Map;

import com.uniovi.tfg.entities.AttendanceStatus;

public class AttendanceForm {

    private Long version;
    private Map<Long, AttendanceStatus> statuses = new HashMap<>();

    public AttendanceForm() {
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public Map<Long, AttendanceStatus> getStatuses() {
        return statuses;
    }

    public void setStatuses(Map<Long, AttendanceStatus> statuses) {
        this.statuses = statuses;
    }

}
