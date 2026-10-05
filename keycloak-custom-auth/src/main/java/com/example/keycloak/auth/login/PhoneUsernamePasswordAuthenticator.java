package com.example.keycloak.auth.login;

import com.example.keycloak.auth.utils.PhoneUtils;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.AuthenticationFlowError;
import org.keycloak.authentication.AuthenticationFlowException;
import org.keycloak.authentication.Authenticator;
import org.keycloak.events.Details;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserCredentialModel;
import org.keycloak.models.UserModel;

import java.util.regex.Pattern;

public final class PhoneUsernamePasswordAuthenticator implements Authenticator {

    public static final String PROVIDER_ID = "phone-email-password";
    public static final String PHONE_ATTRIBUTE = "phoneNumber";
    public static final String CONFIG_PHONE_ATTRIBUTE = "phoneAttribute";
    public static final String CONFIG_DEFAULT_REGION = "defaultRegion";
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final KeycloakSession session;

    public PhoneUsernamePasswordAuthenticator(KeycloakSession session) {
        this.session = session;
    }

    @Override
    public void authenticate(AuthenticationFlowContext context) {
        context.challenge(context.form().createLoginUsernamePassword());
    }

    @Override
    public void action(AuthenticationFlowContext context) {
        /*
         * A failed attempt leaves the account it looked up attached to the login session.
         * Without this, trying a different account next makes Keycloak throw USER_CONFLICT
         * and show its generic error page instead of the login form.
         */
        context.clearUser();

        MultivaluedMap<String, String> formData = context.getHttpRequest().getDecodedFormParameters();

        String identifier = formData.getFirst("username");
        String password = formData.getFirst("password");

        if (identifier == null || identifier.isBlank() || password == null || password.isBlank()) {
            challengeInvalidCredentials(context, formData);
            return;
        }

        UserModel user = findUser(context.getRealm(), identifier, context);

        if (user == null) {
            challengeInvalidCredentials(context, formData);
            return;
        }

        try {
            context.setUser(user);
        } catch (AuthenticationFlowException e) {
            /*
             * Disabled or locked-out account. Keycloak would show its error page here.
             * Show the same generic message instead, and do not check the password.
             */
            challengeInvalidCredentials(context, formData);
            return;
        }

        if (!user.credentialManager().isValid(UserCredentialModel.password(password))) {
            challengeInvalidCredentials(context, formData);
            return;
        }

        rememberMe(context, formData);
        context.success();
    }

    /**
     * Honors the "Remember me" checkbox, like Keycloak's built-in username/password form.
     */
    private void rememberMe(AuthenticationFlowContext context, MultivaluedMap<String, String> formData) {
        boolean remember = context.getRealm().isRememberMe() && "on".equalsIgnoreCase(formData.getFirst("rememberMe"));
        if (remember) {
            context.getAuthenticationSession().setAuthNote(Details.REMEMBER_ME, "true");
            context.getEvent().detail(Details.REMEMBER_ME, "true");
        } else {
            context.getAuthenticationSession().removeAuthNote(Details.REMEMBER_ME);
        }
    }

    /**
     * Finds a user by email or phone number. Username is intentionally not supported.
     */
    private UserModel findUser(RealmModel realm, String identifier, AuthenticationFlowContext context) {
        String value = identifier.trim();

        if (looksLikeEmail(value)) {
            UserModel user = session.users().getUserByEmail(realm, value);
            if (user != null) return user;
        }

        String phoneAttribute = getConfig(context, CONFIG_PHONE_ATTRIBUTE, PHONE_ATTRIBUTE);
        String defaultRegion = getConfig(context, CONFIG_DEFAULT_REGION, "");
        String normalizedPhone = PhoneUtils.normalize(value, defaultRegion);

        if (normalizedPhone == null) return null;

        return session.users().searchForUserByUserAttributeStream(realm, phoneAttribute, normalizedPhone)
                .findFirst()
                .orElse(null);
    }

    private String getConfig(AuthenticationFlowContext context, String key, String defaultValue) {
        if (context.getAuthenticatorConfig() == null || context.getAuthenticatorConfig().getConfig() == null)
            return defaultValue;
        return context.getAuthenticatorConfig().getConfig().getOrDefault(key, defaultValue);
    }

    private boolean looksLikeEmail(String value) {
        return EMAIL_PATTERN.matcher(value).matches();
    }

    private void challengeInvalidCredentials(AuthenticationFlowContext context, MultivaluedMap<String, String> formData) {
        Response response = context.form().setFormData(formData).setError("invalidUserMessage").createLoginUsernamePassword();
        context.failureChallenge(AuthenticationFlowError.INVALID_CREDENTIALS, response);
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

    @Override
    public void close() {
    }
}