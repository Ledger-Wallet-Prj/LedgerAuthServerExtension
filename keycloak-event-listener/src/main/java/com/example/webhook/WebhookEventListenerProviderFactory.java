package com.example.webhook;

import org.keycloak.Config;
import org.keycloak.events.EventListenerProvider;
import org.keycloak.events.EventListenerProviderFactory;
import org.keycloak.events.EventType;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;

import java.util.HashSet;
import java.util.Set;

public class WebhookEventListenerProviderFactory implements EventListenerProviderFactory {

    public static final String ID = "webhook";

    private Set<EventType> includedEventTypes;

    @Override
    public EventListenerProvider create(KeycloakSession session) {
        return new WebhookEventListenerProvider(session, includedEventTypes);
    }

    @Override
    public void init(Config.Scope config) {

        // Parse included event types
        this.includedEventTypes = new HashSet<>();
        String eventTypesStr = config.get("eventTypes", "");
        if (!eventTypesStr.isEmpty()) {
            for (String type : eventTypesStr.split(",")) {
                try {
                    includedEventTypes.add(EventType.valueOf(type.trim()));
                } catch (IllegalArgumentException e) {
                    // Skip invalid event types
                }
            }
        }
    }

    @Override
    public void postInit(KeycloakSessionFactory factory) { }

    @Override
    public void close() { }

    @Override
    public String getId() {
        return ID;
    }
}