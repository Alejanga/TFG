package com.uniovi.tfg.validators;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.CriteriaScope;
import com.uniovi.tfg.entities.EvaluationCriteria;
import com.uniovi.tfg.entities.EvaluationPart;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.forms.CriteriaForm;
import com.uniovi.tfg.forms.ItemForm;
import com.uniovi.tfg.forms.PartForm;
import com.uniovi.tfg.services.ActivitiesService;
import com.uniovi.tfg.services.EvaluationCriteriaService;

@Component
public class CriteriaFormValidator implements Validator {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal TEN = new BigDecimal("10");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final ActivitiesService activitiesService;
    private final EvaluationCriteriaService evaluationCriteriaService;

    public CriteriaFormValidator(ActivitiesService activitiesService,
            EvaluationCriteriaService evaluationCriteriaService) {
        this.activitiesService = activitiesService;
        this.evaluationCriteriaService = evaluationCriteriaService;
    }

    @Override
    public boolean supports(Class<?> clazz) {
        return CriteriaForm.class.equals(clazz);
    }

    @Override
    public void validate(Object target, Errors errors) {
        CriteriaForm form = (CriteriaForm) target;
        CriteriaScope scope = CriteriaScope.valueOf(form.getScope());

        if (form.getFailedCap() == null) {
            if (!errors.hasFieldErrors("failedCap")) {
                errors.rejectValue("failedCap", "Error.empty");
            }
        } else if (isOutOfRange(form.getFailedCap(), ZERO, TEN, 2)) {
            errors.rejectValue("failedCap", "Error.criteria.failedCap.range");
        }

        if (form.getPresentedThreshold() == null) {
            if (!errors.hasFieldErrors("presentedThreshold")) {
                errors.rejectValue("presentedThreshold", "Error.empty");
            }
        } else if (isOutOfRange(form.getPresentedThreshold(), ZERO, HUNDRED, 2)) {
            errors.rejectValue("presentedThreshold", "Error.criteria.threshold.range");
        }

        List<PartForm> parts = form.getParts();
        Set<String> names = new HashSet<>();
        for (int i = 0; i < parts.size(); i++) {
            PartForm part = parts.get(i);
            String path = "parts[" + i + "]";
            if (!isNamed(part)) {
                if (!errors.hasFieldErrors(path + ".name")) {
                    errors.rejectValue(path + ".name", "Error.empty");
                }
                continue;
            }
            String name = part.getName().trim();
            if (name.length() > 100) {
                errors.rejectValue(path + ".name", "Error.criteria.part.name.length");
            }
            if (!names.add(name.toLowerCase(Locale.ROOT))) {
                errors.rejectValue(path + ".name", "Error.criteria.part.name.duplicate");
            }
            if (part.getWeight() == null) {
                if (!errors.hasFieldErrors(path + ".weight")) {
                    errors.rejectValue(path + ".weight", "Error.empty");
                }
            } else if (isOutOfRange(part.getWeight(), ZERO, HUNDRED, 2)) {
                errors.rejectValue(path + ".weight", "Error.criteria.weight.range");
            }
            if (part.getMinimum() != null
                    && isOutOfRange(part.getMinimum(), ZERO, TEN, 2)) {
                errors.rejectValue(path + ".minimum", "Error.criteria.part.minimum.range");
            }
            if (scope == CriteriaScope.ORDINARY) {
                if (part.isKeepFromOrdinary()) {
                    errors.rejectValue(path + ".keepFromOrdinary",
                            "Error.criteria.part.keep.ordinary");
                }
            } else if (part.isKeepFromOrdinary()
                    && !errors.hasFieldErrors(path + ".keepThreshold")
                    && (part.getKeepThreshold() == null
                            || part.getKeepThreshold().compareTo(ZERO) < 0
                            || part.getKeepThreshold().compareTo(TEN) > 0)) {
                errors.rejectValue(path + ".keepThreshold",
                        "Error.criteria.part.keepThreshold.range");
            }
        }

        List<ItemForm> items = form.getItems();
        for (int i = 0; i < items.size(); i++) {
            ItemForm item = items.get(i);
            String path = "items[" + i + "]";
            Activity activity = item.getActivityId() == null ? null
                    : activitiesService.getActivity(item.getActivityId());
            boolean activityOk = activity != null && form.getAcademicYear() != null
                    && activity.getAcademicYear().getId()
                            .equals(form.getAcademicYear().getId())
                    && activity.getExamCall().getScope() == scope;
            if (!activityOk) {
                errors.rejectValue(path + ".activityId", "Error.criteria.item.activity");
            }
            if (item.getWeight() != null
                    && isOutOfRange(item.getWeight(), ZERO, HUNDRED, 2)) {
                errors.rejectValue(path + ".weight", "Error.criteria.weight.range");
            }
            if (activityOk && item.getMinimum() != null
                    && (item.getMinimum().compareTo(ZERO) < 0
                            || item.getMinimum().compareTo(activity.getMaxScore()) > 0
                            || item.getMinimum().stripTrailingZeros().scale() > 4)) {
                errors.rejectValue(path + ".minimum", "Error.criteria.item.minimum.range",
                        new Object[] { activity.getMaxScoreText() }, null);
            }
            if ("validate".equals(form.getAction()) && activityOk) {
                if (item.getWeight() == null) {
                    errors.rejectValue(path + ".weight",
                            "Error.criteria.item.weight.empty");
                }
                String partName = renamedPartName(activity, parts);
                if (!isNamedPart(partName, parts)) {
                    errors.rejectValue(path + ".activityId",
                            "Error.criteria.item.part.missing",
                            new Object[] { partName == null ? "Sin parte" : partName }, null);
                }
            }
        }

        if ("validate".equals(form.getAction())) {
            validateTotals(form, scope, errors);
        }
    }

    private void validateTotals(CriteriaForm form, CriteriaScope scope, Errors errors) {
        List<PartForm> parts = form.getParts();
        BigDecimal total = ZERO;
        int namedParts = 0;
        for (PartForm part : parts) {
            if (isNamed(part)) {
                namedParts++;
                total = total.add(part.getWeight() == null ? ZERO : part.getWeight());
            }
        }
        if (namedParts == 0) {
            errors.reject("Error.criteria.parts.empty");
        }
        if (total.compareTo(HUNDRED) != 0) {
            errors.reject("Error.criteria.parts.sum", new Object[] { text(total) }, null);
        }
        for (int i = 0; i < parts.size(); i++) {
            PartForm part = parts.get(i);
            if (!isNamed(part)) {
                continue;
            }
            String name = part.getName().trim();
            Map<ExamCall, BigDecimal> totalsByCall = new LinkedHashMap<>();
            Map<ExamCall, Integer> countsByCall = new LinkedHashMap<>();
            for (ItemForm item : form.getItems()) {
                Activity activity = item.getActivityId() == null ? null
                        : activitiesService.getActivity(item.getActivityId());
                if (activity != null && activity.getExamCall().getScope() == scope) {
                    String partName = renamedPartName(activity, parts);
                    if (partName != null && partName.equalsIgnoreCase(name)) {
                        ExamCall call = activity.getExamCall();
                        countsByCall.merge(call, 1, Integer::sum);
                        totalsByCall.merge(call,
                                item.getWeight() == null ? ZERO : item.getWeight(),
                                BigDecimal::add);
                    }
                }
            }
            for (ExamCall call : scope.getCalls()) {
                if (countsByCall.getOrDefault(call, 0) == 0) {
                    continue;
                }
                BigDecimal itemsTotal = totalsByCall.get(call);
                if (itemsTotal.compareTo(HUNDRED) != 0) {
                    if (scope == CriteriaScope.ORDINARY) {
                        errors.rejectValue("parts[" + i + "].name",
                                "Error.criteria.part.items.sum",
                                new Object[] { name, text(itemsTotal) }, null);
                    } else {
                        errors.rejectValue("parts[" + i + "].name",
                                "Error.criteria.part.items.sum.call",
                                new Object[] { name, call.getName().toLowerCase(Locale.ROOT),
                                        text(itemsTotal) }, null);
                    }
                }
            }
        }
        if (scope == CriteriaScope.EXTRAORDINARY) {
            EvaluationCriteria ordinary = evaluationCriteriaService
                    .getCriteria(form.getAcademicYear(), CriteriaScope.ORDINARY);
            for (int i = 0; i < parts.size(); i++) {
                PartForm part = parts.get(i);
                if (!isNamed(part) || !part.isKeepFromOrdinary()) {
                    continue;
                }
                boolean found = false;
                if (ordinary != null) {
                    for (EvaluationPart ordinaryPart : ordinary.getParts()) {
                        if (ordinaryPart.getName().equalsIgnoreCase(part.getName().trim())) {
                            found = true;
                            break;
                        }
                    }
                }
                if (!found) {
                    errors.rejectValue("parts[" + i + "].keepFromOrdinary",
                            "Error.criteria.part.keep.missing");
                }
            }
        }
    }

    // Nombre de la parte de la actividad después de los cambios de nombre del formulario
    private String renamedPartName(Activity activity, List<PartForm> parts) {
        String partName = activity.getPartName();
        if (partName == null) {
            return null;
        }
        for (PartForm part : parts) {
            String originalName = part.getOriginalName() == null ? ""
                    : part.getOriginalName().trim();
            String name = part.getName() == null ? "" : part.getName().trim();
            if (!originalName.isEmpty() && !name.isEmpty() && !originalName.equals(name)
                    && originalName.equalsIgnoreCase(partName)) {
                return name;
            }
        }
        return partName;
    }

    private boolean isNamedPart(String partName, List<PartForm> parts) {
        if (partName == null) {
            return false;
        }
        for (PartForm part : parts) {
            if (isNamed(part) && part.getName().trim().equalsIgnoreCase(partName)) {
                return true;
            }
        }
        return false;
    }

    private boolean isNamed(PartForm part) {
        return part != null && part.getName() != null && !part.getName().trim().isEmpty();
    }

    private boolean isOutOfRange(BigDecimal value, BigDecimal min, BigDecimal max,
            int decimals) {
        return value.compareTo(min) < 0 || value.compareTo(max) > 0
                || value.stripTrailingZeros().scale() > decimals;
    }

    private String text(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString().replace(".", ",");
    }

}
