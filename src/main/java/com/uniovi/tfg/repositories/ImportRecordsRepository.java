package com.uniovi.tfg.repositories;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.ImportRecord;

@Repository
public interface ImportRecordsRepository extends CrudRepository<ImportRecord, Long> {

    ImportRecord findFirstByAcademicYearOrderByImportDateDesc(AcademicYear academicYear);

}
