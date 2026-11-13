# keycloak-event-listener

A custom Keycloak event listener extension that captures user events and persists them as outbox records for downstream application integration.

It is intended for systems that need to synchronize Keycloak user activity with external services or application databases.

## Features

- Keycloak event listener SPI integration.
- Configurable event-type filtering.
- User profile snapshot in event payloads.
- Realm-role and primary-role information.
- Merchant profile information when available.
- UUID-based event identification.
- Outbox persistence using Keycloak's JPA provider.
- Skips events for users without a recognized application role.

## Prerequisites

- Java JDK compatible with the Keycloak version.
- Apache Maven.
- Keycloak server.
- Configured Keycloak database.
- Outbox database table/schema configured for the entity.

## Build and Deploy

```bash
mvn clean package

cp target/keycloak-webhook-listener-1.0.0.jar /opt/keycloak/providers/

/opt/keycloak/bin/kc.sh build
/opt/keycloak/bin/kc.sh start --optimized
```

Ensure the JAR filename matches the artifact version configured in `pom.xml`.

## Provider Registration

The service loader file must be included in the JAR:

```text
src/main/resources/META-INF/services/
└── org.keycloak.events.EventListenerProviderFactory
```

Its contents:

```text
com.example.webhook.WebhookEventListenerProviderFactory
```

Use the actual fully qualified class name from the project if it differs.

Maven packages this service registration file into the JAR, allowing Keycloak to discover the event listener provider.

## Realm Configuration

1. Open the Keycloak Admin Console.
2. Select the target realm.
3. Open **Realm settings → Events → Event listeners**.
4. Add:

```text
outbox-event-listener
```

5. Save the configuration.

## Event Filtering

The listener supports an optional comma-separated `eventTypes` configuration.

Example:

```text
REGISTER,UPDATE_PROFILE,UPDATE_EMAIL
```

When no event types are configured, the listener considers all event types and applies its role-filtering logic.

Only events associated with users having recognized application roles are persisted.

## Supported Application Roles

The listener recognizes the following roles:

- `risk_officer`
- `operations_manager`
- `kyc_checker`
- `support_agent`
- `agent`
- `merchant`
- `customer`

The primary role is selected using the precedence listed above.

The event listener does not assign roles. It only reads the roles already assigned to the user.

## Event Payload

The payload includes:

| Field            | Description                                    |
|------------------|------------------------------------------------|
| `event_id`       | Unique UUID identifying the event.             |
| `event_type`     | Keycloak user event type.                      |
| `timestamp`      | Event timestamp.                               |
| User metadata    | User identity and event details.               |
| User profile     | Snapshot of user profile attributes.           |
| Address          | User address information, when available.      |
| Merchant profile | Merchant attributes when `companyName` exists. |
| Roles            | User's assigned application roles.             |
| Primary role     | Highest-priority recognized application role.  |

The same UUID is used in the event payload and its corresponding outbox record.

## Outbox Persistence

The listener uses Keycloak's JPA provider to persist event records.

The outbox entity stores:

- Event UUID.
- Aggregate type.
- Aggregate ID.
- Event type.
- JSON payload.
- UTC insertion timestamp.

The aggregate type is `USER`. The aggregate ID is the user ID, or `SYSTEM` when no user ID is available.

**Database setup:** Ensure the outbox table and required schema migration are configured before enabling the listener. The entity implementation and database migration must match the deployed Keycloak version and database.

## Registration Event Handling

Keycloak's built-in registration event may occur before custom registration form actions assign the user's application role and profile attributes.

For this reason, the registration extension can emit a second `REGISTER` event after the profile and role have been populated.

The listener can then capture the completed user information.

## Test

1. Deploy the provider JAR.
2. Run `kc.sh build`.
3. Enable `outbox-event-listener` in the target realm.
4. Register a user with a recognized application role.
5. Check the outbox table for the generated event.
6. Verify that the event payload contains the expected user profile and role information.
7. Test an event type excluded by the configured `eventTypes` filter.
8. Register a user without a recognized application role and verify that the event is skipped.

### Kafdrop
```bash
podman run -d --rm \                                                                                                                                                                                       
  --name kafdrop \                                                                                                                                                                                     
  --network authserver_auth-network \                                                                                                                                                                  
  -p 9000:9000 \                                                                                                                                                                                       
  -e KAFKA_BROKERCONNECT=kafka:9092 \                                                                                                                                                                  
  -e JVM_OPTS="-Xms32M -Xmx128M" \                                                                                                                                                                     
  -e SERVER_SERVLET_CONTEXTPATH="/" \                                                                                                                                                                  
  docker.io/obsidiandynamics/kafdrop:4.0.2   
 
podman logs -f kafdrop

podman stop kafdrop
```

## Notes

- The extension persists outbox events; it does not itself publish webhooks or deliver messages to external systems.
- A downstream consumer or CDC integration is needed to process outbox records.
- Configure database migrations and retention/cleanup policies for production use.
- Test event filtering and role precedence against your realm's actual role configuration.