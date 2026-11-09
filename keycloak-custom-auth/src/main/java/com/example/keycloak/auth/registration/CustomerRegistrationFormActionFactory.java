package com.example.keycloak.auth.registration;

import org.keycloak.Config;
import org.keycloak.authentication.FormAction;
import org.keycloak.authentication.FormActionFactory;
import org.keycloak.models.AuthenticationExecutionModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;
import org.keycloak.provider.ProviderConfigProperty;

import java.util.List;

public final class CustomerRegistrationFormActionFactory implements FormActionFactory {

    private static final AuthenticationExecutionModel.Requirement[] REQUIREMENT_CHOICES = {
            AuthenticationExecutionModel.Requirement.REQUIRED,
            AuthenticationExecutionModel.Requirement.ALTERNATIVE,
            AuthenticationExecutionModel.Requirement.DISABLED
    };

    private static final List<ProviderConfigProperty> CONFIG_PROPERTIES = List.of(
            new ProviderConfigProperty(
                    CustomerRegistrationFormAction.CONFIG_PHONE_ATTRIBUTE,
                    "Phone attribute",
                    "User attribute that stores the normalized E.164 phone number.",
                    ProviderConfigProperty.STRING_TYPE,
                    CustomerRegistrationFormAction.PHONE_ATTRIBUTE
            ),
            new ProviderConfigProperty(
                    CustomerRegistrationFormAction.CONFIG_DEFAULT_REGION,
                    "Default phone region",
                    "ISO 3166-1 alpha-2 region used when a national phone number is entered without '+'. Example: NP, IN, US.",
                    ProviderConfigProperty.STRING_TYPE,
                    ""
            ),
            new ProviderConfigProperty(
                    CustomerRegistrationFormAction.CONFIG_CUSTOMER_CLIENT_IDS,
                    "Customer client IDs",
                    "Comma-separated client IDs. Registrations started from these clients are granted the customer role.",
                    ProviderConfigProperty.STRING_TYPE,
                    "ledger-customer-client"
            )
    );

    @Override
    public String getId() {
        return CustomerRegistrationFormAction.PROVIDER_ID;
    }

    @Override
    public String getDisplayType() {
        return "Customer Registration";
    }

    @Override
    public String getReferenceCategory() {
        return "customer";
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
        return "For customer clients: validates and normalizes the registration phone number to E.164, enforces uniqueness, and grants the customer role for customer clients.";
    }

    @Override
    public FormAction create(KeycloakSession session) {
        return new CustomerRegistrationFormAction();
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