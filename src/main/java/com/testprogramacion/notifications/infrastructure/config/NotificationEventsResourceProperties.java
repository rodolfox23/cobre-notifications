package com.testprogramacion.notifications.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "notifications.events")
public class NotificationEventsResourceProperties {

    private String resource = "classpath:notification_events.json";

    public String getResource() {
        return resource;
    }

    public void setResource(String resource) {
        this.resource = resource;
    }
}
