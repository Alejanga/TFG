package com.uniovi.tfg.repositories;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.Student;

@Repository
public interface StudentsRepository extends CrudRepository<Student, Long> {

    Student findByUo(String uo);

    Student findByDni(String dni);

}
