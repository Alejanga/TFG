package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.User;

@SpringBootTest
@Transactional
class UsersServiceTests {

    @Autowired
    private UsersService usersService;

    // Se prueban las reglas de las cuentas de usuario. Cada prueba deshace sus cambios.

    @Test
    void createProfessorNormalizesDataAndEncodesPassword() {
        User user = new User("  Profesor01  ", "Profesor", "De Prueba",
                "  Profesor01@Uniovi.es  ");
        user.setPassword("ClaveProfesor2026");

        User saved = usersService.createProfessor(user);

        assertNotNull(saved.getId());
        assertEquals("profesor01", saved.getUsername());
        assertEquals("profesor01@uniovi.es", saved.getEmail());
        assertEquals(RolesService.PROFESSOR, saved.getRole());
        assertTrue(saved.isActive());
        assertNotEquals("ClaveProfesor2026", saved.getPassword());
        assertTrue(usersService.checkPassword(saved, "ClaveProfesor2026"));
    }

    @Test
    void passwordIsNotTrimmed() {
        User user = buildProfessor("profesor.espacios", "Profesor", "Espacios",
                "profesor.espacios@uniovi.es");
        user.setPassword("  ClaveConEspacios2026  ");

        User saved = usersService.createProfessor(user);

        assertFalse(usersService.checkPassword(saved, "ClaveConEspacios2026"));
        assertTrue(usersService.checkPassword(saved, "  ClaveConEspacios2026  "));
    }

    @Test
    void cannotDeactivateTheOnlyActiveAdmin() {
        User admin = usersService.getUserByUsername("admin");

        assertFalse(usersService.setActive(admin, false));
        assertTrue(admin.isActive());
    }

    @Test
    void canDeactivateOneAdminWhenThereAreTwoActiveAdmins() {
        User secondAdmin = new User("admin2", "Segundo", "Administrador",
                "admin2@uniovi.es");
        secondAdmin.setPassword("ClaveSegundoAdmin2026");
        secondAdmin.setRole(RolesService.ADMIN);
        secondAdmin.setActive(true);
        usersService.addUser(secondAdmin);

        assertTrue(usersService.setActive(secondAdmin, false));
        assertFalse(secondAdmin.isActive());
        assertEquals(1, usersService.countActiveAdmins());
    }

    @Test
    void cannotDemoteTheOnlyActiveAdmin() {
        User admin = usersService.getUserByUsername("admin");

        assertFalse(usersService.changeRole(admin, RolesService.PROFESSOR));
        assertEquals(RolesService.ADMIN, admin.getRole());
    }

    @Test
    void changeRoleWithUnknownRoleReturnsFalse() {
        User professor = usersService.createProfessor(buildProfessor("profesor.rol",
                "Profesor", "Rol", "profesor.rol@uniovi.es"));

        assertFalse(usersService.changeRole(professor, "ROLE_INVENTADO"));
        assertEquals(RolesService.PROFESSOR, professor.getRole());
    }

    @Test
    void setPasswordChangesTheValidPassword() {
        User professor = buildProfessor("profesor.clave", "Profesor", "Clave",
                "profesor.clave@uniovi.es");
        professor.setPassword("ClaveAntigua2026X");
        User saved = usersService.createProfessor(professor);

        usersService.setPassword(saved, "ClaveNueva2026XYZ");

        assertTrue(usersService.checkPassword(saved, "ClaveNueva2026XYZ"));
        assertFalse(usersService.checkPassword(saved, "ClaveAntigua2026X"));
    }

    @Test
    void searchUsersFiltersByTextIgnoringCase() {
        usersService.createProfessor(buildProfessor("mgarcia", "Marta", "Garcia",
                "mgarcia@uniovi.es"));

        Page<User> page = usersService.searchUsers("MGAR", null, null, Pageable.unpaged());

        assertTrue(page.getContent().stream()
                .anyMatch(user -> "mgarcia".equals(user.getUsername())));
    }

    @Test
    void searchUsersFiltersByRole() {
        usersService.createProfessor(buildProfessor("profesor.busqueda", "Profesor",
                "Busqueda", "profesor.busqueda@uniovi.es"));

        Page<User> page = usersService.searchUsers(null, RolesService.PROFESSOR, null,
                Pageable.unpaged());

        assertFalse(page.getContent().isEmpty());
        assertTrue(page.getContent().stream()
                .anyMatch(user -> "profesor.busqueda".equals(user.getUsername())));
        assertTrue(page.getContent().stream()
                .allMatch(user -> RolesService.PROFESSOR.equals(user.getRole())));
    }

    @Test
    void searchUsersFiltersByInactiveStatus() {
        User inactive = usersService.createProfessor(buildProfessor("profesor.inactivo",
                "Profesor", "Inactivo", "profesor.inactivo@uniovi.es"));
        usersService.setActive(inactive, false);

        Page<User> page = usersService.searchUsers(null, null, "inactive", Pageable.unpaged());

        assertTrue(page.getContent().stream()
                .anyMatch(user -> "profesor.inactivo".equals(user.getUsername())));
        assertTrue(page.getContent().stream().allMatch(user -> !user.isActive()));
    }

    private User buildProfessor(String username, String name, String lastName, String email) {
        User user = new User(username, name, lastName, email);
        user.setPassword("ClaveProfesor2026");
        return user;
    }

}
