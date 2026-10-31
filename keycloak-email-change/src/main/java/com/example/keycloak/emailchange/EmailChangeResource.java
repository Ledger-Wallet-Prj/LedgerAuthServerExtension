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

        // Validate password using UserModel.credentialManager()
        if (request.getCurrentPassword() == null || request.getCurrentPassword().isBlank())
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"passwordRequired\"}").build();

        UserCredentialModel credentialInput = UserCredentialModel.password(request.getCurrentPassword());
        if (!user.credentialManager().isValid(credentialInput))
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity("{\"error\":\"invalidPassword\"}").build();


        // Validate new email format and uniqueness
        if (request.getNewEmail() == null || !request.getNewEmail().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"invalidEmail\"}").build();

        // Reject same email
        if (user.getEmail() != null && user.getEmail().equalsIgnoreCase(request.getNewEmail()))
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"sameEmail\"}").build();

        boolean emailTaken = session.users()
                .searchForUserByUserAttributeStream(session.getContext().getRealm(), UserModel.EMAIL, request.getNewEmail())
                .anyMatch(u -> !u.getId().equals(user.getId()));

        if (emailTaken)
            return Response.status(Response.Status.CONFLICT)
                    .entity("{\"error\":\"emailAlreadyExists\"}").build();

        // Store pending email and add Required Action
        user.setSingleAttribute(PENDING_EMAIL_ATTR, request.getNewEmail());
        user.addRequiredAction(VerifyEmailChangeAction.PROVIDER_ID);

        // The frontend will start a fresh OIDC flow with PKCE.
        return Response.ok("{\"ok\":true}").build();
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
