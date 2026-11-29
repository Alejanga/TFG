package com.uniovi.tfg.services;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.repositories.UsersRepository;

@Service
public class UsersService {

    private final UsersRepository usersRepository;
    private final PasswordEncoder passwordEncoder;

    public UsersService(UsersRepository usersRepository, PasswordEncoder passwordEncoder) {
        this.usersRepository = usersRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public String normalizeUsername(String username) {
        if (username == null) {
            return null;
        }
        return username.trim().toLowerCase(Locale.ROOT);
    }

    public String normalizeEmail(String email) {
        if (email == null) {
            return null;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public User getUserByUsername(String username) {
        return usersRepository.findByUsername(normalizeUsername(username));
    }

    public User getUserByEmail(String email) {
        return usersRepository.findByEmail(normalizeEmail(email));
    }

    public boolean existsUsername(String username) {
        return usersRepository.findByUsername(normalizeUsername(username)) != null;
    }

    public boolean existsEmail(String email) {
        return usersRepository.findByEmail(normalizeEmail(email)) != null;
    }

    public User getUser(Long id) {
        return usersRepository.findById(id).orElse(null);
    }

    public Page<User> searchUsers(String searchText, String role, String status, Pageable pageable) {
        String text = "%";
        if (searchText != null && !searchText.isBlank()) {
            text = "%" + searchText.trim().toLowerCase(Locale.ROOT) + "%";
        }
        List<String> roles = new ArrayList<>();
        if (role == null || role.isBlank()) {
            roles.add(RolesService.PROFESSOR);
            roles.add(RolesService.ADMIN);
        } else {
            roles.add(role);
        }
        List<Boolean> states = new ArrayList<>();
        if ("active".equals(status)) {
            states.add(true);
        } else if ("inactive".equals(status)) {
            states.add(false);
        } else {
            states.add(true);
            states.add(false);
        }
        return usersRepository.searchUsers(text, roles, states, pageable);
    }

    public User addUser(User user) {
        user.setUsername(normalizeUsername(user.getUsername()));
        user.setEmail(normalizeEmail(user.getEmail()));
        if (user.getName() != null) {
            user.setName(user.getName().trim());
        }
        if (user.getLastName() != null) {
            user.setLastName(user.getLastName().trim());
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        return usersRepository.save(user);
    }

    public User createProfessor(User user) {
        user.setRole(RolesService.PROFESSOR);
        user.setActive(true);
        return addUser(user);
    }

    public long countActiveAdmins() {
        return usersRepository.countByRoleAndActive(RolesService.ADMIN, true);
    }

}
