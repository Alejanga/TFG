package com.uniovi.tfg.repositories;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.ImportRecord;
import com.uniovi.tfg.entities.User;

@Repository
public interface ImportRecordsRepository extends CrudRepository<ImportRecord, Long> {

    ImportRecord findFirstByAcademicYearOrderByImportDateDesc(AcademicYear academicYear);

    long countByImportedBy(User importedBy);

}
