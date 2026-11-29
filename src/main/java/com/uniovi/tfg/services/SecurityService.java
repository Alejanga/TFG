package com.uniovi.tfg.services;

import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

@Service
public class SecurityService {

    private final SessionRegistry sessionRegistry;

    public SecurityService(SessionRegistry sessionRegistry) {
        this.sessionRegistry = sessionRegistry;
    }

    // Al desactivar una cuenta o cambiar su contraseña o rol hay que cerrar sus sesiones
    public void expireUserSessions(String username) {
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (principal instanceof UserDetails) {
                UserDetails userDetails = (UserDetails) principal;
                if (userDetails.getUsername().equals(username)) {
                    for (SessionInformation session : sessionRegistry.getAllSessions(principal, false)) {
                        session.expireNow();
                    }
                }
            }
        }
    }

}
