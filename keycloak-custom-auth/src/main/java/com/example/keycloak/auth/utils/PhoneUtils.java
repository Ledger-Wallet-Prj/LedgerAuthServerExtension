package com.example.keycloak.auth.utils;

import com.google.i18n.phonenumbers.NumberParseException;
import com.google.i18n.phonenumbers.PhoneNumberUtil;
import com.google.i18n.phonenumbers.Phonenumber;

import java.util.Locale;

public final class PhoneUtils {

    private static final PhoneNumberUtil PHONE_UTIL = PhoneNumberUtil.getInstance();

    private PhoneUtils() {
    }


    /**
     * Normalize a phone number to E.164.
     * "+9779812345678" stays as is; "9812345678" with region NP becomes "+9779812345678".
     * Returns null when the number is blank, invalid, or has no '+' and no default region.
     */
    public static String normalize(String rawPhone, String defaultRegion) {

        if (rawPhone == null || rawPhone.isBlank())
            return null;

        String value = rawPhone.trim();
        String region = defaultRegion == null || defaultRegion.isBlank()
                ? null : defaultRegion.trim().toUpperCase(Locale.ROOT);

        /*
         * A number without '+' requires a default region.
         */
        if (!value.startsWith("+") && (region == null || region.isBlank()))
            return null;

        try {
            Phonenumber.PhoneNumber parsed = PHONE_UTIL.parse(value, region);

            if (!PHONE_UTIL.isValidNumber(parsed))
                return null;

            return PHONE_UTIL.format(parsed, PhoneNumberUtil.PhoneNumberFormat.E164);

        } catch (NumberParseException e) {
            return null;
        }
    }

    public static boolean isValid(String rawPhone, String defaultRegion) {
        return normalize(rawPhone, defaultRegion) != null;
    }
}