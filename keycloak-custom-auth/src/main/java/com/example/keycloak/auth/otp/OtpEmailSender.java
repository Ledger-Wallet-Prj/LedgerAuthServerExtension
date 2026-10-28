package com.example.keycloak.auth.otp;

import org.jboss.logging.Logger;
import org.keycloak.email.EmailException;
import org.keycloak.email.EmailTemplateProvider;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.UserModel;

import java.security.SecureRandom;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class OtpEmailSender {

    private static final Logger logger = Logger.getLogger(OtpEmailSender.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    public static final String OTP_ATTRIBUTE = "email-otp-code";
    public static final String OTP_SENT_AT_ATTRIBUTE = "email-otp-sent-at";

    public static final String CHALLENGE_SHOWN_ATTR = "email-otp-challenge-shown";

    public static final long RESEND_COOLDOWN_MS = 60_000L;    // 1 Minutes

    private OtpEmailSender() {
    }

    /**
     * Generates a new 6-digit OTP, stores it on the user, and sends it by email.
     * Returns true on success, false on email failure.
     */
    public static boolean generateAndSend(KeycloakSession session, UserModel user) {
        String otp = String.format("%06d", RANDOM.nextInt(1000000));

        // Persist OTP on the user so both Authenticator and RequiredAction can read it.
        user.setSingleAttribute(OTP_ATTRIBUTE, otp);
        user.setSingleAttribute(OTP_SENT_AT_ATTRIBUTE, String.valueOf(System.currentTimeMillis()));

        try {
            sendEmail(session, user, otp);
            return true;
        } catch (EmailException e) {
            logger.error("Failed to send OTP email", e);
            return false;
        }
    }

    /**
     * Returns true if the cooldown period has elapsed since the last send.
     */
    public static boolean canResend(UserModel user) {
        String lastSent = user.getFirstAttribute(OTP_SENT_AT_ATTRIBUTE);

        if (lastSent == null) return true;

        try {
            return (System.currentTimeMillis() - Long.parseLong(lastSent)) >= RESEND_COOLDOWN_MS;
        } catch (NumberFormatException e) {
            return true;
        }
    }

    /**
     * Validates the submitted OTP and clears it from the user on success.
     */
    public static boolean validate(UserModel user, String submitted) {
        if (submitted == null || submitted.isBlank()) return false;

        String stored = user.getFirstAttribute(OTP_ATTRIBUTE);

        if (stored == null || !stored.equals(submitted)) return false;

        // One-time use: clear the code.
        user.removeAttribute(OTP_ATTRIBUTE);
        user.removeAttribute(OTP_SENT_AT_ATTRIBUTE);

        user.removeAttribute(CHALLENGE_SHOWN_ATTR);

        return true;
    }

    /** Clears any leftover OTP state from a previous, abandoned flow. */
    public static void clearStaleState(UserModel user) {
        user.removeAttribute(OTP_ATTRIBUTE);
        user.removeAttribute(OTP_SENT_AT_ATTRIBUTE);
        user.removeAttribute(CHALLENGE_SHOWN_ATTR);
    }

    private static void sendEmail(KeycloakSession session, UserModel user, String otp) throws EmailException {
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("otp", otp);
        attributes.put("user", user);

        session.getProvider(EmailTemplateProvider.class)
                .setRealm(session.getContext().getRealm())
                .setUser(user)
                .send("otpSubject", List.of(), "otp-email.ftl", attributes);
    }
}