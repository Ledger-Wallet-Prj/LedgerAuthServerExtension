package com.example.webhook;

import org.jboss.logging.Logger;
import org.keycloak.Config;
import org.keycloak.events.EventListenerProvider;
import org.keycloak.events.EventListenerProviderFactory;
import org.keycloak.events.EventType;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class WebhookEventListenerProviderFactory implements EventListenerProviderFactory {

    private static final Logger log = Logger.getLogger(WebhookEventListenerProvider.class);

    public static final String ID = "outbox-event-listener";

    private Set<EventType> includedEventTypes;

    @Override
    public EventListenerProvider create(KeycloakSession session) {
        return new WebhookEventListenerProvider(session, includedEventTypes);
    }

    @Override
    public void init(Config.Scope config) {

        // Parse included event types
        Set<EventType> parsed = new HashSet<>();
        String eventTypesStr = config.get("eventTypes", "");
        if (!eventTypesStr.isEmpty()) {
            for (String type : eventTypesStr.split(",")) {
                try {
                    parsed.add(EventType.valueOf(type.trim()));
                } catch (IllegalArgumentException e) {
                    log.warnf("Ignoring unknown event type in outbox event listener config: '%s'", type.trim());
                }
            }
        }
        this.includedEventTypes = Collections.unmodifiableSet(parsed);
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