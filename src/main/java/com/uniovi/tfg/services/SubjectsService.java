package com.uniovi.tfg.services;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.repositories.AcademicYearsRepository;
import com.uniovi.tfg.repositories.SubjectsRepository;
import com.uniovi.tfg.util.SearchText;

@Service
public class SubjectsService {

    private final SubjectsRepository subjectsRepository;
    private final AcademicYearsRepository academicYearsRepository;

    public SubjectsService(SubjectsRepository subjectsRepository,
            AcademicYearsRepository academicYearsRepository) {
        this.subjectsRepository = subjectsRepository;
        this.academicYearsRepository = academicYearsRepository;
    }

    public String normalizeCode(String code) {
        if (code == null) {
            return null;
        }
        return code.trim();
    }

    public Subject getSubject(Long id) {
        return subjectsRepository.findById(id).orElse(null);
    }

    public Subject getSubjectByCode(String code) {
        return subjectsRepository.findByCodeIgnoreCase(normalizeCode(code));
    }

    public Page<Subject> searchSubjects(String searchText, User user, Pageable pageable) {
        String text = SearchText.likePattern(searchText);
        if (user != null && RolesService.ADMIN.equals(user.getRole())) {
            return subjectsRepository.searchSubjects(text, pageable);
        }
        return subjectsRepository.searchSubjectsOfProfessor(text, user, pageable);
    }

    public Subject addSubject(Subject subject) {
        subject.setCode(normalizeCode(subject.getCode()));
        if (subject.getName() != null) {
            subject.setName(subject.getName().trim());
        }
        if (subject.getDescription() != null) {
            String description = subject.getDescription().trim();
            subject.setDescription(description.isEmpty() ? null : description);
        }
        return subjectsRepository.save(subject);
    }

    @Transactional
    public boolean updateSubject(Long id, Subject form) {
        Subject stored = subjectsRepository.findById(id).orElse(null);
        if (stored == null || form.getVersion() == null
                || !form.getVersion().equals(stored.getVersion())) {
            return false;
        }
        stored.setCode(normalizeCode(form.getCode()));
        if (form.getName() != null) {
            stored.setName(form.getName().trim());
        }
        if (form.getDescription() == null) {
            stored.setDescription(null);
        } else {
            String description = form.getDescription().trim();
            stored.setDescription(description.isEmpty() ? null : description);
        }
        subjectsRepository.save(stored);
        return true;
    }

    public long countAcademicYears(Subject subject) {
        return academicYearsRepository.countBySubject(subject);
    }

    public boolean hasAcademicYears(Subject subject) {
        return countAcademicYears(subject) > 0;
    }

    @Transactional
    public boolean deleteSubject(Subject subject) {
        if (hasAcademicYears(subject)) {
            return false;
        }
        subjectsRepository.delete(subject);
        return true;
    }

}
