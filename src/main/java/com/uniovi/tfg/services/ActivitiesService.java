package com.uniovi.tfg.services;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.ActivityPart;
import com.uniovi.tfg.entities.ActivityType;
import com.uniovi.tfg.entities.CriteriaItem;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.repositories.AcademicYearsRepository;
import com.uniovi.tfg.repositories.ActivitiesRepository;
import com.uniovi.tfg.repositories.CriteriaItemsRepository;
import com.uniovi.tfg.repositories.ExamReassignmentsRepository;
import com.uniovi.tfg.repositories.ExamStatementsRepository;
import com.uniovi.tfg.repositories.GradesRepository;
import com.uniovi.tfg.repositories.ScannedExamsRepository;
import com.uniovi.tfg.util.CountText;
import com.uniovi.tfg.util.SearchText;

@Service
public class ActivitiesService {

    private final ActivitiesRepository activitiesRepository;
    private final ExamStatementsRepository examStatementsRepository;
    private final ScannedExamsRepository scannedExamsRepository;
    private final ExamReassignmentsRepository examReassignmentsRepository;
    private final GradesRepository gradesRepository;
    private final AcademicYearsRepository academicYearsRepository;
    private final CriteriaItemsRepository criteriaItemsRepository;
    private final EvaluationResultsService evaluationResultsService;

    public ActivitiesService(ActivitiesRepository activitiesRepository,
            ExamStatementsRepository examStatementsRepository,
            ScannedExamsRepository scannedExamsRepository,
            ExamReassignmentsRepository examReassignmentsRepository,
            GradesRepository gradesRepository,
            AcademicYearsRepository academicYearsRepository,
            CriteriaItemsRepository criteriaItemsRepository,
            EvaluationResultsService evaluationResultsService) {
        this.activitiesRepository = activitiesRepository;
        this.examStatementsRepository = examStatementsRepository;
        this.scannedExamsRepository = scannedExamsRepository;
        this.examReassignmentsRepository = examReassignmentsRepository;
        this.gradesRepository = gradesRepository;
        this.academicYearsRepository = academicYearsRepository;
        this.criteriaItemsRepository = criteriaItemsRepository;
        this.evaluationResultsService = evaluationResultsService;
    }

    public Activity getActivity(Long id) {
        return activitiesRepository.findById(id).orElse(null);
    }

    public List<Activity> getActivities(AcademicYear academicYear) {
        List<Activity> activities = new ArrayList<>(
                activitiesRepository.findByAcademicYearOrderByExamCallAscNameAsc(academicYear));
        // Orden estable por convocatoria y parte para no perder el orden por nombre de la consulta
        activities.sort(Comparator.comparing(Activity::getExamCall)
                .thenComparing(Activity::getPart,
                        Comparator.nullsLast(Comparator.<ActivityPart> naturalOrder())));
        return activities;
    }

    public List<Activity> getActivities(AcademicYear academicYear, ExamCall examCall) {
        List<Activity> activities = new ArrayList<>();
        for (Activity activity : getActivities(academicYear)) {
            if (activity.getExamCall() == examCall) {
                activities.add(activity);
            }
        }
        return activities;
    }

    public Map<String, List<Activity>> getActivityGroups(AcademicYear academicYear) {
        Map<String, List<Activity>> groups = new LinkedHashMap<>();
        for (Activity activity : getActivities(academicYear)) {
            ActivityPart part = activity.getPart();
            String groupName = activity.getExamCall().getName() + " - "
                    + (part == null ? "Sin parte" : part.getName());
            groups.computeIfAbsent(groupName, key -> new ArrayList<>()).add(activity);
        }
        return groups;
    }

    public Activity getActivityByName(AcademicYear academicYear, ExamCall examCall, String name) {
        if (academicYear == null || examCall == null || name == null) {
            return null;
        }
        return activitiesRepository.findFirstByAcademicYearAndExamCallAndNameIgnoreCase(
                academicYear, examCall, name.trim());
    }

    @Transactional
    @EventListener(ApplicationReadyEvent.class)
    public void fillMissingParts() {
        // Las actividades creadas antes de tener parte: los exámenes pasan a teoría y las demás a prácticas
        activitiesRepository.fillMissingParts(ActivityPart.THEORY, ActivityType.EXAM);
        activitiesRepository.fillMissingParts(ActivityPart.PRACTICE, ActivityType.OTHER);
    }

    @Transactional
    public Activity addActivity(Activity activity, AcademicYear academicYear) {
        activity.setId(null);
        activity.setAcademicYear(academicYear);
        activity.setName(activity.getName().trim());
        if (activity.getDescription() == null) {
            activity.setDescription(null);
        } else {
            String description = activity.getDescription().trim();
            activity.setDescription(description.isEmpty() ? null : description);
        }
        return activitiesRepository.save(activity);
    }

    @Transactional
    public boolean updateActivity(Long id, Activity form) {
        Activity stored = activitiesRepository.findById(id).orElse(null);
        if (stored == null || form.getVersion() == null
                || !form.getVersion().equals(stored.getVersion())) {
            return false;
        }
        academicYearsRepository.findByIdForUpdate(stored.getAcademicYear().getId());
        if (gradesRepository.countByActivity(stored) > 0) {
            BigDecimal highest = gradesRepository.findHighestScore(stored);
            if (highest != null && form.getMaxScore() != null
                    && highest.compareTo(form.getMaxScore()) > 0) {
                return false;
            }
            if (form.getExamCall() != stored.getExamCall()) {
                return false;
            }
        }
        if (form.getName() != null) {
            stored.setName(form.getName().trim());
        }
        if (form.getDescription() == null) {
            stored.setDescription(null);
        } else {
            String description = form.getDescription().trim();
            stored.setDescription(description.isEmpty() ? null : description);
        }
        BigDecimal oldMaxScore = stored.getMaxScore();
        stored.setExamCall(form.getExamCall());
        stored.setType(form.getType());
        stored.setPart(form.getPart());
        stored.setMaxScore(form.getMaxScore());
        activitiesRepository.save(stored);
        // Si cambia la nota máxima, los resultados calculados dejan de valer
        if (oldMaxScore != null && form.getMaxScore() != null
                && oldMaxScore.compareTo(form.getMaxScore()) != 0) {
            evaluationResultsService.markOutdated(stored.getAcademicYear(), stored.getExamCall());
        }
        return true;
    }

    public String getPartChangeError(Activity stored, ActivityPart newPart) {
        if (stored == null || newPart == null || newPart == stored.getPart()) {
            return null;
        }
        for (CriteriaItem item : criteriaItemsRepository.findByActivity(stored)) {
            String name = SearchText.normalize(item.getPart().getName());
            if ((newPart == ActivityPart.PRACTICE && "teoria".equals(name))
                    || (newPart == ActivityPart.THEORY && "practicas".equals(name))) {
                return "No se puede cambiar la parte: en los criterios de evaluación la actividad está en la parte "
                        + item.getPart().getName() + ". Cámbiala antes allí.";
            }
        }
        return null;
    }

    public String getDeleteError(Activity activity) {
        long grades = gradesRepository.countByActivity(activity);
        if (grades > 0) {
            return "No se puede eliminar la actividad porque tiene "
                    + CountText.of(grades, "nota guardada", "notas guardadas") + ".";
        }
        if (criteriaItemsRepository.countByActivity(activity) > 0) {
            return "No se puede eliminar la actividad porque se usa en los criterios de evaluación.";
        }
        long statements = examStatementsRepository.countByActivity(activity);
        if (statements > 0) {
            return "No se puede eliminar la actividad porque tiene "
                    + CountText.of(statements, "enunciado subido",
                            "enunciados subidos")
                    + ".";
        }
        long scans = scannedExamsRepository.countByActivity(activity);
        if (scans > 0) {
            return "No se puede eliminar la actividad porque tiene "
                    + CountText.of(scans, "examen escaneado", "exámenes escaneados") + ".";
        }
        if (examReassignmentsRepository.countByActivity(activity) > 0) {
            return "No se puede eliminar la actividad porque aparece en el historial de correcciones de exámenes.";
        }
        return null;
    }

    @Transactional
    public boolean deleteActivity(Activity activity) {
        if (getDeleteError(activity) != null) {
            return false;
        }
        activitiesRepository.delete(activity);
        return true;
    }

}
