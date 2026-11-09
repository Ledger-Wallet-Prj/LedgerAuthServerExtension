package com.example.keycloak.auth.registration;

import com.example.keycloak.auth.utils.RegistrationRoleSupport;
import jakarta.ws.rs.core.MultivaluedMap;
import org.keycloak.authentication.FormAction;
import org.keycloak.authentication.FormContext;
import org.keycloak.authentication.ValidationContext;
import org.keycloak.events.Errors;
import org.keycloak.forms.login.LoginFormsProvider;
import org.keycloak.models.*;
import org.keycloak.models.utils.FormMessage;

import java.util.ArrayList;
import java.util.List;

/**
 * Turns a registration into a merchant registration when it was started from one of the
 * configured merchant clients. Customer clients pass straight through.
 * <p>
 * The decision is made from the OIDC client of the auth session, never from a form field,
 * so it cannot be tampered with by posting extra parameters.
 */
public final class MerchantRegistrationFormAction implements FormAction {
    public static final String PROVIDER_ID = "merchant-registration";
    public static final String CONFIG_MERCHANT_CLIENT_IDS = "merchantClientIds";
    public static final String MERCHANT_ROLE = "merchant";

    public static final String COMPANY_NAME = "companyName";
    public static final String PAN_NUMBER = "panNumber";
    public static final String BUSINESS_TYPE = "businessType";

    @Override
    public void buildPage(FormContext context, LoginFormsProvider form) {
        try {
            form.setAttribute("businessTypes", BusinessType.names());
        } catch (Exception e) {
            // Never let a missing business-type list break the whole page.
            form.setAttribute("businessTypes", java.util.List.of());
        }
    }

    @Override
    public void validate(ValidationContext context) {
        if (isNotMerchantClient(context)) {
            context.success();
            return;
        }

        MultivaluedMap<String, String> formData = context.getHttpRequest().getDecodedFormParameters();
        List<FormMessage> errors = new ArrayList<>();

        validateCompanyName(formData.getFirst(COMPANY_NAME), errors);
        validatePanNumber(context, formData.getFirst(PAN_NUMBER), errors);
        validateBusinessType(formData.getFirst(BUSINESS_TYPE), errors);

        if (!errors.isEmpty()) {
            context.error(Errors.INVALID_REGISTRATION);
            context.validationError(formData, errors);
            return;
        }

        context.success();
    }

    @Override
    public void success(FormContext context) {
        if (isNotMerchantClient(context)) return;

        UserModel user = context.getUser();
        if (user == null) return;

        MultivaluedMap<String, String> formData = context.getHttpRequest().getDecodedFormParameters();

        user.setSingleAttribute(COMPANY_NAME, clean(formData.getFirst(COMPANY_NAME)));
        user.setSingleAttribute(PAN_NUMBER, normalizePan(formData.getFirst(PAN_NUMBER)));
        user.setSingleAttribute(BUSINESS_TYPE, clean(formData.getFirst(BUSINESS_TYPE)));

        // Attributes first, then the role, then REGISTER, so the event carries the complete merchant.
        RegistrationRoleSupport.grantRoleAndAnnounce(context, user, MERCHANT_ROLE);
    }

    private boolean isNotMerchantClient(FormContext context) {
        return !RegistrationRoleSupport.isClientListed(context, CONFIG_MERCHANT_CLIENT_IDS);
    }

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }

    private static String normalizePan(String s) {
        return clean(s).replaceAll("\\s+", "");
    }

    private void validateCompanyName(String rawValue, List<FormMessage> errors) {
        String companyName = clean(rawValue);

        if (companyName.isEmpty()) {
            errors.add(new FormMessage(COMPANY_NAME, "missingCompanyName"));
            return;
        }

        if (companyName.length() > 255)
            errors.add(new FormMessage(COMPANY_NAME, "companyNameTooLong"));
    }

    private void validatePanNumber(ValidationContext context, String rawValue, List<FormMessage> errors) {
        String panNumber = normalizePan(rawValue);

        if (panNumber.isEmpty()) {
            errors.add(new FormMessage(PAN_NUMBER, "missingPanNumber"));
            return;
        }

        if (!panNumber.matches("^[0-9]{9}$")) {
            errors.add(new FormMessage(PAN_NUMBER, "invalidPanNumber"));
            return;
        }

        boolean panAlreadyExists = context.getSession().users()
                .searchForUserByUserAttributeStream(context.getRealm(), PAN_NUMBER, panNumber)
                .findAny().isPresent();

        if (panAlreadyExists)
            errors.add(new FormMessage(PAN_NUMBER, "panAlreadyExists"));
    }

    private void validateBusinessType(String rawValue, List<FormMessage> errors) {
        String businessType = clean(rawValue);

        if (businessType.isEmpty()) {
            errors.add(new FormMessage(BUSINESS_TYPE, "missingBusinessType"));
            return;
        }

        if (!BusinessType.isValid(businessType))
            errors.add(new FormMessage(BUSINESS_TYPE, "invalidBusinessType"));
    }

    @Override
    public boolean requiresUser() {
        return false;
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
