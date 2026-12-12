package com.uniovi.tfg.validators;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.ValidationUtils;
import org.springframework.validation.Validator;

import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.services.ActivitiesService;
import com.uniovi.tfg.services.EvaluationCriteriaService;
import com.uniovi.tfg.services.GradesService;

@Component
public class ActivityFormValidator implements Validator {

    private static final BigDecimal MIN_SCORE = BigDecimal.ZERO;
    private static final BigDecimal MAX_SCORE = new BigDecimal("1000");

    private final ActivitiesService activitiesService;
    private final GradesService gradesService;
    private final EvaluationCriteriaService evaluationCriteriaService;

    public ActivityFormValidator(ActivitiesService activitiesService,
            GradesService gradesService,
            EvaluationCriteriaService evaluationCriteriaService) {
        this.activitiesService = activitiesService;
        this.gradesService = gradesService;
        this.evaluationCriteriaService = evaluationCriteriaService;
    }

    @Override
    public boolean supports(Class<?> clazz) {
        return Activity.class.equals(clazz);
    }

    @Override
    public void validate(Object target, Errors errors) {
        Activity activity = (Activity) target;

        ValidationUtils.rejectIfEmptyOrWhitespace(errors, "name", "Error.empty");

        if (!errors.hasFieldErrors("name")) {
            String name = activity.getName().trim();
            if (name.length() > 150) {
                errors.rejectValue("name", "Error.activity.name.length");
            } else if (activity.getAcademicYear() != null && activity.getExamCall() != null) {
                // La propia actividad puede conservar su nombre
                Activity other = activitiesService.getActivityByName(activity.getAcademicYear(),
                        activity.getExamCall(), name);
                if (other != null && !other.getId().equals(activity.getId())) {
                    errors.rejectValue("name", "Error.activity.name.duplicate");
                }
            }
        }
        if (activity.getExamCall() == null) {
            errors.rejectValue("examCall", "Error.activity.examCall.empty");
        }
        if (activity.getType() == null) {
            errors.rejectValue("type", "Error.activity.type.empty");
        }
        ValidationUtils.rejectIfEmptyOrWhitespace(errors, "partName",
                "Error.activity.part.empty");
        if (!errors.hasFieldErrors("partName")) {
            String partName = activity.getPartName().trim();
            if (activity.getAcademicYear() != null && activity.getExamCall() != null) {
                String known = null;
                for (String name : activitiesService.getPartNames(activity.getAcademicYear(),
                        activity.getExamCall())) {
                    if (name.equalsIgnoreCase(partName)) {
                        known = name;
                        break;
                    }
                }
                if (known == null) {
                    errors.rejectValue("partName", "Error.activity.part.unknown");
                } else {
                    // Se guarda el nombre tal y como está en los criterios
                    activity.setPartName(known);
                }
            }
        }
        if (activity.getMaxScore() == null) {
            if (!errors.hasFieldErrors("maxScore")) {
                errors.rejectValue("maxScore", "Error.empty");
            }
        } else if (activity.getMaxScore().compareTo(MIN_SCORE) <= 0
                || activity.getMaxScore().compareTo(MAX_SCORE) > 0) {
            errors.rejectValue("maxScore", "Error.activity.maxScore.range");
        } else if (activity.getMaxScore().stripTrailingZeros().scale() > 2) {
            errors.rejectValue("maxScore", "Error.activity.maxScore.decimals");
        }
        if (activity.getDate() != null && activity.getAcademicYear() != null
                && (activity.getDate().isBefore(activity.getAcademicYear().getStartDate())
                        || activity.getDate().isAfter(activity.getAcademicYear().getEndDate()))) {
            errors.rejectValue("date", "Error.activity.date.range");
        }
        if (activity.getTime() != null && activity.getDate() == null) {
            errors.rejectValue("time", "Error.activity.time.date");
        }
        if (activity.getId() != null) {
            Activity stored = activitiesService.getActivity(activity.getId());
            if (stored != null && activity.getExamCall() != null
                    && stored.getExamCall() != null
                    && activity.getExamCall() != stored.getExamCall()
                    && evaluationCriteriaService.countUses(stored) > 0) {
                errors.rejectValue("examCall", "Error.activity.examCall.criteria");
            }
            if (stored != null && gradesService.countGrades(stored) > 0) {
                BigDecimal highest = gradesService.getHighestScore(stored);
                if (!errors.hasFieldErrors("maxScore") && highest != null
                        && activity.getMaxScore() != null
                        && highest.compareTo(activity.getMaxScore()) > 0) {
                    errors.rejectValue("maxScore", "Error.activity.maxScore.grades",
                            new Object[] { highest.stripTrailingZeros().toPlainString()
                                    .replace(".", ",") },
                            null);
                }
                if (activity.getExamCall() != stored.getExamCall()) {
                    errors.rejectValue("examCall", "Error.activity.examCall.grades");
                }
            }
        }
        if (activity.getDescription() != null
                && activity.getDescription().trim().length() > 2000) {
            errors.rejectValue("description", "Error.activity.description.length");
        }
    }

}
