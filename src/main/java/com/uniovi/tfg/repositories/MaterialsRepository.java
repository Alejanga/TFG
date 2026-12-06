package com.uniovi.tfg.repositories;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Material;
import com.uniovi.tfg.entities.MaterialType;
import com.uniovi.tfg.entities.MaterialVersion;
import com.uniovi.tfg.entities.User;

import jakarta.persistence.LockModeType;

@Repository
public interface MaterialsRepository extends CrudRepository<Material, Long> {

    @Query("SELECT m FROM Material m WHERE m.academicYear = ?1 AND CAST(FUNCTION('TRANSLATE', LOWER(m.title), 'áéíóúüñàèìòùâêîôûç', 'aeiouunaeiouaeiouc') AS String) LIKE ?2 ORDER BY m.title")
    Page<Material> searchMaterials(AcademicYear academicYear, String text, Pageable pageable);

    @Query("SELECT m FROM Material m WHERE m.academicYear = ?1 AND CAST(FUNCTION('TRANSLATE', LOWER(m.title), 'áéíóúüñàèìòùâêîôûç', 'aeiouunaeiouaeiouc') AS String) LIKE ?2 AND m.type = ?3 ORDER BY m.title")
    Page<Material> searchMaterialsByType(AcademicYear academicYear, String text,
            MaterialType type, Pageable pageable);

    long countByAcademicYear(AcademicYear academicYear);

    List<Material> findByAcademicYearOrderByTitle(AcademicYear academicYear);

    long countByCreatedBy(User createdBy);

    Material findFirstByAcademicYearAndTitleIgnoreCase(AcademicYear academicYear, String title);

    boolean existsBySourceVersionAndAcademicYear(MaterialVersion sourceVersion,
            AcademicYear academicYear);

    @Query("SELECT COUNT(m) FROM Material m WHERE m.sourceVersion.material = ?1")
    long countBySourceVersionMaterial(Material material);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM Material m WHERE m.id = ?1")
    Material findByIdForUpdate(Long id);

}
