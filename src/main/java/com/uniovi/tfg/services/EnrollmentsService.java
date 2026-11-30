package com.uniovi.tfg.services;

import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.ClassGroup;
import com.uniovi.tfg.entities.Enrollment;
import com.uniovi.tfg.repositories.EnrollmentsRepository;

@Service
public class EnrollmentsService {

    private final EnrollmentsRepository enrollmentsRepository;

    public EnrollmentsService(EnrollmentsRepository enrollmentsRepository) {
        this.enrollmentsRepository = enrollmentsRepository;
    }

    public Enrollment getEnrollment(Long id) {
        return enrollmentsRepository.findById(id).orElse(null);
    }

    public long countEnrollments(AcademicYear academicYear) {
        return enrollmentsRepository.countByAcademicYear(academicYear);
    }

    public Page<Enrollment> searchEnrollments(AcademicYear academicYear, String searchText,
            ClassGroup group, String sort, Pageable pageable) {
        String text = "%";
        if (searchText != null && !searchText.isBlank()) {
            text = "%" + searchText.trim().toLowerCase(Locale.ROOT) + "%";
        }
        Sort order;
        if ("uo".equals(sort)) {
            order = Sort.by("student.uo");
        } else {
            order = Sort.by("student.lastName").and(Sort.by("student.name"));
        }
        Pageable sorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), order);
        if (group == null) {
            return enrollmentsRepository.searchEnrollments(academicYear, text, sorted);
        }
        return enrollmentsRepository.searchEnrollmentsOfGroup(academicYear, text, group, sorted);
    }

}
