package com.example.keycloak.emailchange;

import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;
import org.keycloak.authentication.RequiredActionContext;
import org.keycloak.authentication.RequiredActionProvider;
import org.keycloak.models.UserModel;

import static com.example.keycloak.emailchange.EmailChangeResource.PENDING_EMAIL_ATTR;

/**
 * Required action that confirms an email-change request before the new address
 * is written to the user model.
 * <p>
 * The action is added by {@link EmailChangeResource} after the user passes the
 * password check. It:
 * <ol>
 *   <li>Sends a 6-digit OTP to the pending new address.</li>
 *   <li>Renders the OTP form.</li>
 *   <li>Commits the change only after the OTP matches.</li>
 * </ol>
 * Abandoning the flow leaves the pending state on the user, which
 * {@link #evaluateTriggers} cleans up on the next login.
 */
public class VerifyEmailChangeAction implements RequiredActionProvider {
    public static final String PROVIDER_ID = "verify-email-change";

    /** User attribute holding the current OTP. */
    private static final String OTP_ATTR = "email-change-otp";

    /** User attribute holding the timestamp of the last OTP send. */
    private static final String OTP_SENT_AT_ATTR = "email-change-sent-at";

    /**
     * Minimum time between two resend requests, to prevent spamming the inbox.
     */
    private static final long RESEND_COOLDOWN_MS = 60_000L;             // 1 Minute

    /**
     * Abandoned changes are discarded after this window.
     */
    private static final long PENDING_EXPIRY_MS = 24L * 60 * 60 * 1000;     // 24 hours

    private static final String OTP_FORM = "login-email-change-otp.ftl";


    @Override
    public void evaluateTriggers(RequiredActionContext context) {
        // This action is never auto-added; it is queued by EmailChangeResource.
        UserModel user = context.getUser();
        String pendingEmail = user.getFirstAttribute(PENDING_EMAIL_ATTR);

        // If the action is pending but there's no email to change, remove it.
        // This prevents stale required actions from breaking normal logins.
        if (pendingEmail == null) {
            // Nothing to verify - drop stale state so normal login is not blocked.
            resetChangeState(user);
            return;
        }

        // Expire pending changes older than, say, 24 hours.
        String lastSentAt = user.getFirstAttribute(OTP_SENT_AT_ATTR);
        if (lastSentAt == null)
            return; // No timestamp yet; the action will send an OTP on first challenge.

        try {
            long ageMs = System.currentTimeMillis() - Long.parseLong(lastSentAt);
            if (ageMs > PENDING_EXPIRY_MS)
                resetChangeState(user);

        } catch (NumberFormatException e) {
            // Corrupt timestamp: treat as abandoned.
            resetChangeState(user);
        }
    }

    /**
     * Sends the OTP (once) and shows the verification form.
     */
    @Override
    public void requiredActionChallenge(RequiredActionContext context) {
        UserModel user = context.getUser();

        String pendingEmail = user.getFirstAttribute(PENDING_EMAIL_ATTR);

        if (pendingEmail == null) {
            context.challenge(context.form()
                    .setError("noPendingEmailChange")
                    .createErrorPage(Response.Status.BAD_REQUEST));
            return;
        }

        boolean otpNotSent = user.getFirstAttribute(OTP_ATTR) == null;

        // Send only on the first challenge; subsequent renders reuse the stored OTP.
        if (otpNotSent && (!EmailChangeOtpSender.generateAndSend(context.getSession(), user, pendingEmail))) {
            context.challenge(context.form()
                    .setError("emailSendError")
                    .createErrorPage(Response.Status.INTERNAL_SERVER_ERROR));

            return;
        }

        context.challenge(context.form()
                .setAttribute("newEmail", pendingEmail)
                .createForm(OTP_FORM));
    }

    /**
     * Handles the three form submissions: cancel, resend, and OTP verification.
     */
    @Override
    public void processAction(RequiredActionContext context) {
        UserModel user = context.getUser();

        MultivaluedMap<String, String> formData = context.getHttpRequest().getDecodedFormParameters();

        // Cancel email change
        if (formData.containsKey("cancel")) {
            cancelEmailChange(context, user);
            return;
        }

        // Resend OTP token
        if (formData.containsKey("resend")) {
            resendOtp(context, user);
            return;
        }

        // Validate OTP
        // stop here if it OTP does not match.
        if (isOtpMismatch(context, user)) return;

        // Commit email change
        String newEmail = user.getFirstAttribute(PENDING_EMAIL_ATTR);

        if (newEmail == null) {
            context.challenge(context.form()
                    .setError("noPendingEmailChange")
                    .createErrorPage(Response.Status.BAD_REQUEST));
            return;
        }

        boolean emailAlreadyTaken = context.getSession().users()
                .searchForUserByUserAttributeStream(context.getRealm(), UserModel.EMAIL, newEmail)
                .anyMatch(u -> !u.getId().equals(user.getId()));

        if (emailAlreadyTaken) {
            resetChangeState(user);
            context.challenge(context.form().setError("emailAlreadyExists")
                    .createErrorPage(Response.Status.CONFLICT));

            return;
        }

        user.setEmail(newEmail);
        user.setEmailVerified(true); // Prevent UnverifiedEmailBlocker from triggering again

        resetChangeState(user);

        context.success();
    }


    /** Removes every attribute related to the pending change and the action itself. */
    private void resetChangeState(UserModel user) {
        user.removeAttribute(PENDING_EMAIL_ATTR);
        user.removeAttribute(OTP_ATTR);
        user.removeAttribute(OTP_SENT_AT_ATTR);
        user.removeRequiredAction(PROVIDER_ID);
    }


    // Form handlers ----------------------------------

    /**
     * Drops the pending change and lets the user continue logging in with the
     * original email.
     */
    private void cancelEmailChange(RequiredActionContext context, UserModel user) {
        resetChangeState(user);
        context.success();
    }

    private void resendOtp(RequiredActionContext context, UserModel user) {
        String pendingEmail = user.getFirstAttribute(PENDING_EMAIL_ATTR);

        if (pendingEmail == null) {
            context.challenge(context.form()
                    .setError("noPendingEmailChange")
                    .createErrorPage(Response.Status.BAD_REQUEST));
            return;
        }

        String lastSent = user.getFirstAttribute(OTP_SENT_AT_ATTR);

        if (lastSent != null) {
            try {
                if ((System.currentTimeMillis() - Long.parseLong(lastSent)) < RESEND_COOLDOWN_MS) {
                    context.challenge(context.form().setError("resendTooSoon")
                            .setAttribute("newEmail", pendingEmail)
                            .createForm(OTP_FORM));
                    return;
                }
            } catch (NumberFormatException ignored) {
                // Treat corrupt timestamp as "cooldown elapsed" and re-send.
            }
        }

        boolean isEmailSent = EmailChangeOtpSender.generateAndSend(context.getSession(), user, pendingEmail);

        if (isEmailSent) {
            context.challenge(context.form().setSuccess("otpResentSuccess")
                    .setAttribute("newEmail", pendingEmail)
                    .createForm(OTP_FORM));
        } else {
            context.challenge(context.form().setError("emailSendError")
                    .setAttribute("newEmail", pendingEmail)
                    .createForm(OTP_FORM));
        }
    }

    private boolean isOtpMismatch(RequiredActionContext context, UserModel user) {
        String submittedOtp = context.getHttpRequest().getDecodedFormParameters().getFirst("otp");
        String storedOtp = user.getFirstAttribute(OTP_ATTR);

        if (storedOtp == null || !storedOtp.equals(submittedOtp)) {
            context.challenge(context.form().setError("invalidOtp")
                    .setAttribute("newEmail", user.getFirstAttribute(PENDING_EMAIL_ATTR))
                    .createForm(OTP_FORM));

            return true;               // validation failed; the form has already been rendered
        }

        return false;
    }

    @Override
    public void close() {
    }
}