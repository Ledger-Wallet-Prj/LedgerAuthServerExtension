package com.example.webhook;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.commons.codec.digest.HmacUtils;
import org.keycloak.events.Event;
import org.keycloak.events.EventListenerProvider;
import org.keycloak.events.EventType;
import org.keycloak.events.admin.AdminEvent;
import org.jboss.logging.Logger;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.concurrent.CompletableFuture;


/**
 * Keycloak event listener that forwards user and administrative events to an external HTTP webhook.
 *
 * <p>The provider performs the following operations:</p>
 *
 * <ol>
 *     <li>Receives an event from Keycloak.</li>
 *     <li>Optionally filters user events by {@code EventType}.</li>
 *     <li>Converts the event into a JSON payload.</li>
 *     <li>Optionally signs the payload using HMAC-SHA256.</li>
 *     <li>Sends the payload asynchronously to the configured webhook.</li>
 *     <li>Retries failed requests using exponential backoff.</li>
 * </ol>
 *
 * <p>User events and administrative events are handled separately:</p>
 *
 * <ul>
 *     <li>{@link #onEvent(Event)} handles user events.</li>
 *     <li>{@link #onEvent(AdminEvent, boolean)} handles admin events.</li>
 * </ul>
 */
public class WebhookEventListenerProvider implements EventListenerProvider {

    private static final Logger log = Logger.getLogger(WebhookEventListenerProvider.class);
    private static final ObjectMapper mapper = new ObjectMapper();

    /** HTTP client used to communicate with the webhook endpoint. */
    private final HttpClient httpClient;

    /** Destination URL for webhook requests. */
    private final String webhookUrl;

    /** Secret used to generate HMAC-SHA256 signatures. */
    private final String webhookSecret;

    /**
     * User event types that should be forwarded.
     *
     * <p>An empty set means that all user event types are accepted.</p>
     */
    private final Set<EventType> includedEventTypes;

    /** Maximum number of retries after a failed webhook request. */
    private final int maxRetries;

    public WebhookEventListenerProvider(String webhookUrl, String webhookSecret, Set<EventType> includedEventTypes, int maxRetries) {
        this.webhookUrl = webhookUrl;
        this.webhookSecret = webhookSecret;
        this.includedEventTypes = includedEventTypes;
        this.maxRetries = maxRetries;

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @Override
    public void onEvent(Event event) {
        // Filter events if specific types are configured
        if (!includedEventTypes.isEmpty() && !includedEventTypes.contains(event.getType())) {
            return;
        }

        try {
            ObjectNode payload = mapper.createObjectNode();

            payload.put("event_type", "user_event");
            payload.put("type", event.getType().toString());
            payload.put("realm_id", event.getRealmId());
            payload.put("realm_name", event.getRealmName());
            payload.put("client_id", event.getClientId());
            payload.put("user_id", event.getUserId());
            payload.put("session_id", event.getSessionId());
            payload.put("ip_address", event.getIpAddress());
            payload.put("timestamp", Instant.ofEpochMilli(event.getTime()).toString());

            if (event.getDetails() != null) {
                ObjectNode details = mapper.createObjectNode();
                event.getDetails().forEach(details::put);
                payload.set("details", details);
            }

            sendWebhookAsync(payload.toString());
        } catch (Exception e) {
            log.error("Failed to process user event for webhook", e);
        }
    }

    @Override
    public void onEvent(AdminEvent event, boolean includeRepresentation) {
        try {
            ObjectNode payload = mapper.createObjectNode();

            payload.put("event_type", "admin_event");
            payload.put("operation_type", event.getOperationType().toString());
            payload.put("realm_id", event.getRealmId());
            payload.put("realm_name", event.getRealmName());
            payload.put("resource_type", event.getResourceType().toString());
            payload.put("resource_path", event.getResourcePath());
            payload.put("timestamp", Instant.ofEpochMilli(event.getTime()).toString());

            if (event.getAuthDetails() != null) {
                ObjectNode authDetails = mapper.createObjectNode();
                authDetails.put("client_id", event.getAuthDetails().getClientId());
                authDetails.put("user_id", event.getAuthDetails().getUserId());
                authDetails.put("ip_address", event.getAuthDetails().getIpAddress());
                payload.set("auth_details", authDetails);
            }

            if (includeRepresentation && event.getRepresentation() != null) {
                payload.put("representation", event.getRepresentation());
            }

            sendWebhookAsync(payload.toString());
        } catch (Exception e) {
            log.error("Failed to process admin event for webhook", e);
        }
    }

    private void sendWebhookAsync(String payload) {
        CompletableFuture.runAsync(() -> sendWithRetry(payload, 0));
    }

    private void sendWithRetry(String payload, int attempt) {
        try {
            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                    .uri(URI.create(webhookUrl))
                    .header("Content-Type", "application/json")
                    .header("User-Agent", "Keycloak-Webhook/1.0")
                    .timeout(Duration.ofSeconds(10))
                    .POST(HttpRequest.BodyPublishers.ofString(payload));

            // Add HMAC signature for verification
            if (webhookSecret != null && !webhookSecret.isEmpty()) {
                String signature = new HmacUtils("HmacSHA256", webhookSecret).hmacHex(payload);
                requestBuilder.setHeader("X-Webhook-Signature", "sha256=" + signature);
            }

            HttpResponse<String> response = httpClient.send(
                    requestBuilder.build(),
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                log.debugf("Webhook delivered successfully (status %d)", response.statusCode());
            } else if (response.statusCode() >= 500 && attempt < maxRetries) {
                // Retry on server errors with exponential backoff
                long delay = (long) Math.pow(2, attempt) * 1000;
                log.warnf("Webhook returned %d, retrying in %dms (attempt %d/%d)",
                        response.statusCode(), delay, attempt + 1, maxRetries);
                Thread.sleep(delay);
                sendWithRetry(payload, attempt + 1);
            } else {
                log.errorf("Webhook delivery failed with status %d: %s",
                        response.statusCode(), response.body());
            }
        } catch (Exception e) {
            if (attempt < maxRetries) {
                long delay = (long) Math.pow(2, attempt) * 1000;
                log.warnf("Webhook request failed, retrying in %dms: %s",
                        delay, e.getMessage());
                try {
                    Thread.sleep(delay);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return;
                }
                sendWithRetry(payload, attempt + 1);
            } else {
                log.errorf("Webhook delivery failed after %d attempts: %s",
                        maxRetries, e.getMessage());
            }
        }
    }

    @Override
    public void close() {
        // No resources to clean up
    }
}