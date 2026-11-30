package com.gymtracker.backend.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThan;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymtracker.backend.domain.session.WorkoutSessionRepository;
import com.gymtracker.backend.domain.user.AppUser;
import com.gymtracker.backend.domain.user.AppUserRepository;
import com.gymtracker.backend.service.DemoAccountService;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@TestPropertySource(properties = {"app.demo.max-live=2", "app.demo.max-per-ip-per-hour=1"})
class VisitorDemoIntegrationTest extends IntegrationTest {

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private WorkoutSessionRepository sessionRepository;

    @Autowired
    private DemoAccountService demoAccountService;

    private static int lastIp;

    @BeforeEach
    void removeDemoUsers() {
        userRepository.deleteDemoUsersCreatedBefore(LocalDateTime.now().plusYears(1));
    }

    @Test
    void demoAccountComesWithHistoryAndAWorkingToken() throws Exception {
        String body = body(demoFrom(nextIp()));
        String token = JsonPath.read(body, "$.token");
        String username = JsonPath.read(body, "$.username");

        assertThat(username).startsWith("demo-");
        mvc.perform(auth(get("/api/sessions"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThan(10)));
    }

    @Test
    void sameIpIsLimited() throws Exception {
        String sameIp = nextIp();
        mvc.perform(demoFrom(sameIp)).andExpect(status().isCreated());

        mvc.perform(demoFrom(sameIp)).andExpect(status().isTooManyRequests());
    }

    @Test
    void noMoreDemosOnceAllSlotsAreUsed() throws Exception {
        mvc.perform(demoFrom(nextIp())).andExpect(status().isCreated());
        mvc.perform(demoFrom(nextIp())).andExpect(status().isCreated());

        mvc.perform(demoFrom(nextIp())).andExpect(status().isServiceUnavailable());
    }

    @Test
    void cleanupDeletesExpiredDemosWithTheirWorkoutsButKeepsRealUsers() throws Exception {
        String demoName = JsonPath.read(body(demoFrom(nextIp())), "$.username");
        AppUser demo = userRepository.findByUsername(demoName).orElseThrow();
        demo.setCreatedAt(LocalDateTime.now().minusHours(3));
        userRepository.save(demo);
        String realUser = createUser();

        demoAccountService.deleteExpiredDemoUsers();

        assertThat(userRepository.findByUsername(demoName)).isEmpty();
        assertThat(sessionRepository.findByAppUserUsernameOrderByStartTimeDesc(demoName))
                .isEmpty();
        assertThat(userRepository.findByUsername(realUser)).isPresent();
    }

    private MockHttpServletRequestBuilder demoFrom(String clientIp) {
        return post("/demo").with(request -> {
            request.setRemoteAddr(clientIp);
            return request;
        });
    }

    private String nextIp() {
        return "203.0.113." + ++lastIp;
    }
}
