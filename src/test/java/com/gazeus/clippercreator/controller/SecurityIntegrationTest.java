package com.gazeus.clippercreator.controller;

import com.gazeus.clippercreator.service.EmailAlreadyUsedException;
import com.gazeus.clippercreator.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UserService userService;

    @BeforeEach
    void seedUser() {
        try {
            userService.register("login@example.com", "secret123");
        } catch (EmailAlreadyUsedException ignored) {
            // já existe nesta execução de contexto
        }
    }

    @Test
    void anonymousIsRedirectedToLogin() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void validCredentialsAuthenticate() throws Exception {
        mockMvc.perform(formLogin("/login").user("login@example.com").password("secret123"))
                .andExpect(authenticated());
    }

    @Test
    void invalidCredentialsFail() throws Exception {
        mockMvc.perform(formLogin("/login").user("login@example.com").password("wrong"))
                .andExpect(unauthenticated());
    }

    @Test
    void loginPageIsPublic() throws Exception {
        mockMvc.perform(get("/login")).andExpect(status().isOk());
    }

    @Test
    void normalUserCannotOpenSuperAdmin() throws Exception {
        mockMvc.perform(get("/admin")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("login@example.com")
                                .roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void configuredSuperAdminCanOpenSuperAdmin() throws Exception {
        try {
            userService.register("douglas.real@gmail.com", "secret123");
        } catch (EmailAlreadyUsedException ignored) {
            // já existe nesta execução de contexto
        }

        mockMvc.perform(formLogin("/login").user("douglas.real@gmail.com").password("secret123"))
                .andExpect(authenticated().withRoles("SUPER_ADMIN"));
        mockMvc.perform(get("/admin")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("douglas.real@gmail.com")
                                .roles("SUPER_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/index"));
    }
}
