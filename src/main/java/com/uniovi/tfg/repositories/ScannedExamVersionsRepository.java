package com.uniovi.tfg.repositories;

import java.util.List;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.ScannedExam;
import com.uniovi.tfg.entities.ScannedExamVersion;

@Repository
public interface ScannedExamVersionsRepository extends CrudRepository<ScannedExamVersion, Long> {

    List<ScannedExamVersion> findByScannedExamOrderByNumberDesc(ScannedExam scannedExam);

    ScannedExamVersion findByScannedExamAndNumber(ScannedExam scannedExam, int number);

}
