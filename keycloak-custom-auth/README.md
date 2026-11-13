# keycloak-custom-auth

Custom Keycloak authentication and registration extension.

Provides login using email or phone number with a password, customer and merchant registration flows, phone-number validation, and email OTP verification.

The customer login uses email as the username. There is no separate username field.

## Features

- Login using email or phone number and password.
- Customer registration with a multi-step registration page.
- Merchant registration with business information.
- Phone number validation and normalization to E.164.
- Unique phone-number validation.
- Customer and merchant realm-role assignment.
- Email OTP verification.
- Blocking unverified email addresses.
- Custom customer and merchant login themes.

## Build and Deploy

```bash
mvn clean package

cp target/keycloak-custom-auth-1.0.0.jar /opt/keycloak/providers/

/opt/keycloak/bin/kc.sh build
/opt/keycloak/bin/kc.sh start --optimized
```

For development:

```bash
/opt/keycloak/bin/kc.sh start-dev
```

Set the `keycloak.version` property in `pom.xml` to match the Keycloak server version.

## Realm Setup

### Login Settings

In the Keycloak Admin Console:

1. Open **Realm settings → Login**.
2. Enable User registration if registration is required.
3. Enable Email as username.
4. Enable Remember me if required.

### User Profile

Open **Realm settings → User profile → JSON editor** and configure the profile using:

- `user-profile.json`

Use the appropriate profile configuration for the realm and registration requirements.

### Login Theme

Open **Realm settings → Themes → Login theme** and select:

```text
customer-theme-01
```

For merchant-specific registration and login pages, use the corresponding merchant theme:

```text
merchant-theme-01
```

### Custom Browser Authentication Flow

1. Open **Authentication → Flows**.
2. Duplicate the Browser flow.
3. Add **Phone / Email Password Form** to the forms subflow.
4. Set its requirement to Required.
5. Remove the default Username Password Form if it is being replaced.
6. Configure the authenticator:
    - Phone attribute: `phoneNumber`
    - Default region: configure if national-format numbers are accepted.
7. Bind the new flow under **Authentication → Bindings**.

### Customer Registration Flow

1. Duplicate the Registration flow.
2. Open its registration form subflow.
3. Add **Customer Registration**.
4. Set its requirement to Required.
5. Place it below Registration User Profile Creation.
6. Configure the phone attribute as `phoneNumber`.
7. Bind the new registration flow.

### Merchant Registration Flow

Add **Merchant Registration** to the appropriate registration form subflow and configure its allowed merchant client IDs.

The merchant registration form validates company name, PAN number, and business type.

## Registration and Authentication Providers

| Provider                 | Provider ID               | Purpose                                                  |
|--------------------------|---------------------------|----------------------------------------------------------|
| Customer login           | `phone-email-password`    | Authenticate using email or phone and password.          |
| Email OTP                | `email-otp-authenticator` | Send and validate email OTP.                             |
| Customer registration    | `customer-registration`   | Validate customer phone and assign customer role.        |
| Merchant registration    | `merchant-registration`   | Validate merchant information and assign merchant role.  |
| Unverified email blocker | `unverified-email-block`  | Require OTP verification for unverified email addresses. |
