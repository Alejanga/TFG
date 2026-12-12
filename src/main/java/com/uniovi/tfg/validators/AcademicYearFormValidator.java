package com.uniovi.tfg.validators;

import java.time.LocalDate;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.services.AcademicYearsService;

@Component
public class AcademicYearFormValidator implements Validator {

    private final AcademicYearsService academicYearsService;

    public AcademicYearFormValidator(AcademicYearsService academicYearsService) {
        this.academicYearsService = academicYearsService;
    }

    @Override
    public boolean supports(Class<?> clazz) {
        return AcademicYear.class.equals(clazz);
    }

    @Override
    public void validate(Object target, Errors errors) {
        AcademicYear academicYear = (AcademicYear) target;

        boolean startYearValid = validateYear(errors, "startYear", academicYear.getStartYear());
        boolean endYearValid = validateYear(errors, "endYear", academicYear.getEndYear());

        if (startYearValid && endYearValid
                && academicYear.getEndYear().intValue() != academicYear.getStartYear().intValue() + 1) {
            errors.rejectValue("endYear", "Error.course.endYear.consecutive");
        }
        if (startYearValid && endYearValid) {
            // Puede ser el curso que se está editando
            AcademicYear other = academicYearsService.getAcademicYearOfSubject(
                    academicYear.getSubject(), academicYear.getStartYear());
            if (other != null && !other.getId().equals(academicYear.getId())) {
                errors.rejectValue("startYear", "Error.course.duplicate");
            }
        }

        LocalDate startDate = academicYear.getStartDate();
        LocalDate endDate = academicYear.getEndDate();
        boolean startDateValid = validateDate(errors, "startDate", startDate);
        boolean endDateValid = validateDate(errors, "endDate", endDate);

        if (startDateValid && endDateValid && endDate.isBefore(startDate)) {
            errors.rejectValue("endDate", "Error.course.endDate.before");
        }

        if (startYearValid && endYearValid) {
            if (startDateValid
                    && (startDate.getYear() < academicYear.getStartYear()
                            || startDate.getYear() > academicYear.getEndYear())) {
                errors.rejectValue("startDate", "Error.course.date.range");
            }
            if (endDateValid
                    && (endDate.getYear() < academicYear.getStartYear()
                            || endDate.getYear() > academicYear.getEndYear())) {
                errors.rejectValue("endDate", "Error.course.date.range");
            }
        }

        // Los datos ya guardados no se pueden quedar fuera del curso
        if (academicYear.getId() != null) {
            AcademicYear stored = academicYearsService.getAcademicYear(academicYear.getId());
            if (stored != null) {
                if (startYearValid && endYearValid
                        && (!academicYear.getStartYear().equals(stored.getStartYear())
                                || !academicYear.getEndYear().equals(stored.getEndYear()))
                        && academicYearsService.hasEnrollments(stored)) {
                    errors.rejectValue("startYear", "Error.course.years.locked");
                }
                if (startDateValid && endDateValid && !endDate.isBefore(startDate)
                        && academicYearsService.countSessionsOutside(stored, startDate, endDate) > 0) {
                    errors.rejectValue("startDate", "Error.course.date.sessions");
                }
                if (startDateValid && endDateValid && !endDate.isBefore(startDate)
                        && academicYearsService.countActivitiesOutside(stored, startDate,
                                endDate) > 0) {
                    errors.rejectValue("startDate", "Error.course.date.activities");
                }
            }
        }
    }

    private boolean validateYear(Errors errors, String field, Integer year) {
        if (errors.hasFieldErrors(field)) {
            return false;
        }
        if (year == null) {
            errors.rejectValue(field, "Error.empty");
            return false;
        }
        if (year < 1000 || year > 9999) {
            errors.rejectValue(field, "Error.course.year.format");
            return false;
        }
        return true;
    }

    private boolean validateDate(Errors errors, String field, LocalDate date) {
        if (errors.hasFieldErrors(field)) {
            return false;
        }
        if (date == null) {
            errors.rejectValue(field, "Error.empty");
            return false;
        }
        return true;
    }

}
