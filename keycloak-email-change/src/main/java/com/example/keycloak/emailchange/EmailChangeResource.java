package com.example.keycloak.emailchange;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.UserCredentialModel;
import org.keycloak.models.UserModel;
import org.keycloak.services.managers.AppAuthManager;
import org.keycloak.services.managers.AuthenticationManager.AuthResult;

@Provider
public class EmailChangeResource {
    public static final String PENDING_EMAIL_ATTR = "pending-email-change";

    private final KeycloakSession session;

    public EmailChangeResource(KeycloakSession session) {
        this.session = session;
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response requestEmailChange(EmailChangeRequest request) {
        // Get authenticated user
        AuthResult auth = new AppAuthManager.BearerTokenAuthenticator(session).authenticate();
        if (auth == null || auth.user() == null)
            return Response.status(Response.Status.UNAUTHORIZED).build();

        UserModel user = auth.user();

        // Password check: required, then must match the user's stored credential.
        Response passwordError = validatePassword(user, request.getCurrentPassword());
        if (passwordError != null) return passwordError;

        // Email check: format, self, and uniqueness against other users.
        Response emailError = validateNewEmail(user, request.getNewEmail());
        if (emailError != null) return emailError;

        // Store pending email; the required action verifies the new address before committing.
        user.setSingleAttribute(PENDING_EMAIL_ATTR, request.getNewEmail());
        user.addRequiredAction(VerifyEmailChangeAction.PROVIDER_ID);

        // The frontend will start a fresh OIDC flow with PKCE.
        return Response.ok("{\"ok\":true}").build();
    }

    /**
     * Returns an error response if the password is missing or invalid, otherwise null.
     */
    private Response validatePassword(UserModel user, String password) {
        if (password == null || password.isBlank())
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"passwordRequired\"}").build();

        UserCredentialModel credential = UserCredentialModel.password(password);

        if (!user.credentialManager().isValid(credential))
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity("{\"error\":\"invalidPassword\"}").build();

        return null;
    }

    /**
     * Returns an error response if the email is malformed, identical to the current
     * email, or already owned by another user, otherwise null.
     */
    private Response validateNewEmail(UserModel user, String newEmail) {
        // Validate new email format
        if (newEmail == null || !newEmail.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"invalidEmail\"}").build();

        String currentEmail = user.getEmail();

        // Reject same previous email
        if (currentEmail != null && currentEmail.equalsIgnoreCase(newEmail))
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"sameEmail\"}").build();

        // If the new email is already taken
        boolean emailTaken = session.users()
                .searchForUserByUserAttributeStream(
                        session.getContext().getRealm(), UserModel.EMAIL, newEmail)
                .anyMatch(u -> !u.getId().equals(user.getId()));

        if (emailTaken)
            return Response.status(Response.Status.CONFLICT)
                    .entity("{\"error\":\"emailAlreadyExists\"}").build();

        return null;
    }


    public static class EmailChangeRequest {
        private String newEmail;
        private String currentPassword;

        public String getNewEmail() {
            return newEmail;
        }

        public void setNewEmail(String newEmail) {
            this.newEmail = newEmail;
        }

        public String getCurrentPassword() {
            return currentPassword;
        }

        public void setCurrentPassword(String currentPassword) {
            this.currentPassword = currentPassword;
        }
    }
}
