package com.example.keycloak.auth.otp;

import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.Authenticator;
import org.keycloak.forms.login.LoginFormsProvider;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;

public class EmailOtpAuthenticator implements Authenticator {

    @Override
    public void authenticate(AuthenticationFlowContext context) {
        UserModel user = context.getUser();
        if (user == null || user.getEmail() == null) {
            context.failureChallenge(
                    org.keycloak.authentication.AuthenticationFlowError.INVALID_USER,
                    context.form().setError("missingEmail").createErrorPage(Response.Status.BAD_REQUEST));
            return;
        }

        // On first entry, always send a fresh code.
        if (!OtpEmailSender.generateAndSend(context.getSession(), user)) {
            context.failureChallenge(
                    org.keycloak.authentication.AuthenticationFlowError.INTERNAL_ERROR,
                    context.form().setError("emailSendError").createErrorPage(Response.Status.INTERNAL_SERVER_ERROR));
            return;
        }

        renderOtpForm(context, null);
    }

    @Override
    public void action(AuthenticationFlowContext context) {
        MultivaluedMap<String, String> formData = context.getHttpRequest().getDecodedFormParameters();
        UserModel user = context.getUser();

        // --- Resend ---
        if (formData.containsKey("resend")) {
            if (!OtpEmailSender.canResend(user)) {
                renderOtpForm(context, "resendTooSoon");
                return;
            }

            if (OtpEmailSender.generateAndSend(context.getSession(), user)) {
                renderOtpForm(context, "otpResentSuccess");
            } else {
                renderOtpForm(context, "emailSendError");
            }

            return;
        }

        // --- Validate ---
        String submitted = formData.getFirst("otp");

        if (OtpEmailSender.validate(user, submitted)) {
            user.setEmailVerified(true);
            context.success();
        } else {
            renderOtpForm(context, "invalidOtp");
        }
    }

    private void renderOtpForm(AuthenticationFlowContext context, String errorKey) {
        LoginFormsProvider form = context.form().setAttribute("email", context.getUser().getEmail());

        if (errorKey != null) form.setError(errorKey);
        
        context.challenge(form.createForm("login-email-otp.ftl"));
    }

    @Override
    public boolean requiresUser() {
        return true;
    }

    @Override
    public boolean configuredFor(KeycloakSession s, RealmModel r, UserModel u) {
        return true;
    }

    @Override
    public void setRequiredActions(KeycloakSession s, RealmModel r, UserModel u) {
    }

    @Override
    public void close() {
    }
}