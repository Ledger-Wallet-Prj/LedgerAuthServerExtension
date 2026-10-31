package com.example.keycloak.emailchange;

import org.keycloak.Config;
import org.keycloak.authentication.RequiredActionFactory;
import org.keycloak.authentication.RequiredActionProvider;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;

public class VerifyEmailChangeActionFactory implements RequiredActionFactory {

    @Override
    public String getDisplayText() {
        return "Verify Email Change";
    }

    @Override
    public RequiredActionProvider create(KeycloakSession session) {
        return new VerifyEmailChangeAction();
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
        return VerifyEmailChangeAction.PROVIDER_ID;
    }
}