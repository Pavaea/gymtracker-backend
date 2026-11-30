package com.gymtracker.backend.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class RegistrationIntegrationTest extends IntegrationTest {

    @Test
    void registeredUserGetsAWorkingToken() throws Exception {
        String body = register(newUsername(), "long-enough")
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String token = JsonPath.read(body, "$.token");

        mvc.perform(auth(get("/api/sessions"), token)).andExpect(status().isOk());
    }

    @Test
    void takenUsernameIsConflict() throws Exception {
        String username = newUsername();
        register(username, "long-enough").andExpect(status().isCreated());

        register(username, "another-one").andExpect(status().isConflict());
    }

    @Test
    void shortPasswordIsBadRequest() throws Exception {
        register(newUsername(), "short").andExpect(status().isBadRequest());
    }

    @Test
    void usernameWithSpacesIsBadRequest() throws Exception {
        register("no spaces allowed", "long-enough").andExpect(status().isBadRequest());
    }

    private ResultActions register(String username, String password) throws Exception {
        return mvc.perform(post("/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)));
    }

    private static String newUsername() {
        return "u" + UUID.randomUUID().toString().substring(0, 8);
    }
}
