package com.messageboard;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@TestPropertySource(properties = "app.security.auth-requests-per-minute=3")
class AuthRateLimitIT extends IntegrationTestBase {

    @Autowired
    MockMvc mvc;

    @Test
    void fourthRapidLoginAttemptIsRejectedButReadsStillWork() throws Exception {
        for (int i = 0; i < 3; i++) {
            mvc.perform(login("ghost_" + i)).andExpect(status().isUnauthorized());
        }
        mvc.perform(login("ghost_x"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("Too many")));

        mvc.perform(get("/api/posts")).andExpect(status().isOk());
    }

    @Test
    void apiResponsesCarryStrictSecurityHeaders() throws Exception {
        mvc.perform(get("/api/posts"))
                .andExpect(header().string("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().exists("X-Frame-Options"));
    }

    private static org.springframework.test.web.servlet.RequestBuilder login(String username) {
        return post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"wrong-password\"}");
    }
}
