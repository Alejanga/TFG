package com.uniovi.tfg.services;

import org.springframework.stereotype.Service;

@Service
public class RolesService {

    public static final String PROFESSOR = "ROLE_PROFESSOR";
    public static final String ADMIN = "ROLE_ADMIN";

    private static final String[] ROLES = { PROFESSOR, ADMIN };

    public String[] getRoles() {
        return ROLES;
    }

    public String getRoleName(String role) {
        if (ADMIN.equals(role)) {
            return "Administrador";
        }
        if (PROFESSOR.equals(role)) {
            return "Profesor";
        }
        return role;
    }

}
