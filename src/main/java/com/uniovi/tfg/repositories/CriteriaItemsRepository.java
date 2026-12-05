package com.uniovi.tfg.repositories;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.CriteriaItem;

@Repository
public interface CriteriaItemsRepository extends CrudRepository<CriteriaItem, Long> {

    long countByActivity(Activity activity);

}
