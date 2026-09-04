package com.example.webhook;

import com.example.webhook.entity.OutboxEventEntity;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.EntityManager;
import org.jboss.logging.Logger;
import org.keycloak.connections.jpa.JpaConnectionProvider;
import org.keycloak.events.Event;
import org.keycloak.events.EventListenerProvider;
import org.keycloak.events.EventType;
import org.keycloak.events.admin.AdminEvent;
import org.keycloak.models.KeycloakSession;
import org.keycloak.util.JsonSerialization;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;

public class WebhookEventListenerProvider implements EventListenerProvider {

    private static final Logger log = Logger.getLogger(WebhookEventListenerProvider.class);

    private final KeycloakSession session;
    private final Set<EventType> includedEventTypes;

    public WebhookEventListenerProvider(KeycloakSession session, Set<EventType> includedEventTypes) {
        this.session = session;
        this.includedEventTypes = includedEventTypes;
    }

    @Override
    public void onEvent(Event event) {
        // Filter events if specific types are configured
        if (!includedEventTypes.isEmpty() && !includedEventTypes.contains(event.getType())) {
            return;
        }

        try {
            UUID eventId = UUID.randomUUID();

            ObjectNode payload = JsonSerialization.createObjectNode();

            payload.put("event_id", eventId.toString());
            payload.put("event_type", "user_event");
            payload.put("timestamp", Instant.ofEpochMilli(event.getTime()).toString());

            ObjectNode data = payload.putObject("data");

            data.put("type", event.getType().toString());
            data.put("realm_id", event.getRealmId());
            data.put("realm_name", event.getRealmName());
            data.put("client_id", event.getClientId());
            data.put("user_id", event.getUserId());
            data.put("session_id", event.getSessionId());
            data.put("ip_address", event.getIpAddress());

            if (event.getDetails() != null) {
                ObjectNode details = data.putObject("details");
                event.getDetails().forEach(details::put);
            }

            saveToOutbox(
                    eventId,
                    "USER",
                    event.getUserId() != null ? event.getUserId() : "SYSTEM",
                    event.getType().toString(),
                    payload
            );
        } catch (Exception e) {
            log.error("Failed to write event to Outbox table", e);
        }
    }

    @Override
    public void onEvent(AdminEvent event, boolean includeRepresentation) { }

    @Override
    public void close() { }

    private void saveToOutbox(UUID eventId, String aggregateType, String aggregateId, String type, ObjectNode jsonPayload) {
        EntityManager em = session.getProvider(JpaConnectionProvider.class).getEntityManager();

        OutboxEventEntity entity = new OutboxEventEntity(
                eventId,
                aggregateType,
                aggregateId,
                type,
                jsonPayload.toString(),
                OffsetDateTime.now(ZoneOffset.UTC)
        );

        em.persist(entity);
    }
}