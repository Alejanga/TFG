package com.uniovi.tfg.repositories;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;

@Repository
public interface SubjectsRepository extends CrudRepository<Subject, Long> {

    Subject findByCodeIgnoreCase(String code);

    @Query("SELECT s FROM Subject s WHERE CAST(FUNCTION('TRANSLATE', LOWER(s.code), 'áéíóúüñàèìòùâêîôûç', 'aeiouunaeiouaeiouc') AS String) LIKE ?1 OR CAST(FUNCTION('TRANSLATE', LOWER(s.name), 'áéíóúüñàèìòùâêîôûç', 'aeiouunaeiouaeiouc') AS String) LIKE ?1 ORDER BY s.code")
    Page<Subject> searchSubjects(String text, Pageable pageable);

    @Query("SELECT s FROM Subject s WHERE (CAST(FUNCTION('TRANSLATE', LOWER(s.code), 'áéíóúüñàèìòùâêîôûç', 'aeiouunaeiouaeiouc') AS String) LIKE ?1 OR CAST(FUNCTION('TRANSLATE', LOWER(s.name), 'áéíóúüñàèìòùâêîôûç', 'aeiouunaeiouaeiouc') AS String) LIKE ?1) AND s.id IN (SELECT a.academicYear.subject.id FROM TeacherAssignment a WHERE a.professor = ?2) ORDER BY s.code")
    Page<Subject> searchSubjectsOfProfessor(String text, User professor, Pageable pageable);

}
