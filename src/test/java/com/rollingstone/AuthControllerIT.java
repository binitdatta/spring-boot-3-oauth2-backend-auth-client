// src/test/java/com/rollingstone/AuthControllerIT.java
package com.rollingstone;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AuthControllerIT {

    @LocalServerPort
    int port;

    static MockWebServer keycloak;   // started before context via @DynamicPropertySource
    RestTemplate rest = new RestTemplate();

    @DynamicPropertySource
    static void setProps(DynamicPropertyRegistry r) throws IOException {
        keycloak = new MockWebServer();
        keycloak.start();

        String base = keycloak.url("/").toString().replaceAll("/+$", "");
        // Override BOTH kc.* and KC_* so ANY binding style points to mock
        r.add("kc.base-url", () -> base);
        r.add("kc.realm", () -> "demo");
        r.add("kc.password-client.client-id", () -> "app-ropc");
        r.add("kc.password-client.client-secret", () -> "secret-ropc");
        r.add("kc.machine-client.client-id", () -> "app-machine");
        r.add("kc.machine-client.client-secret", () -> "secret-machine");

        r.add("KC_BASE_URL", () -> base);
        r.add("KC_REALM", () -> "demo");
        r.add("KC_PASSWORD_CLIENT_ID", () -> "app-ropc");
        r.add("KC_PASSWORD_CLIENT_SECRET", () -> "secret-ropc");
        r.add("KC_MACHINE_CLIENT_ID", () -> "app-machine");
        r.add("KC_MACHINE_CLIENT_SECRET", () -> "secret-machine");
    }

    @AfterAll
    static void shutdown() throws IOException {
        if (keycloak != null) keycloak.shutdown();
    }

    @Test
    void passwordGrant_returnsTokens_and_calls_mock() throws Exception {
        String kcJson = """
          {
            "access_token":"aaa.bbb.ccc",
            "expires_in":300,
            "refresh_expires_in":1800,
            "refresh_token":"rrr.sss.ttt",
            "token_type":"Bearer",
            "scope":"openid profile email",
            "session_state":"abc-123"
          }
        """;
        keycloak.enqueue(new MockResponse().setResponseCode(200)
                .addHeader("Content-Type", "application/json").setBody(kcJson));

        String base = "http://localhost:" + port;
        var req = Map.of("username","davidsmith","password","password","scope","openid profile");

        ResponseEntity<String> resp = rest.postForEntity(
                base + "/auth/password",
                new HttpEntity<>(req, jsonHeaders()),
                String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        // prove app really hit the mock
        var recorded = keycloak.takeRequest();
        assertThat(recorded).isNotNull();
        assertThat(recorded.getMethod()).isEqualTo("POST");
        assertThat(recorded.getPath()).startsWith("/realms/demo/protocol/openid-connect/token");

        // light content assertion (we proxied KC JSON)
        assertThat(resp.getBody()).contains("\"access_token\":\"aaa.bbb.ccc\"");
        assertThat(resp.getBody()).contains("\"refresh_token\":\"rrr.sss.ttt\"");
        assertThat(resp.getBody()).contains("\"scope\":\"openid profile email\"");
    }

    @Test
    void clientCredentials_returnsTokens_and_calls_mock() throws Exception {
        String kcJson = """
          {
            "access_token":"mmm.nnn.ooo",
            "expires_in":300,
            "refresh_expires_in":0,
            "token_type":"Bearer",
            "scope":"openid profile email"
          }
        """;
        keycloak.enqueue(new MockResponse().setResponseCode(200)
                .addHeader("Content-Type", "application/json").setBody(kcJson));

        String base = "http://localhost:" + port;
        var req = Map.of("scope","openid profile");

        ResponseEntity<String> resp = rest.postForEntity(
                base + "/auth/client",
                new HttpEntity<>(req, jsonHeaders()),
                String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        var recorded = keycloak.takeRequest();
        assertThat(recorded).isNotNull();
        assertThat(recorded.getMethod()).isEqualTo("POST");
        assertThat(recorded.getPath()).startsWith("/realms/demo/protocol/openid-connect/token");

        assertThat(resp.getBody()).contains("\"access_token\":\"mmm.nnn.ooo\"");
        assertThat(resp.getBody()).contains("\"scope\":\"openid profile email\"");
    }

    private static HttpHeaders jsonHeaders() {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.setAccept(List.of(MediaType.APPLICATION_JSON));
        return h;
    }
}
