package com.example.keycloak.auth.utils;

import org.keycloak.authentication.FormContext;
import org.keycloak.events.Details;
import org.keycloak.events.EventType;
import org.keycloak.models.AuthenticatorConfigModel;
import org.keycloak.models.ClientModel;
import org.keycloak.models.RoleModel;
import org.keycloak.models.UserModel;

import java.util.Arrays;

/**
 * Shared by the customer and merchant registration form actions: decides from the OIDC client
 * which kind of user is registering, grants that kind's realm role, and announces the result.
 */
public final class RegistrationRoleSupport {

    private RegistrationRoleSupport() {
    }

    /**
     * True when the client that started this registration is listed (comma-separated client IDs)
     * under {@code configKey} in the execution's config.
     */
    public static boolean isClientListed(FormContext context, String configKey) {
        ClientModel client = context.getAuthenticationSession().getClient();
        AuthenticatorConfigModel config = context.getAuthenticatorConfig();

        if (client == null || config == null || config.getConfig() == null)
            return false;

        String configured = config.getConfig().getOrDefault(configKey, "");

        return Arrays.stream(configured.split(","))
                .map(String::trim)
                .anyMatch(id -> !id.isEmpty() && id.equals(client.getClientId()));
    }

    /**
     * Grants the realm role, then fires REGISTER.
     * <p>
     * Keycloak's own REGISTER fires when the user is created, before any form action's success()
     * runs, so at that moment the user has no application role and no custom attributes. The webhook
     * listener skips events for users without an application role, so only this second REGISTER
     * (role and attributes in place) reaches the consumer.
     */
    public static void grantRoleAndAnnounce(FormContext context, UserModel user, String roleName) {
        RoleModel role = context.getRealm().getRole(roleName);

        // Fail closed: roll the registration back instead of creating a user without the role.
        if (role == null)
            throw new IllegalStateException("Realm role '" + roleName + "' does not exist");

        user.grantRole(role);

        context.newEvent()
                .event(EventType.REGISTER)
                .client(context.getAuthenticationSession().getClient())
                .user(user)
                .detail(Details.REGISTER_METHOD, "form")
                .detail(Details.EMAIL, user.getEmail())
                .success();
    }
}
