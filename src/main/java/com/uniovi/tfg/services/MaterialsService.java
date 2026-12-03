package com.uniovi.tfg.services;

import java.time.LocalDateTime;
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
import com.uniovi.tfg.repositories.MaterialVersionsRepository;
import com.uniovi.tfg.repositories.MaterialsRepository;
import com.uniovi.tfg.util.SearchText;

@Service
public class MaterialsService {

    private final MaterialsRepository materialsRepository;
    private final MaterialVersionsRepository materialVersionsRepository;
    private final FileStorageService fileStorageService;

    public MaterialsService(MaterialsRepository materialsRepository,
            MaterialVersionsRepository materialVersionsRepository,
            FileStorageService fileStorageService) {
        this.materialsRepository = materialsRepository;
        this.materialVersionsRepository = materialVersionsRepository;
        this.fileStorageService = fileStorageService;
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

}
