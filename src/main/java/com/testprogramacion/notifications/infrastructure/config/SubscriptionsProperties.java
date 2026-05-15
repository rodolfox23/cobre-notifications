package com.testprogramacion.notifications.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@ConfigurationProperties(prefix = "notifications.subscriptions")
public class SubscriptionsProperties {

    private Map<String, List<String>> clients = new HashMap<>();

    public Map<String, List<String>> getClients() {
        return clients;
    }

    public void setClients(Map<String, List<String>> clients) {
        this.clients = clients;
    }

    public List<String> eventTypesFor(String clientId) {
        List<String> configured = clients.get(clientId);
        return configured == null ? List.of() : new ArrayList<>(configured);
    }
}
