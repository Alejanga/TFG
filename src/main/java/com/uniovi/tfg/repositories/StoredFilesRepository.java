package com.uniovi.tfg.repositories;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.StoredFile;
import com.uniovi.tfg.entities.User;

@Repository
public interface StoredFilesRepository extends CrudRepository<StoredFile, Long> {

    long countByUploadedBy(User user);

}
