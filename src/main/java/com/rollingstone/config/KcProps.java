package com.rollingstone.config;


import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "kc")
public class KcProps {

    private String baseUrl; // e.g., https://keycloak.example.com
    private String realm;

    private Client passwordClient = new Client();
    private Client machineClient = new Client();

    public static class Client {
        private String clientId;
        private String clientSecret;

        public String getClientId() { return clientId; }
        public void setClientId(String clientId) { this.clientId = clientId; }

        public String getClientSecret() { return clientSecret; }
        public void setClientSecret(String clientSecret) { this.clientSecret = clientSecret; }
    }

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    public String getRealm() { return realm; }
    public void setRealm(String realm) { this.realm = realm; }

    public Client getPasswordClient() { return passwordClient; }
    public void setPasswordClient(Client passwordClient) { this.passwordClient = passwordClient; }

    public Client getMachineClient() { return machineClient; }
    public void setMachineClient(Client machineClient) { this.machineClient = machineClient; }
}
