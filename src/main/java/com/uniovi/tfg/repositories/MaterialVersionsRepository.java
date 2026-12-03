package com.uniovi.tfg.repositories;

import java.util.List;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.Material;
import com.uniovi.tfg.entities.MaterialVersion;
import com.uniovi.tfg.entities.StoredFile;
import com.uniovi.tfg.entities.User;

@Repository
public interface MaterialVersionsRepository extends CrudRepository<MaterialVersion, Long> {

    List<MaterialVersion> findByMaterialOrderByNumberDesc(Material material);

    MaterialVersion findByMaterialAndNumber(Material material, int number);

    long countByFileAndMaterialNot(StoredFile file, Material material);

    long countByUploadedBy(User uploadedBy);

}
