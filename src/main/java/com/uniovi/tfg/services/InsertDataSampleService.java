package com.uniovi.tfg.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.uniovi.tfg.entities.User;

import jakarta.annotation.PostConstruct;

@Service
public class InsertDataSampleService {

    @Value("${app.sample-data}")
    private boolean sampleData;

    private final UsersService usersService;

    public InsertDataSampleService(UsersService usersService) {
        this.usersService = usersService;
    }

    @PostConstruct
    public void insertSampleData() {
        if (!sampleData || usersService.getUserByUsername("mgarcia") != null) {
            return;
        }
        addProfessor("mgarcia", "Manuel", "García López", true);
        addProfessor("jlopez", "Julia", "López Fernández", true);
        addProfessor("afernandez", "Alberto", "Fernández Suárez", true);
        addProfessor("pruiz", "Patricia", "Ruiz Menéndez", false);
    }

    private void addProfessor(String username, String name, String lastName, boolean active) {
        User user = new User(username, name, lastName, username + "@uniovi.es");
        user.setPassword("ClaveProfesor2026");
        user.setRole(RolesService.PROFESSOR);
        user.setActive(active);
        usersService.addUser(user);
    }

}
