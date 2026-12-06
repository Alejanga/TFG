package com.uniovi.tfg;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.AcademicYear;
import com.uniovi.tfg.entities.Material;
import com.uniovi.tfg.entities.MaterialType;
import com.uniovi.tfg.entities.Subject;
import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.services.AcademicYearsService;
import com.uniovi.tfg.services.MaterialsService;
import com.uniovi.tfg.services.RolesService;
import com.uniovi.tfg.services.SubjectsService;
import com.uniovi.tfg.services.TeacherAssignmentsService;
import com.uniovi.tfg.services.UsersService;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityTests {

    @Autowired
    private MockMvc mockMvc;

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

    // Se comprueban las reglas de acceso de las cuentas de usuario

    @Test
    void homeRedirectsToLoginWhenNotAuthenticated() throws Exception {
        mockMvc.perform(get("/home"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void loginPageIsPublic() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk());
    }

    @Test
    void professorCannotAccessUserList() throws Exception {
        mockMvc.perform(get("/user/list").with(user("mgarcia")
                .authorities(new SimpleGrantedAuthority(RolesService.PROFESSOR))))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanAccessUserList() throws Exception {
        mockMvc.perform(get("/user/list").with(user("admin")
                .authorities(new SimpleGrantedAuthority(RolesService.ADMIN))))
                .andExpect(status().isOk());
    }

    @Test
    @Transactional
    void adminPostWithInvalidCsrfIsForbidden() throws Exception {
        // Un formulario con un token CSRF que no es el de la sesión se rechaza
        mockMvc.perform(post("/user/add").param("username", "sincsrf")
                .with(csrf().useInvalidToken())
                .with(user("admin").authorities(new SimpleGrantedAuthority(RolesService.ADMIN))))
                .andExpect(status().isForbidden());
        assertNull(usersService.getUserByUsername("sincsrf"));
    }

    @Test
    @Transactional
    void professorCanSeeOwnProfile() throws Exception {
        User professor = new User("marta.garcia", "Marta", "Garcia",
                "marta.garcia@uniovi.es");
        professor.setPassword("ClaveProfesora2026");
        usersService.createProfessor(professor);

        mockMvc.perform(get("/profile").with(user("marta.garcia")
                .authorities(new SimpleGrantedAuthority(RolesService.PROFESSOR))))
                .andExpect(status().isOk());
    }

    @Test
    void professorCannotOpenSubjectAndGroupAdministration() throws Exception {
        mockMvc.perform(get("/subject/add").with(user("mgarcia")
                .authorities(new SimpleGrantedAuthority(RolesService.PROFESSOR))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/group/list").with(user("mgarcia")
                .authorities(new SimpleGrantedAuthority(RolesService.PROFESSOR))))
                .andExpect(status().isForbidden());
    }

    @Test
    @Transactional
    void professorWithoutAssignmentCannotSelectCourse() throws Exception {
        createProfessor("profesor.sin.curso");
        AcademicYear course = createCourse();

        mockMvc.perform(get("/course/select/" + course.getId()).with(user("profesor.sin.curso")
                .authorities(new SimpleGrantedAuthority(RolesService.PROFESSOR))))
                .andExpect(status().isForbidden());
    }

    @Test
    @Transactional
    void professorLosesActiveCourseWhenAssignmentIsRemoved() throws Exception {
        User professor = createProfessor("profesor.con.curso");
        AcademicYear course = createCourse();
        teacherAssignmentsService.assignProfessor(professor, course);
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(get("/course/select/" + course.getId()).session(session)
                .with(user("profesor.con.curso")
                        .authorities(new SimpleGrantedAuthority(RolesService.PROFESSOR))))
                .andExpect(redirectedUrl("/course/home"));
        mockMvc.perform(get("/course/home").session(session).with(user("profesor.con.curso")
                .authorities(new SimpleGrantedAuthority(RolesService.PROFESSOR))))
                .andExpect(status().isOk());

        // Se retira la asignación con la sesión del profesor todavía abierta
        teacherAssignmentsService.removeAssignment(teacherAssignmentsService
                .getAssignmentsOfAcademicYear(course).get(0));

        mockMvc.perform(get("/course/home").session(session).with(user("profesor.con.curso")
                .authorities(new SimpleGrantedAuthority(RolesService.PROFESSOR))))
                .andExpect(redirectedUrl("/subject/list"));
    }

    @Test
    void courseHomeWithoutActiveCourseRedirectsToSubjectList() throws Exception {
        mockMvc.perform(get("/course/home").with(user("admin")
                .authorities(new SimpleGrantedAuthority(RolesService.ADMIN))))
                .andExpect(redirectedUrl("/subject/list"));
    }

    @Test
    void professorCannotDeleteSubjectEvenWithCsrf() throws Exception {
        mockMvc.perform(post("/subject/delete/1").with(csrf())
                .with(user("mgarcia").authorities(new SimpleGrantedAuthority(RolesService.PROFESSOR))))
                .andExpect(status().isForbidden());
    }

    @Test
    void professorCannotDeleteCourseEvenWithCsrf() throws Exception {
        mockMvc.perform(post("/course/delete/1").with(csrf())
                .with(user("mgarcia").authorities(new SimpleGrantedAuthority(RolesService.PROFESSOR))))
                .andExpect(status().isForbidden());
    }

    @Test
    void professorCannotOpenUserDeletion() throws Exception {
        mockMvc.perform(get("/user/delete/1").with(user("mgarcia")
                .authorities(new SimpleGrantedAuthority(RolesService.PROFESSOR))))
                .andExpect(status().isForbidden());
    }

    @Test
    void professorCannotPostToImportGroupsEvenWithCsrf() throws Exception {
        mockMvc.perform(post("/student/import/groups").with(csrf())
                .with(user("mgarcia").authorities(new SimpleGrantedAuthority(RolesService.PROFESSOR))))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentListWithoutActiveCourseRedirectsToSubjectList() throws Exception {
        mockMvc.perform(get("/student/list").with(user("admin")
                .authorities(new SimpleGrantedAuthority(RolesService.ADMIN))))
                .andExpect(redirectedUrl("/subject/list"));
    }

    @Test
    void attendancePostWithInvalidCsrfIsForbidden() throws Exception {
        // Sin sesión y sin token se manda al login como sesión caducada; con un token falso, 403
        mockMvc.perform(post("/attendance/take/1").with(csrf().useInvalidToken())
                .with(user("admin").authorities(new SimpleGrantedAuthority(RolesService.ADMIN))))
                .andExpect(status().isForbidden());
    }

    @Test
    void attendanceListIsNotFoundWhenDisabled() throws Exception {
        mockMvc.perform(get("/attendance/list").with(user("admin")
                .authorities(new SimpleGrantedAuthority(RolesService.ADMIN))))
                .andExpect(status().isNotFound());
    }

    @Test
    void attendanceHistoryIsNotFoundWhenDisabled() throws Exception {
        mockMvc.perform(get("/attendance/history").with(user("admin")
                .authorities(new SimpleGrantedAuthority(RolesService.ADMIN))))
                .andExpect(status().isNotFound());
    }

    @Test
    void evaluationPagesWithoutActiveCourseRedirectToSubjectList() throws Exception {
        for (String url : new String[] { "/grade/list", "/grade/edit", "/criteria/edit",
                "/result/list", "/result/details/1" }) {
            mockMvc.perform(get(url).with(user("admin")
                    .authorities(new SimpleGrantedAuthority(RolesService.ADMIN))))
                    .andExpect(redirectedUrl("/subject/list"));
        }
    }

    @Test
    void evaluationPostsWithInvalidCsrfAreForbidden() throws Exception {
        for (String url : new String[] { "/grade/edit", "/criteria/edit", "/result/calculate" }) {
            mockMvc.perform(post(url).with(csrf().useInvalidToken()).with(user("admin")
                    .authorities(new SimpleGrantedAuthority(RolesService.ADMIN))))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    @Transactional
    void resultThatDoesNotExistIsNotFound() throws Exception {
        AcademicYear course = createCourse();
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(get("/course/select/" + course.getId()).session(session)
                .with(user("admin").authorities(new SimpleGrantedAuthority(RolesService.ADMIN))))
                .andExpect(redirectedUrl("/course/home"));
        mockMvc.perform(get("/result/details/999999").session(session)
                .with(user("admin").authorities(new SimpleGrantedAuthority(RolesService.ADMIN))))
                .andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void professorCanSeeAndDownloadMaterialsOfAnotherCourseOfTheSubject() throws Exception {
        User professor = createProfessor("profesor.materiales.otro.curso");
        Subject subject = subjectsService
                .addSubject(new Subject("PRUEBA-06", "Materiales", null));
        AcademicYear activeCourse = createCourse(subject, 2026);
        AcademicYear otherCourse = createCourse(subject, 2025);
        teacherAssignmentsService.assignProfessor(professor, activeCourse);
        Material material = createMaterial(otherCourse, "Tema de otro curso");
        MockHttpSession session = new MockHttpSession();
        selectCourse(activeCourse, session, professor.getUsername());

        mockMvc.perform(get("/material/details/" + material.getId()).session(session)
                .with(user(professor.getUsername())
                        .authorities(new SimpleGrantedAuthority(RolesService.PROFESSOR))))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        not(containsString("/material/edit/" + material.getId()))));

        mockMvc.perform(get("/material/download/" + material.getId() + "/1").session(session)
                .with(user(professor.getUsername())
                        .authorities(new SimpleGrantedAuthority(RolesService.PROFESSOR))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/material/edit/" + material.getId()).session(session)
                .with(user(professor.getUsername())
                        .authorities(new SimpleGrantedAuthority(RolesService.PROFESSOR))))
                .andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void materialsOfAnotherSubjectAreNotFound() throws Exception {
        User professor = createProfessor("profesor.materiales.otra.asignatura");
        Subject subject = subjectsService
                .addSubject(new Subject("PRUEBA-06", "Materiales", null));
        AcademicYear activeCourse = createCourse(subject, 2026);
        teacherAssignmentsService.assignProfessor(professor, activeCourse);
        Subject otherSubject = subjectsService
                .addSubject(new Subject("PRUEBA-07", "Otra asignatura", null));
        AcademicYear otherCourse = createCourse(otherSubject, 2026);
        Material material = createMaterial(otherCourse, "Tema ajeno");
        MockHttpSession session = new MockHttpSession();
        selectCourse(activeCourse, session, professor.getUsername());

        mockMvc.perform(get("/material/details/" + material.getId()).session(session)
                .with(user(professor.getUsername())
                        .authorities(new SimpleGrantedAuthority(RolesService.PROFESSOR))))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/material/download/" + material.getId() + "/1").session(session)
                .with(user(professor.getUsername())
                        .authorities(new SimpleGrantedAuthority(RolesService.PROFESSOR))))
                .andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void professorCanBringSeveralMaterialsFromAnotherCourseAtOnce() throws Exception {
        User professor = createProfessor("profesor.trae.varios.materiales");
        Subject subject = subjectsService
                .addSubject(new Subject("PRUEBA-08", "Materiales", null));
        AcademicYear activeCourse = createCourse(subject, 2026);
        AcademicYear sourceCourse = createCourse(subject, 2025);
        teacherAssignmentsService.assignProfessor(professor, activeCourse);
        Material first = createMaterial(sourceCourse, "Tema 1");
        Material second = createMaterial(sourceCourse, "Tema 2");
        MockHttpSession session = new MockHttpSession();
        selectCourse(activeCourse, session, professor.getUsername());

        mockMvc.perform(post("/material/other").session(session).with(csrf())
                .param("courseId", sourceCourse.getId().toString())
                .param("materialIds", first.getId().toString(), second.getId().toString())
                .with(user(professor.getUsername())
                        .authorities(new SimpleGrantedAuthority(RolesService.PROFESSOR))))
                .andExpect(redirectedUrl("/material/list"));

        assertEquals(2, materialsService.countMaterials(activeCourse));
    }

    @Test
    @Transactional
    void materialAlreadyInTheCourseIsNotBroughtAgain() throws Exception {
        User professor = createProfessor("profesor.trae.titulo.repetido");
        Subject subject = subjectsService
                .addSubject(new Subject("PRUEBA-09", "Materiales", null));
        AcademicYear activeCourse = createCourse(subject, 2026);
        AcademicYear sourceCourse = createCourse(subject, 2025);
        teacherAssignmentsService.assignProfessor(professor, activeCourse);
        Material first = createMaterial(sourceCourse, "Tema 1");
        Material second = createMaterial(sourceCourse, "Tema 2");
        createMaterial(activeCourse, "Tema 1");
        MockHttpSession session = new MockHttpSession();
        selectCourse(activeCourse, session, professor.getUsername());

        mockMvc.perform(post("/material/other").session(session).with(csrf())
                .param("courseId", sourceCourse.getId().toString())
                .param("materialIds", first.getId().toString(), second.getId().toString())
                .with(user(professor.getUsername())
                        .authorities(new SimpleGrantedAuthority(RolesService.PROFESSOR))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No se ha tra")));

        assertEquals(1, materialsService.countMaterials(activeCourse));
    }

    @Test
    @Transactional
    void materialFromAnotherSubjectCannotBeBrought() throws Exception {
        User professor = createProfessor("profesor.trae.otra.asignatura");
        Subject subject = subjectsService
                .addSubject(new Subject("PRUEBA-10", "Materiales", null));
        AcademicYear activeCourse = createCourse(subject, 2026);
        AcademicYear sourceCourse = createCourse(subject, 2025);
        teacherAssignmentsService.assignProfessor(professor, activeCourse);
        Subject otherSubject = subjectsService
                .addSubject(new Subject("PRUEBA-11", "Otra asignatura", null));
        AcademicYear otherCourse = createCourse(otherSubject, 2025);
        Material material = createMaterial(otherCourse, "Tema ajeno");
        MockHttpSession session = new MockHttpSession();
        selectCourse(activeCourse, session, professor.getUsername());

        mockMvc.perform(post("/material/other").session(session).with(csrf())
                .param("courseId", sourceCourse.getId().toString())
                .param("materialIds", material.getId().toString())
                .with(user(professor.getUsername())
                        .authorities(new SimpleGrantedAuthority(RolesService.PROFESSOR))))
                .andExpect(status().isNotFound());
    }

    private User createProfessor(String username) {
        User professor = new User(username, "Profesor", "De Prueba", username + "@uniovi.es");
        professor.setPassword("ClaveProfesorPrueba2026");
        return usersService.createProfessor(professor);
    }

    private AcademicYear createCourse() {
        Subject subject = subjectsService.addSubject(new Subject("PRUEBA-05", "Seguridad", null));
        return createCourse(subject, 2026);
    }

    private AcademicYear createCourse(Subject subject, int startYear) {
        return academicYearsService.addAcademicYear(new AcademicYear(subject, startYear,
                startYear + 1, LocalDate.of(startYear, 9, 7),
                LocalDate.of(startYear + 1, 7, 9)));
    }

    private Material createMaterial(AcademicYear course, String title) {
        return materialsService.addMaterial(
                new Material(course, title, MaterialType.SLIDES, null), course,
                new MockMultipartFile("file", "material.pdf", "application/pdf",
                        "%PDF-1.4\n%%EOF\n".getBytes(StandardCharsets.US_ASCII)),
                usersService.getUserByUsername("admin"));
    }

    private void selectCourse(AcademicYear course, MockHttpSession session, String username)
            throws Exception {
        mockMvc.perform(get("/course/select/" + course.getId()).session(session)
                .with(user(username)
                        .authorities(new SimpleGrantedAuthority(RolesService.PROFESSOR))))
                .andExpect(redirectedUrl("/course/home"));
    }

}
