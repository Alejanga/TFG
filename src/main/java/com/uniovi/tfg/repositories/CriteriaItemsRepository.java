package com.uniovi.tfg.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.Activity;
import com.uniovi.tfg.entities.CriteriaItem;

@Repository
public interface CriteriaItemsRepository extends CrudRepository<CriteriaItem, Long> {

    long countByActivity(Activity activity);

    List<CriteriaItem> findByActivity(Activity activity);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM CriteriaItem i WHERE i.activity = ?1")
    int deleteByActivity(Activity activity);

}
