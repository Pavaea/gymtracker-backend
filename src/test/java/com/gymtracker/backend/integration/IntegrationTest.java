package com.gymtracker.backend.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymtracker.backend.domain.user.AppUser;
import com.gymtracker.backend.domain.user.AppUserRepository;
import com.gymtracker.backend.domain.user.Role;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;

@SpringBootTest(properties = {"JWT_SECRET=integration-test-secret", "spring.jpa.show-sql=false"})
@AutoConfigureMockMvc
abstract class IntegrationTest {

    static final String PASSWORD = "secret";

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        POSTGRES.start();
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    String createUser() {
        return createUser(Role.USER);
    }

    String createUser(Role role) {
        AppUser user = new AppUser();
        user.setUsername("user-" + UUID.randomUUID());
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user.setRole(role);
        return userRepository.save(user).getUsername();
    }

    String login(String username) throws Exception {
        return loginAs(username, PASSWORD);
    }

    String loginAs(String username, String password) throws Exception {
        String body = mvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    String tokenForNewUser() throws Exception {
        return login(createUser());
    }

    String exerciseId(String token, String name) throws Exception {
        String body = body(auth(get("/api/exercises"), token));
        return JsonPath.<List<String>>read(body, "$[?(@.name == '%s')].id".formatted(name))
                .getFirst();
    }

    String startSession(String token) throws Exception {
        return JsonPath.read(body(auth(post("/api/sessions"), token)), "$.id");
    }

    String addExercise(String token, String sessionId, String exerciseId) throws Exception {
        String body = body(json(
                post("/api/sessions/{id}/exercises", sessionId),
                token,
                "{\"exerciseId\":\"%s\"}".formatted(exerciseId)));
        return JsonPath.read(body, "$.exercises[-1].id");
    }

    void addSet(String token, String sessionId, String performedExerciseId, String set) throws Exception {
        mvc.perform(json(post("/api/sessions/{id}/exercises/{pe}/sets", sessionId, performedExerciseId), token, set))
                .andExpect(status().isCreated());
    }

    void closeSession(String token, String sessionId) throws Exception {
        mvc.perform(auth(post("/api/sessions/{id}/close", sessionId), token)).andExpect(status().isOk());
    }

    String body(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request)
                .andExpect(status().is2xxSuccessful())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, String token) {
        return request.header("Authorization", "Bearer " + token);
    }

    static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String token, String body) {
        return auth(request, token).contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
