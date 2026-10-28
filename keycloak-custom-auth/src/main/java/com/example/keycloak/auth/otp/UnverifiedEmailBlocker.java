package com.example.keycloak.auth.otp;

import org.keycloak.authentication.RequiredActionContext;
import org.keycloak.authentication.RequiredActionProvider;
import org.keycloak.models.UserModel;

public class UnverifiedEmailBlocker implements RequiredActionProvider {

    public static final String PROVIDER_ID = "unverified-email-block";

    @Override
    public void evaluateTriggers(RequiredActionContext context) {
        // Trigger this action automatically if the email is not verified
        UserModel user = context.getUser();

        if (!user.isEmailVerified())
            user.addRequiredAction(PROVIDER_ID);
    }

    @Override
    public void requiredActionChallenge(RequiredActionContext context) {
        // This is a blocker. We simply show an error telling them to finish registration.
        // Alternatively, you could redirect them into the OTP flow again.
        context.challenge(context.form()
                .setError("emailNotVerified", context.getUser().getEmail())
                .createErrorPage(jakarta.ws.rs.core.Response.Status.FORBIDDEN));
    }

    @Override
    public void processAction(RequiredActionContext context) {
        // No action needed here, the challenge just blocks.
        context.failure();
    }

    @Override
    public void close() {
    }
}