package com.example.keycloak.emailchange;

import org.jboss.logging.Logger;
import org.keycloak.email.EmailException;
import org.keycloak.email.EmailTemplateProvider;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.UserModel;

import java.security.SecureRandom;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class EmailChangeOtpSender {
    private static final Logger logger = Logger.getLogger(EmailChangeOtpSender.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String OTP_ATTR = "email-change-otp";
    private static final String OTP_SENT_AT = "email-change-sent-at";

    public static boolean generateAndSend(KeycloakSession session, UserModel user, String targetEmail) {
        String otp = String.format("%06d", RANDOM.nextInt(1000000));

        user.setSingleAttribute(OTP_ATTR, otp);
        user.setSingleAttribute(OTP_SENT_AT, String.valueOf(System.currentTimeMillis()));

        try {
            Map<String, Object> attributes = new HashMap<>();

            attributes.put("otp", otp);
            attributes.put("targetEmail", targetEmail);
            attributes.put("user", user);

            session.getProvider(EmailTemplateProvider.class)
                    .setRealm(session.getContext().getRealm())
                    .setUser(user)                                      // for template variables
                    .send(
                            "emailChangeOtpSubject",     // subject key
                            "email-change-otp.ftl",                     // body template
                            attributes,                                 // body attributes (otp, targetEmail, user)
                            targetEmail                                 // destination - this sets the To: header
                    );

            return true;
        } catch (EmailException e) {
            logger.error("Failed to send email-change OTP to " + targetEmail, e);
            return false;
        }
    }
}