package com.example.keycloak.auth.otp;

import org.keycloak.Config;
import org.keycloak.authentication.RequiredActionFactory;
import org.keycloak.authentication.RequiredActionProvider;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;

public class UnverifiedEmailBlockerFactory implements RequiredActionFactory {
    @Override
    public String getDisplayText() {
        return "Unverified Email Blocker";
    }

    @Override
    public RequiredActionProvider create(KeycloakSession session) {
        return new UnverifiedEmailBlocker();
    }

    @Override
    public void init(Config.Scope config) {

    }

    @Override
    public void postInit(KeycloakSessionFactory factory) {

    }

    @Override
    public void close() {

    }

    @Override
    public String getId() {
        return UnverifiedEmailBlocker.PROVIDER_ID;
    }
}
