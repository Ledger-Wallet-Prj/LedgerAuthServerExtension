package com.example.keycloak.auth.otp;

import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.Authenticator;
import org.keycloak.email.EmailException;
import org.keycloak.email.EmailTemplateProvider;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.sessions.AuthenticationSessionModel;

import java.security.SecureRandom;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EmailOtpAuthenticator implements Authenticator {
    private static final Logger logger = Logger.getLogger(EmailOtpAuthenticator.class);

    private static final String OTP_SESSION_KEY = "email-otp-code";
    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    public void authenticate(AuthenticationFlowContext context) {
        UserModel user = context.getUser();
        if (user == null || user.getEmail() == null) {
            context.failureChallenge(org.keycloak.authentication.AuthenticationFlowError.INVALID_USER,
                    context.form().setError("missingEmail").createErrorPage(Response.Status.BAD_REQUEST));
            return;
        }

        // Generate and store OTP
        String otp = String.format("%06d", RANDOM.nextInt(1000000));
        AuthenticationSessionModel authSession = context.getAuthenticationSession();
        authSession.setAuthNote(OTP_SESSION_KEY, otp);

        // Send Email (using Keycloak's EmailTemplateProvider)
        try {
            sendOtpEmail(context.getSession(), user, otp);
        } catch (EmailException e) {
            logger.debugf("Email send error: %s", e);
            e.printStackTrace();

            context.failureChallenge(org.keycloak.authentication.AuthenticationFlowError.INTERNAL_ERROR,
                    context.form().setError("emailSendError").createErrorPage(Response.Status.INTERNAL_SERVER_ERROR));
            return;
        }

        // 3. Render OTP input form
        Response challenge = context.form()
                .setAttribute("email", user.getEmail())
                .createForm("login-email-otp.ftl"); // You need to create this FTL
        context.challenge(challenge);
    }

    private void sendOtpEmail(KeycloakSession session, UserModel user, String otp) throws EmailException {
        // Construct the email template
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("otp", otp);
        attributes.put("user", user);

        session.getProvider(EmailTemplateProvider.class)
                .setRealm(session.getContext().getRealm())
                .setUser(user)
                .send("otpSubject", List.of(), "otp-email.ftl", attributes);
    }

    @Override
    public void action(AuthenticationFlowContext context) {
        MultivaluedMap<String, String> formData = context.getHttpRequest().getDecodedFormParameters();
        String enteredOtp = formData.getFirst("otp");
        String storedOtp = context.getAuthenticationSession().getAuthNote(OTP_SESSION_KEY);

        if (storedOtp != null && storedOtp.equals(enteredOtp)) {
            // OTP is correct. Mark email as verified.
            UserModel user = context.getUser();
            user.setEmailVerified(true);
            context.success();
        } else {
            // OTP is wrong. Re-render form with error.
            Response challenge = context.form()
                    .setError("invalidOtp")
                    .setAttribute("email", context.getUser().getEmail())
                    .createForm("login-email-otp.ftl");
            context.failureChallenge(org.keycloak.authentication.AuthenticationFlowError.INVALID_CREDENTIALS, challenge);
        }
    }

    @Override
    public boolean requiresUser() {
        return true;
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