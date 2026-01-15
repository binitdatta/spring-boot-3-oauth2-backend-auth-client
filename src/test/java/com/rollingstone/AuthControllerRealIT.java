package com.rollingstone;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named = "RUN_KC_IT", matches = "true") // opt-in
class AuthControllerRealIT {

    @LocalServerPort
    int port;

    RestTemplate rest;
    static final ObjectMapper OM = new ObjectMapper();

    // These must be set in your environment for ROPC
    String ropcUser = System.getenv("ROPC_USERNAME");
    String ropcPass = System.getenv("ROPC_PASSWORD");

    @BeforeEach
    void setup() {
        rest = new RestTemplate();
    }

//    static RestTemplate rest;
//
//    @BeforeAll
//    static void setUpAll() {
//        rest = new RestTemplate();
//    }

    @Test
    @DisplayName("ROPC: /auth/password returns tokens from real Keycloak")
    void passwordGrant_realKeycloak() throws Exception {
        Assumptions.assumeTrue(ropcUser != null && !ropcUser.isBlank(), "ROPC_USERNAME not set");
        Assumptions.assumeTrue(ropcPass != null && !ropcPass.isBlank(), "ROPC_PASSWORD not set");

        String base = "http://localhost:" + port;

        Map<String, Object> req = Map.of(
                "username", ropcUser,
                "password", ropcPass,
                "scope", "openid profile"
        );

        ResponseEntity<String> resp = rest.postForEntity(
                base + "/auth/password",
                new HttpEntity<>(req, jsonHeaders()),
                String.class
        );

        assertThat(resp.getStatusCode().is2xxSuccessful())
                .withFailMessage("Expected 2xx but got %s. Body:\n%s", resp.getStatusCode(), resp.getBody())
                .isTrue();

        Map<String,Object> body = OM.readValue(resp.getBody(), new TypeReference<>() {});
        assertThat(asString(body.get("access_token"))).isNotBlank();
        // With ROPC we expect a refresh_token
        assertThat(asString(body.get("refresh_token"))).isNotBlank();
        assertThat(asString(body.get("scope"))).contains("openid");
    }

    @Test
    @DisplayName("Client Credentials: /auth/client returns access token from real Keycloak")
    void clientCredentials_realKeycloak() throws Exception {
        String base = "http://localhost:" + port;

        Map<String, Object> req = Map.of("scope", "openid profile");

        ResponseEntity<String> resp = rest.postForEntity(
                base + "/auth/client",
                new HttpEntity<>(req, jsonHeaders()),
                String.class
        );

        assertThat(resp.getStatusCode().is2xxSuccessful())
                .withFailMessage("Expected 2xx but got %s. Body:\n%s", resp.getStatusCode(), resp.getBody())
                .isTrue();

        Map<String,Object> body = OM.readValue(resp.getBody(), new TypeReference<>() {});
        assertThat(asString(body.get("access_token"))).isNotBlank();
        // Refresh token is usually absent for client credentials
        if (body.containsKey("refresh_token")) {
            assertThat(asString(body.get("refresh_token"))).isNotBlank();
        }
        assertThat(asString(body.get("scope"))).contains("profile");
    }

    /* ------------ helpers ------------ */

    private static HttpHeaders jsonHeaders() {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.setAccept(List.of(MediaType.APPLICATION_JSON));
        return h;
    }

    private static String asString(Object v) {
        return v == null ? "" : String.valueOf(v);
    }
}
