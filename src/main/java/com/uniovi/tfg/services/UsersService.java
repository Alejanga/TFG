package com.uniovi.tfg.services;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.repositories.EvaluationCriteriaRepository;
import com.uniovi.tfg.repositories.EvaluationResultsRepository;
import com.uniovi.tfg.repositories.ExamReassignmentsRepository;
import com.uniovi.tfg.repositories.GradesRepository;
import com.uniovi.tfg.repositories.ImportRecordsRepository;
import com.uniovi.tfg.repositories.MaterialVersionsRepository;
import com.uniovi.tfg.repositories.MaterialsRepository;
import com.uniovi.tfg.repositories.StoredFilesRepository;
import com.uniovi.tfg.repositories.TeacherAssignmentsRepository;
import com.uniovi.tfg.repositories.UsersRepository;
import com.uniovi.tfg.util.SearchText;

@Service
public class UsersService {

    private final UsersRepository usersRepository;
    private final TeacherAssignmentsRepository teacherAssignmentsRepository;
    private final ImportRecordsRepository importRecordsRepository;
    private final StoredFilesRepository storedFilesRepository;
    private final MaterialsRepository materialsRepository;
    private final MaterialVersionsRepository materialVersionsRepository;
    private final ExamReassignmentsRepository examReassignmentsRepository;
    private final GradesRepository gradesRepository;
    private final EvaluationCriteriaRepository evaluationCriteriaRepository;
    private final EvaluationResultsRepository evaluationResultsRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityService securityService;

    public UsersService(UsersRepository usersRepository,
            TeacherAssignmentsRepository teacherAssignmentsRepository,
            ImportRecordsRepository importRecordsRepository,
            StoredFilesRepository storedFilesRepository,
            MaterialsRepository materialsRepository,
            MaterialVersionsRepository materialVersionsRepository,
            ExamReassignmentsRepository examReassignmentsRepository,
            GradesRepository gradesRepository,
            EvaluationCriteriaRepository evaluationCriteriaRepository,
            EvaluationResultsRepository evaluationResultsRepository,
            PasswordEncoder passwordEncoder, SecurityService securityService) {
        this.usersRepository = usersRepository;
        this.teacherAssignmentsRepository = teacherAssignmentsRepository;
        this.importRecordsRepository = importRecordsRepository;
        this.storedFilesRepository = storedFilesRepository;
        this.materialsRepository = materialsRepository;
        this.materialVersionsRepository = materialVersionsRepository;
        this.examReassignmentsRepository = examReassignmentsRepository;
        this.gradesRepository = gradesRepository;
        this.evaluationCriteriaRepository = evaluationCriteriaRepository;
        this.evaluationResultsRepository = evaluationResultsRepository;
        this.passwordEncoder = passwordEncoder;
        this.securityService = securityService;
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
        String text = SearchText.likePattern(searchText);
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

    @Transactional
    public boolean updateUserData(Long id, User form) {
        User stored = usersRepository.findById(id).orElse(null);
        if (stored == null || form.getVersion() == null
                || !form.getVersion().equals(stored.getVersion())) {
            return false;
        }
        if (form.getName() != null) {
            stored.setName(form.getName().trim());
        }
        if (form.getLastName() != null) {
            stored.setLastName(form.getLastName().trim());
        }
        stored.setEmail(normalizeEmail(form.getEmail()));
        usersRepository.save(stored);
        return true;
    }

    @Transactional
    public boolean setActive(User user, boolean active) {
        // No se puede quedar sin administradores activos
        if (!active && user.isActive() && RolesService.ADMIN.equals(user.getRole())
                && countActiveAdmins() <= 1) {
            return false;
        }
        user.setActive(active);
        usersRepository.save(user);
        if (!active) {
            securityService.expireUserSessions(user.getUsername());
        }
        return true;
    }

    public String getDeleteError(User user, User currentUser) {
        if (currentUser != null && user.getId().equals(currentUser.getId())) {
            return "No puedes eliminar tu propia cuenta.";
        }
        if (user.isActive() && RolesService.ADMIN.equals(user.getRole())
                && countActiveAdmins() <= 1) {
            return "No se puede eliminar al último administrador activo.";
        }
        if (teacherAssignmentsRepository.countByProfessor(user) > 0
                || importRecordsRepository.countByImportedBy(user) > 0
                || storedFilesRepository.countByUploadedBy(user) > 0
                || materialsRepository.countByCreatedBy(user) > 0
                || materialVersionsRepository.countByUploadedBy(user) > 0
                || examReassignmentsRepository.countByChangedBy(user) > 0
                || gradesRepository.countByUpdatedBy(user) > 0
                || evaluationCriteriaRepository.countByUpdatedBy(user) > 0
                || evaluationResultsRepository.countByCalculatedBy(user) > 0) {
            return "No se puede eliminar la cuenta porque tiene cursos asignados, importaciones registradas, documentos subidos o notas guardadas. Puedes desactivarla para que no pueda entrar.";
        }
        return null;
    }

    @Transactional
    public boolean deleteUser(User user, User currentUser) {
        if (getDeleteError(user, currentUser) != null) {
            return false;
        }
        securityService.expireUserSessions(user.getUsername());
        usersRepository.delete(user);
        return true;
    }

    @Transactional
    public boolean changeRole(User user, String role) {
        if (!RolesService.PROFESSOR.equals(role) && !RolesService.ADMIN.equals(role)) {
            return false;
        }
        if (user.isActive() && RolesService.ADMIN.equals(user.getRole())
                && RolesService.PROFESSOR.equals(role) && countActiveAdmins() <= 1) {
            return false;
        }
        if (role.equals(user.getRole())) {
            return true;
        }
        user.setRole(role);
        usersRepository.save(user);
        securityService.expireUserSessions(user.getUsername());
        return true;
    }

    public boolean checkPassword(User user, String rawPassword) {
        return passwordEncoder.matches(rawPassword, user.getPassword());
    }

    @Transactional
    public void setPassword(User user, String rawPassword) {
        // La contraseña no se recorta
        user.setPassword(passwordEncoder.encode(rawPassword));
        usersRepository.save(user);
        securityService.expireUserSessions(user.getUsername());
    }

}
