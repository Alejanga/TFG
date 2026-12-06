package com.uniovi.tfg.services;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Material;
import com.uniovi.tfg.entities.MaterialType;
import com.uniovi.tfg.entities.MaterialVersion;
import com.uniovi.tfg.entities.StoredFile;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.forms.MaterialReuseForm;
import com.uniovi.tfg.repositories.MaterialVersionsRepository;
import com.uniovi.tfg.repositories.MaterialsRepository;
import com.uniovi.tfg.util.SearchText;

import jakarta.persistence.EntityManager;

@Service
public class MaterialsService {

    private final MaterialsRepository materialsRepository;
    private final MaterialVersionsRepository materialVersionsRepository;
    private final FileStorageService fileStorageService;
    private final AcademicYearsService academicYearsService;
    private final EntityManager entityManager;

    public MaterialsService(MaterialsRepository materialsRepository,
            MaterialVersionsRepository materialVersionsRepository,
            FileStorageService fileStorageService, AcademicYearsService academicYearsService,
            EntityManager entityManager) {
        this.materialsRepository = materialsRepository;
        this.materialVersionsRepository = materialVersionsRepository;
        this.fileStorageService = fileStorageService;
        this.academicYearsService = academicYearsService;
        this.entityManager = entityManager;
    }

    public Material getMaterial(Long id) {
        return materialsRepository.findById(id).orElse(null);
    }

    public Page<Material> searchMaterials(AcademicYear academicYear, String searchText,
            MaterialType type, Pageable pageable) {
        String text = SearchText.likePattern(searchText);
        if (type == null) {
            return materialsRepository.searchMaterials(academicYear, text, pageable);
        }
        return materialsRepository.searchMaterialsByType(academicYear, text, type, pageable);
    }

    public long countMaterials(AcademicYear academicYear) {
        return materialsRepository.countByAcademicYear(academicYear);
    }

    public List<Material> getMaterials(AcademicYear academicYear) {
        return materialsRepository.findByAcademicYearOrderByTitle(academicYear);
    }

    public Material getMaterialByTitle(AcademicYear academicYear, String title) {
        if (title == null) {
            return null;
        }
        return materialsRepository.findFirstByAcademicYearAndTitleIgnoreCase(academicYear,
                title.trim());
    }

    public List<MaterialVersion> getVersions(Material material) {
        return materialVersionsRepository.findByMaterialOrderByNumberDesc(material);
    }

    public MaterialVersion getVersion(Material material, int number) {
        return materialVersionsRepository.findByMaterialAndNumber(material, number);
    }

    @Transactional
    public Material addMaterial(Material material, AcademicYear academicYear, MultipartFile file,
            User user) {
        // Si el archivo no es válido, no se guarda nada del material
        StoredFile storedFile = fileStorageService.store(file,
                FileStorageService.MATERIAL_FORMATS, user);
        LocalDateTime now = LocalDateTime.now();
        material.setId(null);
        material.setSourceVersion(null);
        material.setAcademicYear(academicYear);
        material.setTitle(material.getTitle().trim());
        if (material.getDescription() == null) {
            material.setDescription(null);
        } else {
            String description = material.getDescription().trim();
            material.setDescription(description.isEmpty() ? null : description);
        }
        material.setCreatedDate(now);
        material.setCreatedBy(user);
        material.setLastVersion(1);
        material.setLastVersionDate(now);
        Material saved = materialsRepository.save(material);
        materialVersionsRepository.save(
                new MaterialVersion(saved, 1, storedFile, null, now, user));
        return saved;
    }

    @Transactional
    public boolean updateMaterial(Long id, Material form) {
        Material stored = materialsRepository.findById(id).orElse(null);
        if (stored == null || form.getVersion() == null
                || !form.getVersion().equals(stored.getVersion())) {
            return false;
        }
        if (form.getTitle() != null) {
            stored.setTitle(form.getTitle().trim());
        }
        stored.setType(form.getType());
        if (form.getDescription() == null) {
            stored.setDescription(null);
        } else {
            String description = form.getDescription().trim();
            stored.setDescription(description.isEmpty() ? null : description);
        }
        materialsRepository.save(stored);
        return true;
    }

    @Transactional
    public MaterialVersion addVersion(Material material, MultipartFile file, String comment,
            User user) {
        // Si el archivo no es válido, no se guarda nada de la versión
        StoredFile storedFile = fileStorageService.store(file,
                FileStorageService.MATERIAL_FORMATS, user);
        // Se bloquea el material para que dos subidas a la vez no se lleven el mismo número
        Material stored = materialsRepository.findByIdForUpdate(material.getId());
        // Con la sesión abierta durante la petición puede estar desactualizado: se vuelve a leer ya bloqueado
        entityManager.refresh(stored);
        int number = stored.getLastVersion() + 1;
        LocalDateTime now = LocalDateTime.now();
        String trimmed = comment == null ? null : comment.trim();
        MaterialVersion version = new MaterialVersion(stored, number, storedFile,
                trimmed == null || trimmed.isEmpty() ? null : trimmed, now, user);
        materialVersionsRepository.save(version);
        stored.setLastVersion(number);
        stored.setLastVersionDate(now);
        materialsRepository.save(stored);
        return version;
    }

    public List<AcademicYear> getReuseTargets(Material material, User user) {
        List<AcademicYear> targets = new ArrayList<>();
        for (AcademicYear academicYear : academicYearsService
                .getAcademicYears(material.getAcademicYear().getSubject(), user)) {
            if (!academicYear.getId().equals(material.getAcademicYear().getId())) {
                targets.add(academicYear);
            }
        }
        return targets;
    }

    public boolean isAlreadyReused(MaterialVersion version, AcademicYear target) {
        return materialsRepository.existsBySourceVersionAndAcademicYear(version, target);
    }

    @Transactional
    public Material reuseVersion(MaterialVersion version, AcademicYear target,
            MaterialReuseForm form, User user) {
        LocalDateTime now = LocalDateTime.now();
        Material material = new Material(target, form.getTitle().trim(), form.getType(), null);
        if (form.getDescription() != null) {
            String description = form.getDescription().trim();
            material.setDescription(description.isEmpty() ? null : description);
        }
        material.setCreatedDate(now);
        material.setCreatedBy(user);
        material.setLastVersion(1);
        material.setLastVersionDate(now);
        material.setSourceVersion(version);
        Material saved = materialsRepository.save(material);
        String comment = "Reutilizado del curso "
                + version.getMaterial().getAcademicYear().getName() + ", versión "
                + version.getNumber();
        materialVersionsRepository.save(
                new MaterialVersion(saved, 1, version.getFile(), comment, now, user));
        // El destino es independiente: sus versiones nuevas no tocan el material de origen
        return saved;
    }

    public String getDeleteError(Material material) {
        if (materialsRepository.countBySourceVersionMaterial(material) > 0) {
            return "No se puede eliminar el material porque alguna de sus versiones se ha reutilizado en otro curso.";
        }
        return null;
    }

    @Transactional
    public boolean deleteMaterial(Material material) {
        if (getDeleteError(material) != null) {
            return false;
        }
        List<MaterialVersion> versions = materialVersionsRepository
                .findByMaterialOrderByNumberDesc(material);
        List<StoredFile> filesToDelete = new ArrayList<>();
        for (MaterialVersion version : versions) {
            // Se cuentan antes de borrar: un material reutilizado comparte el archivo con el de origen
            if (materialVersionsRepository.countByFileAndMaterialNot(version.getFile(),
                    material) == 0 && !filesToDelete.contains(version.getFile())) {
                filesToDelete.add(version.getFile());
            }
        }
        materialVersionsRepository.deleteAll(versions);
        materialsRepository.delete(material);
        for (StoredFile file : filesToDelete) {
            fileStorageService.delete(file);
        }
        return true;
    }

}
