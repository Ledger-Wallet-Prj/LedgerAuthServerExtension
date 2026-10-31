# Keycloak Extensions

A unified repository containing custom Keycloak authentication and event listener extensions.

## Projects

### Custom Authentication

Location: `keycloak-custom-auth/`

Includes phone-number authentication, registration form actions, and a custom login theme.

### Event Listener

Location: `keycloak-event-listener/`

Includes the Keycloak event listener, outbox event handling, and webhook event payload support.

## Build

Build each extension independently.

Custom authentication:

```bash
mvn -f keycloak-custom-auth/pom.xml clean package
mvn -f keycloak-event-listener/pom.xml clean package
mvn -f keycloak-email-change/pom.xml clean package 

cp keycloak-custom-auth/target/keycloak-custom-auth-1.0.0.jar   ../AuthServer/keycloak/providers/
cp keycloak-event-listener/target/keycloak-webhook-listener-1.0.0.jar ../AuthServer/keycloak/providers/
cp keycloak-email-change/target/keycloak-email-change-1.0.0.jar ../../AuthServer/keycloak/providers/
```
