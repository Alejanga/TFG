package com.uniovi.tfg.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.uniovi.tfg.entities.User;

import jakarta.annotation.PostConstruct;

@Service
public class InitialAdminService {

    private static final Logger log = LoggerFactory.getLogger(InitialAdminService.class);

    @Value("${app.admin.username}")
    private String adminUsername;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Value("${app.admin.email}")
    private String adminEmail;

    private final UsersService usersService;

    public InitialAdminService(UsersService usersService) {
        this.usersService = usersService;
    }

    @PostConstruct
    public void createInitialAdmin() {
        if (usersService.countActiveAdmins() > 0) {
            return;
        }
        if (adminPassword == null || adminPassword.isBlank()) {
            log.warn("No hay ningún administrador activo y falta la contraseña. "
                    + "Define ADMIN_PASSWORD para crear la cuenta de administración.");
            return;
        }
        User admin = new User(adminUsername, "Administrador", "Principal", adminEmail);
        admin.setPassword(adminPassword);
        admin.setRole(RolesService.ADMIN);
        admin.setActive(true);
        usersService.addUser(admin);
    }

}
