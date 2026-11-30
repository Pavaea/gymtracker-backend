package com.gymtracker.backend.integration;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymtracker.backend.domain.user.AppUserRepository;
import com.gymtracker.backend.domain.user.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class AdminIntegrationTest extends IntegrationTest {

    @Autowired
    private AppUserRepository userRepository;

    private String admin;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        admin = createUser(Role.ADMIN);
        adminToken = login(admin);
    }

    @Test
    void userListContainsNoPasswordHashes() throws Exception {
        String user = createUser();

        mvc.perform(auth(get("/api/admin/users"), adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.username == '%s')].role".formatted(user))
                        .value("USER"))
                .andExpect(content().string(not(containsString("password"))))
                .andExpect(content().string(not(containsString("$2a$"))));
    }

    @Test
    void regularUserCannotUseAdminApi() throws Exception {
        mvc.perform(auth(get("/api/admin/users"), tokenForNewUser())).andExpect(status().isForbidden());
    }

    @Test
    void deletedUserCanNoLongerLogIn() throws Exception {
        String user = createUser();
        String userId =
                userRepository.findByUsername(user).orElseThrow().getId().toString();

        mvc.perform(auth(delete("/api/admin/users/{id}", userId), adminToken)).andExpect(status().isNoContent());

        mvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(user, PASSWORD)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminCannotDeleteThemselves() throws Exception {
        String adminId =
                userRepository.findByUsername(admin).orElseThrow().getId().toString();

        mvc.perform(auth(delete("/api/admin/users/{id}", adminId), adminToken)).andExpect(status().isBadRequest());
    }
}
