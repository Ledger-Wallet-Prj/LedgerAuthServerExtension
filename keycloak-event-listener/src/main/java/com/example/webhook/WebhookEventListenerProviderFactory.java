package com.example.webhook;

import org.keycloak.Config;
import org.keycloak.events.EventListenerProvider;
import org.keycloak.events.EventListenerProviderFactory;
import org.keycloak.events.EventType;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;

import java.util.HashSet;
import java.util.Set;

/**
 * Factory responsible for creating {@link WebhookEventListenerProvider}
 * instances and loading their configuration from Keycloak.
 *
 * <p>This factory is registered with Keycloak using the provider ID
 * {@code webhook}. The configuration controls:</p>
 *
 * <ul>
 *     <li>The destination webhook URL</li>
 *     <li>The secret used to generate HMAC signatures</li>
 *     <li>The user event types that should be forwarded</li>
 *     <li>The maximum number of webhook retries</li>
 * </ul>
 *
 * <p>Example configuration:</p>
 *
 * <pre>
 * url=<a href="https://example.com/keycloak/webhook">...</a>
 * secret=my-webhook-secret
 * eventTypes=LOGIN,LOGOUT,REGISTER
 * maxRetries=3
 * </pre>
 */
public class WebhookEventListenerProviderFactory implements EventListenerProviderFactory {

    private String webhookUrl;
    private String webhookSecret;
    private Set<EventType> includedEventTypes;
    private int maxRetries;

    @Override
    public String getId() {
        return "webhook";
    }

    @Override
    public void init(Config.Scope config) {
        this.webhookUrl = config.get("url", "http://localhost:3000/webhook");
        this.webhookSecret = config.get("secret", "");
        this.maxRetries = config.getInt("maxRetries", 3);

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
    public void postInit(KeycloakSessionFactory factory) {
        // No post-initialization needed
    }

    @Override
    public EventListenerProvider create(KeycloakSession session) {
        return new WebhookEventListenerProvider(webhookUrl, webhookSecret, includedEventTypes, maxRetries);
    }

    @Override
    public void close() {
        // No resources to clean up
    }
}