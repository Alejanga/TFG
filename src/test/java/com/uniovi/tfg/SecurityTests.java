package com.uniovi.tfg;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.uniovi.tfg.entities.User;
import com.uniovi.tfg.services.RolesService;
import com.uniovi.tfg.services.UsersService;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsersService usersService;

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

}
