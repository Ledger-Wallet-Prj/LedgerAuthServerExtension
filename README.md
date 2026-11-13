# Keycloak Extensions

A collection of custom Keycloak extensions that provide additional authentication, registration, account-management, and event-integration capabilities.

The extensions are designed to work with Keycloak and can be deployed independently, except where one extension explicitly depends on another.

## Extensions

| Extension                                                    | Description                                                                                     |
|--------------------------------------------------------------|-------------------------------------------------------------------------------------------------|
| [keycloak-custom-auth](keycloak-custom-auth/README.md)       | Custom login, customer and merchant registration, phone validation, and email OTP verification. |
| [keycloak-email-change](keycloak-email-change/README.md)     | Secure email changes using password re-authentication and OTP verification.                     |
| [keycloak-event-listener](keycloak-event-listener/README.md) | Keycloak event listener that creates outbox records for application events.                     |

## Prerequisites

- Java JDK compatible with Keycloak version
- Apache Maven
- Keycloak server
- Access to the Keycloak installation's `providers` directory
- A configured database for Keycloak

**Important:** Use the same Keycloak version when compiling the extensions as the version used by your Keycloak server. Check each extension's `pom.xml` before building.

## Repository Structure

```text
.
├── README.md
├── SETUP.md
├── keycloak-custom-auth/
│   ├── pom.xml
│   └── README.md
├── keycloak-email-change/
│   ├── pom.xml
│   └── README.md
└── keycloak-event-listener/
    ├── pom.xml
    └── README.md
```

Each extension directory contains its own source code, Maven configuration, and documentation.

## Build Extensions

Build each extension independently of the repository root:

```bash
mvn -f keycloak-custom-auth/pom.xml clean package
mvn -f keycloak-email-change/pom.xml clean package
mvn -f keycloak-event-listener/pom.xml clean package
```

The generated JAR files are located in each module's `target/` directory.

For extension-specific build and deployment instructions, see the corresponding extension README.

## Deployment

Copy the required extension JAR files into the Keycloak providers directory.

For a standard Keycloak installation:

```bash
cp keycloak-custom-auth/target/*.jar /opt/keycloak/providers/
cp keycloak-email-change/target/*.jar /opt/keycloak/providers/
cp keycloak-event-listener/target/*.jar /opt/keycloak/providers/
```

Only deploy the extensions you need. Some extensions depend on shared themes or templates; check their individual documentation before deploying them separately.

After copying the JAR files, rebuild Keycloak:

```bash
/opt/keycloak/bin/kc.sh build
```

Start Keycloak:

```bash
/opt/keycloak/bin/kc.sh start --optimized
```

For development:

```bash
/opt/keycloak/bin/kc.sh start-dev
```

## Docker Deployment

For container-based deployments, copy the required provider JAR files into the Keycloak providers directory before running the Keycloak build command.

Example:

```dockerfile
COPY providers/ /opt/keycloak/providers/

RUN /opt/keycloak/bin/kc.sh build
```

## Configuration

Provider installation alone may not activate every extension.

Depending on the extension, additional configuration may be required in the Keycloak Admin Console, including:

- Authentication flows
- Required actions
- Realm settings
- User profile attributes
- Login and email themes
- Event listener configuration

Refer to the relevant extension README for exact configuration instructions.

## Documentation

- [Custom Authentication and Registration](keycloak-custom-auth/README.md)
- [Email Change with OTP Verification](keycloak-email-change/README.md)
- [Event Listener and Outbox Integration](keycloak-event-listener/README.md)
- [Additional Setup Guide](SETUP.md)

## General Notes

- Keep provider JAR versions aligned with the Keycloak server version.
- Back up the Keycloak database before deploying changes in production.
- Test extensions in a development environment before production deployment.
- Review each extension's security and configuration requirements before enabling it.
