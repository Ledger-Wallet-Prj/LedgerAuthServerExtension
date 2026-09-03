# Project Name

A brief description of what this project does and who it is for.

## Features

- Feature 1
- Feature 2

## Getting Started

### Prerequisites

List any software needed before installation:
- Example: `git`, `docker`

### Installation

```bash
mkdir -p src/main/resources/META-INF/services

# Create the service file so Keycloak discovers the provider
echo "com.example.webhook.WebhookEventListenerProviderFactory" > \
  src/main/resources/META-INF/services/org.keycloak.events.EventListenerProviderFactory

# build package
mvn clean package

# Copy the JAR to Keycloak's providers directory
cp target/keycloak-webhook-listener-1.0.0.jar /opt/keycloak/providers/

# Rebuild Keycloak
/opt/keycloak/bin/kc.sh build
```