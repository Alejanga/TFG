package com.uniovi.tfg.services;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.repositories.ClassGroupsRepository;

@Service
public class ClassGroupsService {

    private final ClassGroupsRepository classGroupsRepository;

    public ClassGroupsService(ClassGroupsRepository classGroupsRepository) {
        this.classGroupsRepository = classGroupsRepository;
    }

    public ClassGroup getGroup(Long id) {
        return classGroupsRepository.findById(id).orElse(null);
    }

    public List<ClassGroup> getGroupsOfAcademicYear(AcademicYear academicYear) {
        return classGroupsRepository.findByAcademicYearOrderByCodeAsc(academicYear);
    }

    public ClassGroup getGroupByCode(AcademicYear academicYear, String code) {
        String normalized = code == null ? null : code.trim();
        return classGroupsRepository.findByAcademicYearAndCodeIgnoreCase(academicYear, normalized);
    }

    public ClassGroup addGroup(ClassGroup group) {
        group.setCode(group.getCode() == null ? null : group.getCode().trim());
        if (group.getName() != null) {
            group.setName(group.getName().trim());
        }
        return classGroupsRepository.save(group);
    }

    @Transactional
    public boolean updateGroup(Long id, ClassGroup form) {
        ClassGroup stored = classGroupsRepository.findById(id).orElse(null);
        if (stored == null || form.getVersion() == null
                || !form.getVersion().equals(stored.getVersion())) {
            return false;
        }
        // El código y el curso no se cambian para no alterar las matrículas que lleguen después
        if (form.getName() != null) {
            stored.setName(form.getName().trim());
        }
        stored.setType(form.getType());
        classGroupsRepository.save(stored);
        return true;
    }

    @Transactional
    public void deleteGroup(ClassGroup group) {
        classGroupsRepository.delete(group);
    }

}
