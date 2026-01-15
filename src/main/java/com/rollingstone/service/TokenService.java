package com.rollingstone.service;



import com.rollingstone.config.KcProps;
import com.rollingstone.dto.TokenResponse;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.util.Map;

@Service
public class TokenService {

    private final RestClient rest;
    private final KcProps props;
    private final URI tokenUri;

    public TokenService(KcProps props) {
        this.props = props;
        this.rest = RestClient.builder().build();
        this.tokenUri = URI.create(props.getBaseUrl().replaceAll("/+$","")
                + "/realms/" + props.getRealm() + "/protocol/openid-connect/token");
    }

    public TokenResponse passwordGrant(String username, String password, String scope) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "password");
        form.add("client_id", props.getPasswordClient().getClientId());
        form.add("client_secret", props.getPasswordClient().getClientSecret());
        form.add("username", username);
        form.add("password", password);
        if (scope != null && !scope.isBlank()) form.add("scope", scope);

        return postForm(form);
    }

    public TokenResponse clientCredentials(String scope) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", props.getMachineClient().getClientId());
        form.add("client_secret", props.getMachineClient().getClientSecret());
        if (scope != null && !scope.isBlank()) form.add("scope", scope);

        return postForm(form);
    }

    private TokenResponse postForm(MultiValueMap<String, String> form) {
        try {
            return rest.post()
                    .uri(tokenUri)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(form)
                    .retrieve()
                    .body(TokenResponse.class);
        } catch (HttpStatusCodeException ex) {
            // Bubble up Keycloak error to client as JSON
            String body = ex.getResponseBodyAsString();
            throw new TokenHttpException(ex.getStatusCode(), body);
        }
    }

    public static class TokenHttpException extends RuntimeException {
        private final HttpStatusCode status;
        private final String rawBody;
        public TokenHttpException(HttpStatusCode status, String rawBody) {
            super("Token endpoint error: " + status + " " + rawBody);
            this.status = status; this.rawBody = rawBody;
        }
        public HttpStatusCode getStatus() { return status; }
        public String getRawBody() { return rawBody; }
    }
}

