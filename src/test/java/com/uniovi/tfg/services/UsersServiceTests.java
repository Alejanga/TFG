package com.uniovi.tfg.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Material;
import com.uniovi.tfg.entities.MaterialType;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;

@SpringBootTest
@Transactional
class UsersServiceTests {

    @Autowired
    private UsersService usersService;

    @Autowired
    private SubjectsService subjectsService;

    @Autowired
    private AcademicYearsService academicYearsService;

    @Autowired
    private TeacherAssignmentsService teacherAssignmentsService;

    @Autowired
    private MaterialsService materialsService;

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

    @Test
    void cannotDeleteOwnAccount() {
        User admin = usersService.getUserByUsername("admin");

        assertEquals("No puedes eliminar tu propia cuenta.",
                usersService.getDeleteError(admin, admin));
        assertFalse(usersService.deleteUser(admin, admin));
        assertNotNull(usersService.getUser(admin.getId()));
    }

    @Test
    void cannotDeleteProfessorWithAssignedCourse() {
        User professor = usersService.createProfessor(buildProfessor("profesor.curso.borrado",
                "Profesor", "Curso", "profesor.curso.borrado@uniovi.es"));
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-06", "Borrado", null));
        AcademicYear course = academicYearsService.addAcademicYear(new AcademicYear(subject,
                2026, 2027, LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
        teacherAssignmentsService.assignProfessor(professor, course);
        User admin = usersService.getUserByUsername("admin");

        assertEquals(
                "No se puede eliminar la cuenta porque tiene cursos asignados, importaciones registradas, documentos subidos o notas guardadas. Puedes desactivarla para que no pueda entrar.",
                usersService.getDeleteError(professor, admin));
        assertFalse(usersService.deleteUser(professor, admin));
        assertNotNull(usersService.getUser(professor.getId()));
    }

    @Test
    void cannotDeleteProfessorWhoUploadedMaterial() {
        User professor = usersService.createProfessor(buildProfessor("profesor.material.borrado",
                "Profesor", "Material", "profesor.material.borrado@uniovi.es"));
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-07", "Materiales", null));
        AcademicYear course = academicYearsService.addAcademicYear(new AcademicYear(subject,
                2026, 2027, LocalDate.of(2026, 9, 7), LocalDate.of(2027, 7, 9)));
        materialsService.addMaterial(new Material(course, "Tema 1", MaterialType.THEORY, null),
                course, new MockMultipartFile("file", "tema1.pdf", "application/pdf",
                        "%PDF-1.4\n%%EOF\n".getBytes(StandardCharsets.US_ASCII)),
                professor);
        User admin = usersService.getUserByUsername("admin");

        assertEquals(
                "No se puede eliminar la cuenta porque tiene cursos asignados, importaciones registradas, documentos subidos o notas guardadas. Puedes desactivarla para que no pueda entrar.",
                usersService.getDeleteError(professor, admin));
        assertFalse(usersService.deleteUser(professor, admin));
        assertNotNull(usersService.getUser(professor.getId()));
    }

    @Test
    void deleteProfessorWithoutAssignmentsOrImports() {
        User professor = usersService.createProfessor(buildProfessor("profesor.borrable",
                "Profesor", "Borrable", "profesor.borrable@uniovi.es"));
        User admin = usersService.getUserByUsername("admin");

        assertNull(usersService.getDeleteError(professor, admin));
        assertTrue(usersService.deleteUser(professor, admin));
        assertNull(usersService.getUser(professor.getId()));
    }

    private User buildProfessor(String username, String name, String lastName, String email) {
        User user = new User(username, name, lastName, email);
        user.setPassword("ClaveProfesor2026");
        return user;
    }

}
