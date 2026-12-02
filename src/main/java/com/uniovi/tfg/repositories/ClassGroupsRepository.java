package com.uniovi.tfg.repositories;

import java.util.List;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.ClassGroup;

@Repository
public interface ClassGroupsRepository extends CrudRepository<ClassGroup, Long> {

    List<ClassGroup> findByAcademicYearOrderByCodeAsc(AcademicYear academicYear);

    long countByAcademicYear(AcademicYear academicYear);

    ClassGroup findByAcademicYearAndCodeIgnoreCase(AcademicYear academicYear, String code);

}
