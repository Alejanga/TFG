package com.uniovi.tfg.repositories;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import com.uniovi.tfg.entities.User;

@Repository
public interface UsersRepository extends CrudRepository<User, Long> {

    User findByUsername(String username);

    User findByEmail(String email);

    long countByRoleAndActive(String role, boolean active);

}
