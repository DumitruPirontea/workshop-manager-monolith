package com.workshopmanager;

import com.workshopmanager.auth.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("demo")
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, AuthTests.CatalogProbe.class})
class AuthTests {

    @Autowired private MockMvc mvc;
    @Autowired private JsonMapper json;
    @Autowired private UserRepository users;
    @Autowired private PasswordEncoder passwords;

    @Test
    void authenticatesWithHashedPasswordAndReadsIdentity() throws Exception {
        var hash = users.findByUsername("admin").orElseThrow().getPasswordHash();
        assertThat(passwords.matches("admin123", hash)).isTrue();
        String bearer = login("admin", "admin123");
        mvc.perform(get("/api/auth/me").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void rejectsIncorrectCredentialsAndMissingFields() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void healthIsPublicButIdentityRequiresAValidToken() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void mechanicCanReadCatalogButOnlyAdminCanWrite() throws Exception {
        String mechanic = login("mechanic", "mechanic123");
        mvc.perform(get("/api/parts/probe").header("Authorization", mechanic))
                .andExpect(status().isOk());
        mvc.perform(post("/api/parts/probe").header("Authorization", mechanic))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/parts/probe").header("Authorization", login("admin", "admin123")))
                .andExpect(status().isOk());
    }

    private String login(String username, String password) throws Exception {
        var body = json.writeValueAsString(java.util.Map.of("username", username, "password", password));
        var response = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expiresAt").exists())
                .andReturn().getResponse();
        return "Bearer " + json.readTree(response.getContentAsString()).get("accessToken").asString();
    }

    // Test-only endpoints exercise the real filter chain without changing inventory.
    @RestController
    static class CatalogProbe {
        @GetMapping("/api/parts/probe")
        String read() { return "read"; }

        @PostMapping("/api/parts/probe")
        String write() { return "write"; }
    }
}
