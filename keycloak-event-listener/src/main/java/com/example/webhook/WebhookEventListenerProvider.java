package com.example.webhook;

import com.example.webhook.entity.OutboxEventEntity;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.EntityManager;
import org.keycloak.connections.jpa.JpaConnectionProvider;
import org.keycloak.events.Event;
import org.keycloak.events.EventListenerProvider;
import org.keycloak.events.EventType;
import org.keycloak.events.admin.AdminEvent;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.RoleModel;
import org.keycloak.models.UserModel;
import org.keycloak.util.JsonSerialization;
import org.jboss.logging.Logger;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class WebhookEventListenerProvider implements EventListenerProvider {

    private final KeycloakSession session;
    private final Set<EventType> includedEventTypes;

    private static final Logger logger = Logger.getLogger(WebhookEventListenerProvider.class);

    /*
     * The first matching role becomes the primary "role" in the webhook payload. All matching roles are included in "roles".
     *
     * This list does NOT assign roles to users in Keycloak.
     */
    private static final List<String> ROLE_PRECEDENCE = List.of(
            "risk_officer",
            "operations_manager",
            "kyc_checker",
            "support_agent",
            "agent",
            "merchant",
            "customer"
    );

    public WebhookEventListenerProvider(KeycloakSession session, Set<EventType> includedEventTypes) {
        this.session = session;
        this.includedEventTypes = includedEventTypes;
    }

    @Override
    public void onEvent(Event event) {
        // Filter events if specific types are configured
        if (!includedEventTypes.isEmpty() && !includedEventTypes.contains(event.getType()))
            return;

        /*
         * Generate the event ID exactly once.
         *
         * This same UUID is used for:
         *   - outbox_events.id
         *   - payload.event_id
         *
         * Nothing downstream should generate a new event ID.
         */
        UUID eventId = UUID.randomUUID();

        ObjectNode payload = JsonSerialization.createObjectNode();

        /*
         * This value should remain unchanged through:
         * Keycloak -> PostgreSQL -> Debezium -> Kafka -> Consumer.
         */
        payload.put("event_id", eventId.toString());
        payload.put("event_type", "user_event");
        payload.put("timestamp", Instant.ofEpochMilli(event.getTime()).toString());      // represents when Keycloak says the event happened

        ObjectNode data = payload.putObject("data");

        data.put("type", event.getType().toString());
        data.put("realm_id", event.getRealmId());
        data.put("realm_name", event.getRealmName());
        data.put("client_id", event.getClientId());
        data.put("user_id", event.getUserId());
        data.put("session_id", event.getSessionId());
        data.put("ip_address", event.getIpAddress());

        ObjectNode details = data.putObject("details");

        if (event.getDetails() != null) event.getDetails().forEach(details::put);

        /*
         * Collects the recognized application roles found on the current Keycloak user record.
         */
        List<String> roles = new ArrayList<>();

        if (event.getUserId() != null && event.getRealmId() != null) {
            // realm associated with the event.
            RealmModel realm = session.realms().getRealm(event.getRealmId());
            UserModel user = realm == null ? null : session.users().getUserById(realm, event.getUserId());

            if (user != null) {
                // phoneNumber is a custom user attribute, not necessarily part of Keycloak's Event.details map.
                String phoneNumber = user.getFirstAttribute("phoneNumber");
                if (phoneNumber != null && !phoneNumber.isBlank())
                    details.put("phoneNumber", phoneNumber);

                /*
                 * Current profile snapshot. Read from the user record, so the VERIFY_EMAIL and UPDATE_PROFILE
                 * events carry the new values.
                 * A VERIFY_EMAIL event means the email was just verified, so report true even if the flag
                 * has not been flushed yet when the event fires.
                 */
                boolean emailVerified = user.isEmailVerified() || event.getType() == EventType.VERIFY_EMAIL;

                ObjectNode userNode = data.putObject("user");
                userNode.put("first_name", user.getFirstName());
                userNode.put("last_name", user.getLastName());
                userNode.put("email", user.getEmail());
                userNode.put("email_verified", emailVerified);
                userNode.put("phone_number", phoneNumber);

                ObjectNode addressNode = userNode.putObject("address");
                addressNode.put("street", user.getFirstAttribute("street"));
                addressNode.put("locality", user.getFirstAttribute("locality"));
                addressNode.put("region", user.getFirstAttribute("region"));
                addressNode.put("postal_code", user.getFirstAttribute("postal_code"));
                addressNode.put("country", user.getFirstAttribute("country"));

                // Business details exist only on merchants.
                String companyName = user.getFirstAttribute("companyName");
                if (companyName != null && !companyName.isBlank()) {
                    ObjectNode merchantNode = userNode.putObject("merchant");
                    merchantNode.put("company_name", companyName);
                    merchantNode.put("pan_number", user.getFirstAttribute("panNumber"));
                    merchantNode.put("business_type", user.getFirstAttribute("businessType"));
                }

                /*
                 * READ FROM KEYCLOAK:
                 * Looks up each configured application role in the realm and checks whether the user has that role.
                 *
                 * user.hasRole(role) also considers roles inherited through composite roles.
                 *
                 * ADDED TO LOCAL LIST:
                 * Matching role names are added in ROLE_PRECEDENCE order. This does not grant any new Keycloak roles.
                 */
                for (String name : ROLE_PRECEDENCE) {
                    RoleModel role = realm.getRole(name);
                    if (role != null && user.hasRole(role)) roles.add(name);   // includes default/composite roles
                }
            }
        }

        // A self-registered user is a customer by definition, even if the default role isn't resolved yet.
//        if (roles.isEmpty() && event.getType() == EventType.REGISTER) roles.add("customer");

        // No role means no known user (e.g. LOGIN_ERROR for an unknown email) or a service account.
        // Don't invent one and don't emit a message the consumer can't act on.
        /*
         * No role means no known user (e.g. LOGIN_ERROR for an unknown email), a service account, or the
         * REGISTER event Keycloak fires at user creation, before the registration form actions have
         * granted "customer" or "merchant". Don't invent a role: skip it. The form actions fire a second
         * REGISTER once the role and attributes are in place, and that one is delivered.
         */
        if (roles.isEmpty()) {
            logger.debugf("Skipping %s event for user %s: no application role", event.getType(), event.getUserId());
            return;
        }

        /*
         * Includes all recognized roles in ROLE_PRECEDENCE order at event payload.
         */
        ArrayNode roleNode = data.putArray("roles");
        roles.forEach(roleNode::add);

        /*
         * ADDED BY THIS LISTENER: primary role in the webhook payload.
         *
         * Selects the first matching role in ROLE_PRECEDENCE order.
         * It does not change the user's roles in Keycloak.
         */
//        data.put("role", roles.isEmpty() ? null : roles.getFirst());
        data.put("role", roles.getFirst());


        // Don't catch exception, let the exception propagate so it fails Keycloak's own transaction
        saveToOutbox(
                eventId,
                event.getUserId() != null ? event.getUserId() : "SYSTEM",
                event.getType().toString(),
                payload
        );
    }

    @Override
    public void onEvent(AdminEvent event, boolean includeRepresentation) {
    }

    @Override
    public void close() {
    }

    private void saveToOutbox(UUID eventId, String aggregateId, String type, ObjectNode jsonPayload) {
        EntityManager em = session.getProvider(JpaConnectionProvider.class).getEntityManager();

        OutboxEventEntity entity = new OutboxEventEntity(
                eventId,
                "USER",
                aggregateId,
                type,
                jsonPayload.toString(),
                OffsetDateTime.now(ZoneOffset.UTC)           // represents when the outbox insert happened
        );

        em.persist(entity);
    }
}
