package com.example.keycloak.emailchange;

import org.keycloak.models.KeycloakSession;
import org.keycloak.services.resource.RealmResourceProvider;

public class EmailChangeResourceProvider implements RealmResourceProvider {
    private final KeycloakSession session;

    public EmailChangeResourceProvider(KeycloakSession session) {
        this.session = session;
    }

    @Override
    public Object getResource() {
        return new EmailChangeResource(session);  // Return the actual JAX-RS resource
    }

    @Override
    public void close() {
    }
}