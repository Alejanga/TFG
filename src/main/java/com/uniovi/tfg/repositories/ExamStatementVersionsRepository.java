package com.uniovi.tfg.repositories;

import java.util.List;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.ExamStatement;
import com.uniovi.tfg.entities.ExamStatementVersion;

@Repository
public interface ExamStatementVersionsRepository
        extends CrudRepository<ExamStatementVersion, Long> {

    List<ExamStatementVersion> findByStatementOrderByNumberDesc(ExamStatement statement);

    ExamStatementVersion findByStatementAndNumber(ExamStatement statement, int number);

}
