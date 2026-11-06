package com.example.keycloak.auth.registration;

import com.example.keycloak.auth.utils.PhoneUtils;
import jakarta.ws.rs.core.MultivaluedMap;
import org.keycloak.authentication.FormAction;
import org.keycloak.authentication.FormContext;
import org.keycloak.authentication.ValidationContext;
import org.keycloak.events.Errors;
import org.keycloak.forms.login.LoginFormsProvider;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.models.utils.FormMessage;

import java.util.List;

public final class CustomerRegistrationFormAction implements FormAction {
    public static final String PROVIDER_ID = "phone-registration";
    public static final String PHONE_ATTRIBUTE = "phoneNumber";
    public static final String CONFIG_PHONE_ATTRIBUTE = "phoneAttribute";
    public static final String CONFIG_DEFAULT_REGION = "defaultRegion";

    @Override
    public void buildPage(FormContext context, LoginFormsProvider form) {
        // Phone field is rendered by register.ftl.
    }

    @Override
    public void validate(ValidationContext context) {
        MultivaluedMap<String, String> formData = context.getHttpRequest().getDecodedFormParameters();

        String rawPhone = formData.getFirst(PHONE_ATTRIBUTE);
        String phoneAttribute = getConfig(context, CONFIG_PHONE_ATTRIBUTE, PHONE_ATTRIBUTE);
        String defaultRegion = getConfig(context, CONFIG_DEFAULT_REGION, "");

        if (rawPhone == null || rawPhone.isBlank()) {
            fail(context, formData, "missingPhone");
            return;
        }

        String normalized = PhoneUtils.normalize(rawPhone, defaultRegion);

        if (normalized == null) {
            fail(context, formData, "invalidPhone");
            return;
        }

        boolean exists = context.getSession()
                .users()
                .searchForUserByUserAttributeStream(context.getRealm(), phoneAttribute, normalized)
                .findAny()
                .isPresent();

        if (exists) {
            fail(context, formData, "phoneAlreadyExists");
            return;
        }

        formData.putSingle(PHONE_ATTRIBUTE, normalized);
        context.success();
    }

    /**
     * Re-renders the registration form with the message attached to the "phone" field,
     * so register.ftl can show it under the input.
     */
    private void fail(ValidationContext context, MultivaluedMap<String, String> formData, String messageKey) {
        context.error(Errors.INVALID_REGISTRATION);
        context.validationError(formData, List.of(new FormMessage(PHONE_ATTRIBUTE, messageKey)));
    }

    @Override
    public void success(FormContext context) {
        UserModel user = context.getUser();
        if (user == null) return;

        MultivaluedMap<String, String> formData = context.getHttpRequest().getDecodedFormParameters();
        String normalizedPhone = formData.getFirst(PHONE_ATTRIBUTE);

        if (normalizedPhone == null || normalizedPhone.isBlank())
            return;

        String phoneAttribute = getConfig(context, CONFIG_PHONE_ATTRIBUTE, PHONE_ATTRIBUTE);
        user.setSingleAttribute(phoneAttribute, normalizedPhone);
    }

    @Override
    public boolean requiresUser() {
        return false;
    }

    @Override
    public boolean configuredFor(KeycloakSession session, RealmModel realm, UserModel user) {
        return true;
    }

    @Override
    public void setRequiredActions(KeycloakSession session, RealmModel realm, UserModel user) {
    }

    private String getConfig(FormContext context, String key, String defaultValue) {
        if (context.getAuthenticatorConfig() == null)
            return defaultValue;

        if (context.getAuthenticatorConfig().getConfig() == null)
            return defaultValue;

        return context.getAuthenticatorConfig().getConfig().getOrDefault(key, defaultValue);
    }

    @Override
    public void close() {
    }
}