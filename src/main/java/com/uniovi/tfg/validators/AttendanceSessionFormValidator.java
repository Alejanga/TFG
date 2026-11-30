package com.uniovi.tfg.validators;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

import com.uniovi.tfg.entities.AttendanceSession;
import com.uniovi.tfg.services.AttendanceSessionsService;

@Component
public class AttendanceSessionFormValidator implements Validator {

    private final AttendanceSessionsService attendanceSessionsService;

    public AttendanceSessionFormValidator(AttendanceSessionsService attendanceSessionsService) {
        this.attendanceSessionsService = attendanceSessionsService;
    }

    @Override
    public boolean supports(Class<?> clazz) {
        return AttendanceSession.class.equals(clazz);
    }

    @Override
    public void validate(Object target, Errors errors) {
        AttendanceSession session = (AttendanceSession) target;

        if (session.getGroup() == null) {
            errors.rejectValue("group", "Error.empty");
        } else if (session.getAcademicYear() != null
                && !session.getGroup().getAcademicYear().getId().equals(session.getAcademicYear().getId())) {
            errors.rejectValue("group", "Error.attendance.group.course");
        }

        if (!errors.hasFieldErrors("date")) {
            if (session.getDate() == null) {
                errors.rejectValue("date", "Error.empty");
            } else if (session.getAcademicYear() != null
                    && (session.getDate().isBefore(session.getAcademicYear().getStartDate())
                            || session.getDate().isAfter(session.getAcademicYear().getEndDate()))) {
                errors.rejectValue("date", "Error.attendance.date.range");
            }
        }

        if (!errors.hasFieldErrors("startTime") && session.getStartTime() == null) {
            errors.rejectValue("startTime", "Error.empty");
        }

        if (session.getDescription() != null && session.getDescription().trim().length() > 500) {
            errors.rejectValue("description", "Error.attendance.description.length");
        }

        if (session.getGroup() != null && session.getDate() != null && session.getStartTime() != null) {
            // Puede ser la sesión que se está editando
            AttendanceSession other = attendanceSessionsService.getSessionAt(session.getGroup(),
                    session.getDate(), session.getStartTime());
            if (other != null && !other.getId().equals(session.getId())) {
                errors.rejectValue("startTime", "Error.attendance.duplicate");
            }
        }

        if (session.getId() != null && session.getGroup() != null) {
            AttendanceSession stored = attendanceSessionsService.getSession(session.getId());
            if (stored != null && !stored.getGroup().getId().equals(session.getGroup().getId())
                    && attendanceSessionsService.hasRegisteredAttendance(stored)) {
                errors.rejectValue("group", "Error.attendance.group.locked");
            }
        }
    }

}
