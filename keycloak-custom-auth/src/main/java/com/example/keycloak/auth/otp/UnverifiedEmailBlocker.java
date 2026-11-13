package com.example.keycloak.auth.otp;

import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;
import org.keycloak.authentication.RequiredActionContext;
import org.keycloak.authentication.RequiredActionProvider;
import org.keycloak.events.Details;
import org.keycloak.events.EventBuilder;
import org.keycloak.events.EventType;
import org.keycloak.forms.login.LoginFormsProvider;
import org.keycloak.models.UserModel;


public class UnverifiedEmailBlocker implements RequiredActionProvider {

    public static final String PROVIDER_ID = "unverified-email-block";

    @Override
    public void evaluateTriggers(RequiredActionContext context) {
        UserModel user = context.getUser();

        if (!user.isEmailVerified()) {
            // Clear any leftover state from an abandoned registration or previous attempt
            // so the challenge starts clean and actually sends an email.
            OtpEmailSender.clearStaleState(user);

            user.addRequiredAction(PROVIDER_ID);
        }
    }

    @Override
    public void requiredActionChallenge(RequiredActionContext context) {
        UserModel user = context.getUser();

        // Send exactly once per pending required-action session.
        // CHALLENGE_SHOWN_ATTR is cleared on successful validation or on evaluateTriggers().
        if (user.getFirstAttribute(OtpEmailSender.CHALLENGE_SHOWN_ATTR) == null) {
            if (!OtpEmailSender.generateAndSend(context.getSession(), user)) {
                context.challenge(context.form()
                        .setError("emailSendError")
                        .createErrorPage(Response.Status.INTERNAL_SERVER_ERROR));
                return;
            }
            user.setSingleAttribute(OtpEmailSender.CHALLENGE_SHOWN_ATTR, "true");
        }

        renderChallenge(context, null);
    }

    @Override
    public void processAction(RequiredActionContext context) {
        MultivaluedMap<String, String> formData = context.getHttpRequest().getDecodedFormParameters();
        UserModel user = context.getUser();

        // --- Resend button ---
        if (formData.containsKey("resend")) {
            if (!OtpEmailSender.canResend(user)) {
                renderChallenge(context, "resendTooSoon");
                return;
            }

            if (OtpEmailSender.generateAndSend(context.getSession(), user)) {
                renderChallenge(context, "otpResentSuccess");
            } else {
                renderChallenge(context, "emailSendError");
            }

            return;
        }

        // --- OTP submission ---
        String submitted = formData.getFirst("otp");

        if (OtpEmailSender.validate(user, submitted)) {
            user.setEmailVerified(true);

            new EventBuilder(context.getSession().getContext().getRealm(), context.getSession())
                    .event(EventType.VERIFY_EMAIL)
                    .user(user)
                    .detail(Details.EMAIL, user.getEmail())
                    .success();

            context.success();
        } else {
            renderChallenge(context, "invalidOtp");
        }
    }

    private void renderChallenge(RequiredActionContext context, String errorKey) {
        LoginFormsProvider form = context.form().setAttribute("email", context.getUser().getEmail());

        if (errorKey != null) form.setError(errorKey);

        context.challenge(form.createForm("login-unverified-email.ftl"));
    }

    @Override
    public void close() {
    }
}