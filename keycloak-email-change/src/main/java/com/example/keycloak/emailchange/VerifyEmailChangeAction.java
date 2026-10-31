package com.example.keycloak.emailchange;

import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;
import org.keycloak.authentication.RequiredActionContext;
import org.keycloak.authentication.RequiredActionProvider;
import org.keycloak.models.UserModel;

import static com.example.keycloak.emailchange.EmailChangeResource.PENDING_EMAIL_ATTR;

public class VerifyEmailChangeAction implements RequiredActionProvider {
    public static final String PROVIDER_ID = "verify-email-change";
    private static final String OTP_ATTR = "email-change-otp";
    private static final String OTP_SENT_AT = "email-change-sent-at";
    private static final long RESEND_COOLDOWN_MS = 60_000L;
    private static final long PENDING_EXPIRY_MS = 24L * 60 * 60 * 1000;

    @Override
    public void evaluateTriggers(RequiredActionContext context) {
        // Not automatically triggered; added by the REST endpoint
        UserModel user = context.getUser();
        String pendingEmail = user.getFirstAttribute(PENDING_EMAIL_ATTR);

        // If the action is pending but there's no email to change, remove it.
        // This prevents stale required actions from breaking normal logins.
        if (pendingEmail == null) {
            user.removeAttribute(OTP_ATTR);
            user.removeAttribute(OTP_SENT_AT);
            user.removeRequiredAction(PROVIDER_ID);
        }

        // Expire pending changes older than, say, 24 hours.
        String sentAt = user.getFirstAttribute(OTP_SENT_AT);

        if (sentAt != null) {
            try {
                long age = System.currentTimeMillis() - Long.parseLong(sentAt);

                if (age > PENDING_EXPIRY_MS) {
                    user.removeAttribute(PENDING_EMAIL_ATTR);
                    user.removeAttribute(OTP_ATTR);
                    user.removeAttribute(OTP_SENT_AT);
                    user.removeRequiredAction(PROVIDER_ID);
                }

            } catch (NumberFormatException ignored) {
                // Corrupt timestamp: clear everything and move on.
                user.removeAttribute(PENDING_EMAIL_ATTR);
                user.removeAttribute(OTP_ATTR);
                user.removeAttribute(OTP_SENT_AT);
                user.removeRequiredAction(PROVIDER_ID);
            }
        }
    }

    @Override
    public void requiredActionChallenge(RequiredActionContext context) {
        UserModel user = context.getUser();

        String newEmail = user.getFirstAttribute(PENDING_EMAIL_ATTR);

        if (newEmail == null) {
            context.challenge(context.form()
                    .setError("noPendingEmailChange")
                    .createErrorPage(Response.Status.BAD_REQUEST));
            return;
        }

        // Send OTP on first challenge
        if (user.getFirstAttribute(OTP_ATTR) == null) {
            if (!EmailChangeOtpSender.generateAndSend(context.getSession(), user, newEmail)) {
                context.challenge(context.form()
                        .setError("emailSendError")
                        .createErrorPage(Response.Status.INTERNAL_SERVER_ERROR));

                return;
            }
        }

        context.challenge(context.form()
                .setAttribute("newEmail", newEmail)
                .createForm("login-email-change-otp.ftl"));
    }

    @Override
    public void processAction(RequiredActionContext context) {
        UserModel user = context.getUser();

        MultivaluedMap<String, String> form = context.getHttpRequest().getDecodedFormParameters();

        // Cancel email change
        if (form.containsKey("cancel")) {
            user.removeAttribute(PENDING_EMAIL_ATTR);
            user.removeAttribute(OTP_ATTR);
            user.removeAttribute(OTP_SENT_AT);
            user.removeRequiredAction(PROVIDER_ID);

            context.success();
            return;
        }

        // Resend
        if (form.containsKey("resend")) {

            String lastSent = user.getFirstAttribute(OTP_SENT_AT);

            if (lastSent != null && (System.currentTimeMillis() - Long.parseLong(lastSent)) < RESEND_COOLDOWN_MS) {
                context.challenge(context.form().setError("resendTooSoon")
                        .setAttribute("newEmail", user.getFirstAttribute(PENDING_EMAIL_ATTR))
                        .createForm("login-email-change-otp.ftl"));

                return;
            }

            String newEmail = user.getFirstAttribute(PENDING_EMAIL_ATTR);
            boolean ok = EmailChangeOtpSender.generateAndSend(context.getSession(), user, newEmail);

            if (ok) {
                context.challenge(context.form().setSuccess("otpResentSuccess")
                        .setAttribute("newEmail", newEmail)
                        .createForm("login-email-change-otp.ftl"));
            } else {
                context.challenge(context.form().setError("emailSendError")
                        .setAttribute("newEmail", newEmail)
                        .createForm("login-email-change-otp.ftl"));
            }

            return;
        }

        // Validate OTP
        String submitted = context.getHttpRequest().getDecodedFormParameters().getFirst("otp");
        String stored = user.getFirstAttribute(OTP_ATTR);

        if (stored == null || !stored.equals(submitted)) {
            context.challenge(context.form().setError("invalidOtp")
                    .setAttribute("newEmail", user.getFirstAttribute(PENDING_EMAIL_ATTR))
                    .createForm("login-email-change-otp.ftl"));

            return;
        }

        // Commit email change
        String newEmail = user.getFirstAttribute(PENDING_EMAIL_ATTR);
        user.setEmail(newEmail);
        user.setEmailVerified(true); // Prevent UnverifiedEmailBlocker from triggering again

        // Clean up
        user.removeAttribute(PENDING_EMAIL_ATTR);
        user.removeAttribute(OTP_ATTR);
        user.removeAttribute(OTP_SENT_AT);

        context.success();
    }

    @Override
    public void close() {
    }
}