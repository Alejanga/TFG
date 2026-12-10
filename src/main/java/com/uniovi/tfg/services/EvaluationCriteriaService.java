package com.uniovi.tfg.services;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.CriteriaItem;
import com.uniovi.tfg.entities.CriteriaScope;
import com.uniovi.tfg.entities.EvaluationCriteria;
import com.uniovi.tfg.entities.EvaluationPart;
import com.uniovi.tfg.entities.ExamCall;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.forms.CriteriaForm;
import com.uniovi.tfg.forms.ItemForm;
import com.uniovi.tfg.forms.PartForm;
import com.uniovi.tfg.repositories.AcademicYearsRepository;
import com.uniovi.tfg.repositories.CriteriaItemsRepository;
import com.uniovi.tfg.repositories.EvaluationCriteriaRepository;

import jakarta.persistence.EntityManager;

@Service
public class EvaluationCriteriaService {

    public static final int MAX_PARTS = 10;

    private final EvaluationCriteriaRepository evaluationCriteriaRepository;
    private final CriteriaItemsRepository criteriaItemsRepository;
    private final ActivitiesService activitiesService;
    private final AcademicYearsRepository academicYearsRepository;
    private final EvaluationResultsService evaluationResultsService;
    private final EntityManager entityManager;

    public EvaluationCriteriaService(
            EvaluationCriteriaRepository evaluationCriteriaRepository,
            CriteriaItemsRepository criteriaItemsRepository,
            ActivitiesService activitiesService,
            AcademicYearsRepository academicYearsRepository,
            EvaluationResultsService evaluationResultsService, EntityManager entityManager) {
        this.evaluationCriteriaRepository = evaluationCriteriaRepository;
        this.criteriaItemsRepository = criteriaItemsRepository;
        this.activitiesService = activitiesService;
        this.academicYearsRepository = academicYearsRepository;
        this.evaluationResultsService = evaluationResultsService;
        this.entityManager = entityManager;
    }

    public EvaluationCriteria getCriteria(AcademicYear academicYear, CriteriaScope scope) {
        return evaluationCriteriaRepository.findByAcademicYearAndScope(academicYear, scope);
    }

    public EvaluationCriteria getCriteria(AcademicYear academicYear, ExamCall examCall) {
        if (examCall == null) {
            return null;
        }
        return getCriteria(academicYear, examCall.getScope());
    }

    public long countUses(Activity activity) {
        return criteriaItemsRepository.countByActivity(activity);
    }

    public CriteriaForm getForm(AcademicYear academicYear, CriteriaScope scope) {
        CriteriaForm form = new CriteriaForm();
        form.setScope(scope.name());
        form.setFailedCap(new BigDecimal("4"));
        form.setPresentedThreshold(new BigDecimal("50"));
        EvaluationCriteria criteria = getCriteria(academicYear, scope);
        if (criteria != null) {
            form.setVersion(criteria.getVersion());
            form.setFailedCap(criteria.getFailedCap());
            form.setPresentedThreshold(criteria.getPresentedThreshold());
        }
        if (criteria != null) {
            for (EvaluationPart part : criteria.getParts()) {
                PartForm partForm = new PartForm();
                partForm.setName(part.getName());
                partForm.setOriginalName(part.getName());
                partForm.setWeight(part.getWeight());
                partForm.setMinimum(part.getMinimum());
                partForm.setKeepFromOrdinary(part.isKeepFromOrdinary());
                partForm.setKeepThreshold(part.getKeepThreshold());
                form.getParts().add(partForm);
            }
        } else {
            // Sin criterios todavía, se empieza con las partes Teoría y Prácticas
            PartForm teoria = new PartForm();
            teoria.setName("Teoría");
            teoria.setOriginalName("Teoría");
            form.getParts().add(teoria);
            PartForm practicas = new PartForm();
            practicas.setName("Prácticas");
            practicas.setOriginalName("Prácticas");
            form.getParts().add(practicas);
        }
        for (Activity activity : activitiesService.getActivities(academicYear, scope)) {
            ItemForm itemForm = new ItemForm();
            itemForm.setActivityId(activity.getId());
            if (criteria != null) {
                for (EvaluationPart part : criteria.getParts()) {
                    for (CriteriaItem item : part.getItems()) {
                        if (item.getActivity().getId().equals(activity.getId())) {
                            itemForm.setWeight(item.getWeight());
                            itemForm.setMinimum(item.getMinimum());
                        }
                    }
                }
            }
            form.getItems().add(itemForm);
        }
        return form;
    }

    @Transactional
    public boolean saveCriteria(AcademicYear academicYear, CriteriaScope scope, CriteriaForm form,
            boolean valid, User user) {
        // Se bloquea el curso para que no se crucen con otros cambios de notas o criterios
        academicYearsRepository.findByIdForUpdate(academicYear.getId());
        EvaluationCriteria criteria = getCriteria(academicYear, scope);
        if (criteria != null) {
            entityManager.refresh(criteria);
            if (form.getVersion() == null || !form.getVersion().equals(criteria.getVersion())) {
                return false;
            }
        } else if (form.getVersion() != null) {
            return false;
        }
        if (criteria == null) {
            criteria = new EvaluationCriteria(academicYear, scope);
            criteria.setCriteriaVersion(0);
        }
        // Primero se renombran las partes: las actividades pasan al nombre nuevo
        for (PartForm partForm : form.getParts()) {
            String originalName = partForm.getOriginalName() == null ? ""
                    : partForm.getOriginalName().trim();
            String name = partForm.getName() == null ? "" : partForm.getName().trim();
            if (!originalName.isEmpty() && !name.isEmpty()
                    && !originalName.equals(name)) {
                activitiesService.renamePart(academicYear, scope, originalName, name);
            }
        }
        criteria.getParts().clear();
        int position = 0;
        for (PartForm partForm : form.getParts()) {
            String name = partForm.getName() == null ? "" : partForm.getName().trim();
            if (!name.isEmpty()) {
                EvaluationPart part = new EvaluationPart(criteria, position, name,
                        partForm.getWeight(), partForm.getMinimum());
                if (scope == CriteriaScope.EXTRAORDINARY) {
                    part.setKeepFromOrdinary(partForm.isKeepFromOrdinary());
                    part.setKeepThreshold(partForm.getKeepThreshold());
                } else {
                    part.setKeepFromOrdinary(false);
                    part.setKeepThreshold(null);
                }
                for (ItemForm itemForm : form.getItems()) {
                    if (itemForm.getWeight() == null) {
                        continue;
                    }
                    Activity activity = activitiesService
                            .getActivity(itemForm.getActivityId());
                    if (activity != null && activity.getExamCall().getScope() == scope
                            && activity.getPartName() != null
                            && activity.getPartName().equalsIgnoreCase(name)) {
                        part.getItems().add(new CriteriaItem(part, activity,
                                itemForm.getWeight(), itemForm.getMinimum()));
                    }
                }
                criteria.getParts().add(part);
            }
            position++;
        }
        criteria.setFailedCap(form.getFailedCap());
        criteria.setPresentedThreshold(form.getPresentedThreshold());
        criteria.setValid(valid);
        criteria.setCriteriaVersion(criteria.getCriteriaVersion() + 1);
        criteria.setUpdatedAt(LocalDateTime.now());
        criteria.setUpdatedBy(user);
        evaluationCriteriaRepository.save(criteria);
        // Al cambiar los criterios, los resultados calculados dejan de valer
        evaluationResultsService.markOutdated(academicYear, scope);
        return true;
    }

}
