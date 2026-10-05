package com.example.keycloak.auth.login;

import org.keycloak.Config;
import org.keycloak.authentication.Authenticator;
import org.keycloak.authentication.AuthenticatorFactory;
import org.keycloak.models.AuthenticationExecutionModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;
import org.keycloak.provider.ProviderConfigProperty;

import java.util.List;

public final class PhoneUsernamePasswordAuthenticatorFactory implements AuthenticatorFactory {

    public static final String PROVIDER_ID = PhoneUsernamePasswordAuthenticator.PROVIDER_ID;

    private static final AuthenticationExecutionModel.Requirement[] REQUIREMENT_CHOICES = {
            AuthenticationExecutionModel.Requirement.REQUIRED,
            AuthenticationExecutionModel.Requirement.ALTERNATIVE,
            AuthenticationExecutionModel.Requirement.DISABLED
    };

    private static final List<ProviderConfigProperty> CONFIG_PROPERTIES = List.of(
            new ProviderConfigProperty(
                    PhoneUsernamePasswordAuthenticator.CONFIG_PHONE_ATTRIBUTE,
                    "Phone attribute",
                    "User attribute containing the normalized E.164 phone number.",
                    ProviderConfigProperty.STRING_TYPE,
                    PhoneUsernamePasswordAuthenticator.PHONE_ATTRIBUTE
            ),
            new ProviderConfigProperty(
                    PhoneUsernamePasswordAuthenticator.CONFIG_DEFAULT_REGION,
                    "Default phone region",
                    "ISO 3166-1 alpha-2 region used when a user enters a national number without '+'. Example: NP, IN, US.",
                    ProviderConfigProperty.STRING_TYPE,
                    ""
            )
    );

    @Override
    public String getId() {
        return PROVIDER_ID;
    }

    @Override
    public String getDisplayType() {
        return "Phone / Email Password Form";
    }

    @Override
    public String getReferenceCategory() {
        return "password";
    }

    @Override
    public boolean isConfigurable() {
        return true;
    }

    @Override
    public AuthenticationExecutionModel.Requirement[] getRequirementChoices() {
        return REQUIREMENT_CHOICES;
    }

    @Override
    public boolean isUserSetupAllowed() {
        return false;
    }

    @Override
    public String getHelpText() {
        return "Authenticates using email OR phone number and password. Username is not accepted.";
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return CONFIG_PROPERTIES;
    }

    @Override
    public Authenticator create(KeycloakSession session) {
        return new PhoneUsernamePasswordAuthenticator(session);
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
}