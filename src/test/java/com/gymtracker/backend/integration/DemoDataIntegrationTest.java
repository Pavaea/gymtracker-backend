package com.gymtracker.backend.integration;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "app.demo.enabled=true")
class DemoDataIntegrationTest extends IntegrationTest {

    @Test
    void demoAccountHasHistoryForStats() throws Exception {
        String token = loginAs("demo", "demo1234");

        mvc.perform(auth(get("/api/sessions"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThan(10)));
        mvc.perform(auth(get("/api/stats/prs"), token)).andExpect(jsonPath("$", hasSize(8)));
        mvc.perform(auth(get("/api/stats/weekly").param("weeks", "6"), token))
                .andExpect(jsonPath("$[1].workSets").value(25));
    }
}
