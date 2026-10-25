package com.example.keycloak.auth.validation;

import org.keycloak.models.KeycloakSession;
import org.keycloak.models.UserModel;
import org.keycloak.userprofile.UserProfileAttributeValidationContext;
import org.keycloak.validate.AbstractStringValidator;
import org.keycloak.validate.ValidationContext;
import org.keycloak.validate.ValidationError;
import org.keycloak.validate.ValidatorConfig;

public class UniquePhoneValidator extends AbstractStringValidator {
    public static final String ID = "unique-phone";

    @Override public String getId() { return ID; }

    @Override
    protected void doValidate(String value, String inputHint, ValidationContext context, ValidatorConfig config) {
        UserProfileAttributeValidationContext ac = (UserProfileAttributeValidationContext) context;
        KeycloakSession session = context.getSession();
        UserModel self = ac.getAttributeContext().getUser();

        boolean taken = session.users()
                .searchForUserByUserAttributeStream(session.getContext().getRealm(), "phoneNumber", value)
                .anyMatch(u -> self == null || !u.getId().equals(self.getId()));

        if (taken) context.addError(new ValidationError(ID, inputHint, "phoneAlreadyExists"));
    }
}