package com.uniovi.tfg.repositories;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.User;

@Repository
public interface UsersRepository extends CrudRepository<User, Long> {

    User findByUsername(String username);

    User findByEmail(String email);

    long countByRoleAndActive(String role, boolean active);

    @Query("SELECT u FROM User u WHERE (CAST(FUNCTION('TRANSLATE', LOWER(u.username), 'áéíóúüñàèìòùâêîôûç', 'aeiouunaeiouaeiouc') AS String) LIKE ?1 OR CAST(FUNCTION('TRANSLATE', LOWER(u.name), 'áéíóúüñàèìòùâêîôûç', 'aeiouunaeiouaeiouc') AS String) LIKE ?1 OR CAST(FUNCTION('TRANSLATE', LOWER(u.lastName), 'áéíóúüñàèìòùâêîôûç', 'aeiouunaeiouaeiouc') AS String) LIKE ?1) AND u.role IN ?2 AND u.active IN ?3 ORDER BY u.lastName, u.name")
    Page<User> searchUsers(String text, List<String> roles, List<Boolean> states, Pageable pageable);

    @Query("SELECT u FROM User u WHERE u.role = ?1 AND u.active = true AND u NOT IN (SELECT a.professor FROM TeacherAssignment a WHERE a.academicYear = ?2) ORDER BY u.lastName, u.name")
    List<User> findAvailableProfessors(String role, AcademicYear academicYear);

}
