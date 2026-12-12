package com.uniovi.tfg.services;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.CriteriaItem;
import com.uniovi.tfg.entities.CriteriaScope;
import com.uniovi.tfg.entities.EvaluationCriteria;
import com.uniovi.tfg.entities.EvaluationPart;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.repositories.AcademicYearsRepository;
import com.uniovi.tfg.repositories.ActivitiesRepository;
import com.uniovi.tfg.repositories.CriteriaItemsRepository;
import com.uniovi.tfg.repositories.EvaluationCriteriaRepository;
import com.uniovi.tfg.repositories.ExamReassignmentsRepository;
import com.uniovi.tfg.repositories.ExamStatementsRepository;
import com.uniovi.tfg.repositories.GradesRepository;
import com.uniovi.tfg.repositories.ScannedExamsRepository;
import com.uniovi.tfg.util.CountText;

@Service
public class ActivitiesService {

    public static final List<String> DEFAULT_PARTS = List.of("Teoría", "Prácticas");

    private final ActivitiesRepository activitiesRepository;
    private final ExamStatementsRepository examStatementsRepository;
    private final ScannedExamsRepository scannedExamsRepository;
    private final ExamReassignmentsRepository examReassignmentsRepository;
    private final GradesRepository gradesRepository;
    private final AcademicYearsRepository academicYearsRepository;
    private final CriteriaItemsRepository criteriaItemsRepository;
    private final EvaluationCriteriaRepository evaluationCriteriaRepository;
    private final EvaluationResultsService evaluationResultsService;

    public ActivitiesService(ActivitiesRepository activitiesRepository,
            ExamStatementsRepository examStatementsRepository,
            ScannedExamsRepository scannedExamsRepository,
            ExamReassignmentsRepository examReassignmentsRepository,
            GradesRepository gradesRepository,
            AcademicYearsRepository academicYearsRepository,
            CriteriaItemsRepository criteriaItemsRepository,
            EvaluationCriteriaRepository evaluationCriteriaRepository,
            EvaluationResultsService evaluationResultsService) {
        this.activitiesRepository = activitiesRepository;
        this.examStatementsRepository = examStatementsRepository;
        this.scannedExamsRepository = scannedExamsRepository;
        this.examReassignmentsRepository = examReassignmentsRepository;
        this.gradesRepository = gradesRepository;
        this.academicYearsRepository = academicYearsRepository;
        this.criteriaItemsRepository = criteriaItemsRepository;
        this.evaluationCriteriaRepository = evaluationCriteriaRepository;
        this.evaluationResultsService = evaluationResultsService;
    }

    public Activity getActivity(Long id) {
        return activitiesRepository.findById(id).orElse(null);
    }

    public List<Activity> getActivities(AcademicYear academicYear) {
        List<Activity> activities = new ArrayList<>(
                activitiesRepository.findByAcademicYearOrderByExamCallAscNameAsc(academicYear));
        // Las partes de cada convocatoria se calculan una sola vez
        Map<ExamCall, List<String>> partsByCall = new LinkedHashMap<>();
        for (Activity activity : activities) {
            partsByCall.computeIfAbsent(activity.getExamCall(),
                    call -> getPartNames(academicYear, call));
        }
        // Orden estable: convocatoria, parte y, dentro de la consulta, nombre
        activities.sort(Comparator.comparing(Activity::getExamCall)
                .thenComparing((Activity first, Activity second) -> compareParts(
                        first.getPartName(), second.getPartName(),
                        partsByCall.get(first.getExamCall()))));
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

    public List<Activity> getActivities(AcademicYear academicYear, CriteriaScope scope) {
        List<Activity> activities = new ArrayList<>();
        for (Activity activity : getActivities(academicYear)) {
            if (activity.getExamCall().getScope() == scope) {
                activities.add(activity);
            }
        }
        return activities;
    }

    public List<String> getPartNames(AcademicYear academicYear, ExamCall examCall) {
        if (academicYear == null || examCall == null) {
            return DEFAULT_PARTS;
        }
        EvaluationCriteria criteria = evaluationCriteriaRepository
                .findByAcademicYearAndScope(academicYear, examCall.getScope());
        if (criteria == null) {
            return DEFAULT_PARTS;
        }
        List<String> names = new ArrayList<>();
        for (EvaluationPart part : criteria.getParts()) {
            names.add(part.getName());
        }
        return names.isEmpty() ? DEFAULT_PARTS : names;
    }

    public Map<String, List<Activity>> getActivityGroups(AcademicYear academicYear) {
        return groupActivities(getActivities(academicYear));
    }

    public Map<String, List<Activity>> getActivityGroups(AcademicYear academicYear,
            ExamCall examCall) {
        return groupActivities(getActivities(academicYear, examCall));
    }

    private Map<String, List<Activity>> groupActivities(List<Activity> activities) {
        Map<String, List<Activity>> groups = new LinkedHashMap<>();
        for (Activity activity : activities) {
            String partName = activity.getPartName();
            String groupName = activity.getExamCall().getName() + " - "
                    + (partName == null ? "Sin parte" : partName);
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
        String oldPartName = stored.getPartName();
        stored.setExamCall(form.getExamCall());
        stored.setType(form.getType());
        stored.setPartName(form.getPartName());
        stored.setMaxScore(form.getMaxScore());
        stored.setDate(form.getDate());
        stored.setTime(form.getTime());
        activitiesRepository.save(stored);
        // Al cambiar de parte, la actividad ya no encaja en los criterios donde estaba
        if (!Objects.equals(oldPartName, stored.getPartName())) {
            removeFromCriteria(stored);
        }
        // Si cambia la nota máxima, los resultados calculados dejan de valer
        if (oldMaxScore != null && form.getMaxScore() != null
                && oldMaxScore.compareTo(form.getMaxScore()) != 0) {
            evaluationResultsService.markOutdated(stored.getAcademicYear(), stored.getExamCall());
        }
        return true;
    }

    @Transactional
    public void renamePart(AcademicYear academicYear, CriteriaScope scope, String oldName,
            String newName) {
        for (Activity activity : activitiesRepository
                .findByAcademicYearOrderByExamCallAscNameAsc(academicYear)) {
            if (activity.getExamCall().getScope() == scope
                    && oldName.equalsIgnoreCase(activity.getPartName())) {
                activity.setPartName(newName);
                activitiesRepository.save(activity);
            }
        }
    }

    private void removeFromCriteria(Activity activity) {
        List<CriteriaItem> items = criteriaItemsRepository.findByActivity(activity);
        if (items.isEmpty()) {
            return;
        }
        List<Long> criteriaIds = new ArrayList<>();
        for (CriteriaItem item : items) {
            Long criteriaId = item.getPart().getCriteria().getId();
            if (!criteriaIds.contains(criteriaId)) {
                criteriaIds.add(criteriaId);
            }
        }
        AcademicYear academicYear = activity.getAcademicYear();
        ExamCall examCall = activity.getExamCall();
        // Se borra directamente en la base y se vacía la sesión de Hibernate. Si se quitara de
        // la lista de su parte (orphanRemoval), lo volvería a borrar en el siguiente flush y fallaría
        criteriaItemsRepository.deleteByActivity(activity);
        for (Long criteriaId : criteriaIds) {
            EvaluationCriteria criteria = evaluationCriteriaRepository.findById(criteriaId)
                    .orElse(null);
            if (criteria != null && criteria.isValid()) {
                criteria.setValid(false);
                evaluationCriteriaRepository.save(criteria);
            }
        }
        evaluationResultsService.markOutdated(academicYear, examCall);
    }

    public boolean isUsedInCriteria(Activity activity) {
        return criteriaItemsRepository.countByActivity(activity) > 0;
    }

    public List<String> getDeleteWarnings(Activity activity) {
        List<String> warnings = new ArrayList<>();
        long grades = gradesRepository.countByActivity(activity);
        boolean usedInCriteria = criteriaItemsRepository.countByActivity(activity) > 0;
        if (grades > 0) {
            warnings.add(grades == 1 ? "También se borrará su nota guardada."
                    : "También se borrarán sus " + grades + " notas guardadas.");
        }
        if (usedInCriteria) {
            warnings.add("Se quitará de los criterios de evaluación, que pasarán a borrador hasta que repartas los pesos y los vuelvas a validar.");
        }
        if (grades > 0 || usedInCriteria) {
            String title = activity.getExamCall().getTitle();
            String callTitle = title.substring(0, 1).toLowerCase(Locale.ROOT)
                    + title.substring(1);
            warnings.add("Los resultados ya calculados de la " + callTitle
                    + " quedarán desactualizados y habrá que volver a calcularlos.");
        }
        return warnings;
    }

    public String getDeleteError(Activity activity) {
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
        academicYearsRepository.findByIdForUpdate(activity.getAcademicYear().getId());
        if (getDeleteError(activity) != null) {
            return false;
        }
        long grades = gradesRepository.countByActivity(activity);
        boolean usedInCriteria = criteriaItemsRepository.countByActivity(activity) > 0;
        if (grades > 0) {
            gradesRepository.deleteByActivity(activity);
        }
        if (usedInCriteria) {
            removeFromCriteria(activity);
        } else if (grades > 0) {
            evaluationResultsService.markOutdated(activity.getAcademicYear(),
                    activity.getExamCall());
        }
        // Los borrados anteriores vacían la sesión, así que se vuelve a cargar
        Activity stored = activitiesRepository.findById(activity.getId()).orElse(null);
        if (stored != null) {
            activitiesRepository.delete(stored);
        }
        return true;
    }

    // 0: está en la lista, 1: parte desconocida, 2: sin parte
    private int partGroup(String partName, List<String> names) {
        if (partName == null) {
            return 2;
        }
        return indexOfPart(names, partName) < 0 ? 1 : 0;
    }

    private int compareParts(String first, String second, List<String> names) {
        int firstGroup = partGroup(first, names);
        int secondGroup = partGroup(second, names);
        if (firstGroup != secondGroup) {
            return Integer.compare(firstGroup, secondGroup);
        }
        if (firstGroup == 0) {
            return Integer.compare(indexOfPart(names, first), indexOfPart(names, second));
        }
        if (firstGroup == 1) {
            return first.compareToIgnoreCase(second);
        }
        return 0;
    }

    private int indexOfPart(List<String> names, String partName) {
        for (int i = 0; i < names.size(); i++) {
            if (names.get(i).equalsIgnoreCase(partName)) {
                return i;
            }
        }
        return -1;
    }

}
