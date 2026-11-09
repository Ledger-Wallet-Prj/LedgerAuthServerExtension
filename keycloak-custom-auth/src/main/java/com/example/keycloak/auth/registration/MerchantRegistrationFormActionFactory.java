package com.example.keycloak.auth.registration;

import org.keycloak.Config;
import org.keycloak.authentication.FormAction;
import org.keycloak.authentication.FormActionFactory;
import org.keycloak.models.AuthenticationExecutionModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;
import org.keycloak.provider.ProviderConfigProperty;

import java.util.List;

public final class MerchantRegistrationFormActionFactory implements FormActionFactory {

    private static final AuthenticationExecutionModel.Requirement[] REQUIREMENT_CHOICES = {
            AuthenticationExecutionModel.Requirement.REQUIRED,
            AuthenticationExecutionModel.Requirement.DISABLED
    };

    private static final List<ProviderConfigProperty> CONFIG_PROPERTIES = List.of(
            new ProviderConfigProperty(
                    MerchantRegistrationFormAction.CONFIG_MERCHANT_CLIENT_IDS,
                    "Merchant client IDs",
                    "Comma-separated client IDs. Registrations started from these clients create merchants.",
                    ProviderConfigProperty.STRING_TYPE,
                    "ledger-merchant-client"
            )
    );

    @Override
    public String getId() {
        return MerchantRegistrationFormAction.PROVIDER_ID;
    }

    @Override
    public String getDisplayType() {
        return "Merchant Registration";
    }

    @Override
    public String getReferenceCategory() {
        return "merchant";
    }

    @Override
    public boolean isConfigurable() {
        return true;
    }

    @Override
    public boolean isUserSetupAllowed() {
        return false;
    }

    @Override
    public AuthenticationExecutionModel.Requirement[] getRequirementChoices() {
        return REQUIREMENT_CHOICES;
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return CONFIG_PROPERTIES;
    }

    @Override
    public String getHelpText() {
        return "For merchant clients: validates company name, PAN and business type, stores them, and grants the merchant role.";
    }

    @Override
    public FormAction create(KeycloakSession session) {
        return new MerchantRegistrationFormAction();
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
