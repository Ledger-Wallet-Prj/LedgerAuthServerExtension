# keycloak-email-change

A custom Keycloak extension that provides secure email address changes using password re-authentication and OTP verification.

The extension ensures that a user's registered email address is not updated until the OTP sent to the new email address has been successfully verified.

It is designed for applications that need an additional security layer when users change their registered email address.

## Features

- Email change through a custom Keycloak REST endpoint.
- Bearer access token authentication.
- Current password re-authentication.
- New email format validation.
- Email uniqueness validation.
- Six-digit OTP generation using `SecureRandom`.
- OTP delivery to the new email address.
- Email update only after successful OTP verification.
- OTP resend cooldown of 60 seconds.
- Required-action-based email verification.
- Pending email-change expiration after 24 hours.
- Ability to cancel a pending email change.
- Automatic cleanup of expired or abandoned email-change state.

## Dependencies

This extension works together with the `keycloak-custom-auth` extension.

It does not include its own login or email theme. It uses the following templates provided by the `keycloak-custom-auth` project:

- `login-email-change-otp.ftl`
- `email-change-otp.ftl`

Both extensions must be deployed together for the email-change verification page and OTP email template to work.

## Prerequisites

- Java JDK compatible with Keycloak version.
- Apache Maven.
- Keycloak server.
- Working SMTP configuration in Keycloak.
- `keycloak-custom-auth` extension and its theme.
- A frontend application capable of obtaining a bearer access token and starting a Keycloak OIDC authentication flow.

## Build and Deploy

From the `keycloak-email-change` project directory:

```bash
mvn clean package
```

Copy the generated JAR into Keycloak's providers directory:

```bash
cp target/keycloak-email-change-1.0-SNAPSHOT.jar /opt/keycloak/providers/
```

Deploy the `keycloak-custom-auth` JAR as well, because this extension depends on its theme templates.

Rebuild Keycloak:

```bash
/opt/keycloak/bin/kc.sh build
```

Start Keycloak:

```bash
/opt/keycloak/bin/kc.sh start --optimized
```

For development:

```bash
/opt/keycloak/bin/kc.sh start-dev
```

**Version compatibility:** Set the Keycloak dependency version in `pom.xml` to match the version of the deployed Keycloak server. The JAR filename above must also match the actual Maven artifact version.

## How the Email Change Flow Works

The email-change process has two main stages.

### Stage 1: Request Email Change

The frontend sends a request to the custom REST endpoint with:

- The user's bearer access token.
- The new email address.
- The user's current password.

The extension:

1. Authenticates the bearer access token.
2. Retrieves the authenticated Keycloak user.
3. Validates the current password.
4. Validates the new email address.
5. Rejects the current email address if the user submits it again.
6. Checks whether another user already owns the new email address.
7. Stores the requested address in `pending-email-change`.
8. Adds the `verify-email-change` required action to the user.
9. Returns a successful response.

The existing email address is not changed at this stage.

### Stage 2: Verify the New Email

After the request is accepted, the frontend must start a fresh Keycloak OIDC authentication flow for the same user.

Keycloak then processes the pending `verify-email-change` required action.

The extension:

1. Retrieves the pending email address.
2. Generates a six-digit OTP.
3. Stores the OTP and its send timestamp.
4. Sends the OTP to the new email address.
5. Displays the email-change OTP verification page.
6. Validates the OTP submitted by the user.
7. Checks email uniqueness again before committing the change.
8. Updates the user's email address and sets `emailVerified` to `true`.
9. Removes pending email-change attributes and the required action.

The email address is changed only after successful OTP verification.

## REST API

### Endpoint

```http
POST /realms/{realm}/email-change
```
### Authentication

The endpoint requires a valid bearer access token.

The authenticated user is taken from the token. The request cannot specify another user's ID to change someone else's email.

### Request Headers

```http
Authorization: Bearer <access-token>
Content-Type: application/json
```

### Request Body

```json
{
  "newEmail": "new@example.com",
  "currentPassword": "your-current-password"
}
```

| Field             | Type   | Required | Description                           |
|-------------------|--------|----------|---------------------------------------|
| `newEmail`        | String | Yes      | The new email address.                |
| `currentPassword` | String | Yes      | The user's current Keycloak password. |

### Successful Response

HTTP `200 OK`

```json
{
  "ok": true
}
```

The response confirms that the pending email-change request has been accepted and the required action has been added.

It does not contain a redirect URL.

The frontend should initiate a fresh OIDC authentication flow for the same user so Keycloak can present the pending required action.

### Error Responses

| HTTP Status | Error                | Description                                            |
|-------------|----------------------|--------------------------------------------------------|
| 400         | `passwordRequired`   | Current password is missing or blank.                  |
| 400         | `invalidEmail`       | New email address is missing or malformed.             |
| 400         | `sameEmail`          | New email address is identical to the current address. |
| 401         | —                    | Missing or invalid bearer access token.                |
| 401         | `invalidPassword`    | Current password does not match.                       |
| 409         | `emailAlreadyExists` | Another user already owns the new email address.       |

## Required Action

The extension registers the following required action:

| Property     | Value                        |
|--------------|------------------------------|
| Display name | Verify Email Change          |
| Provider ID  | `verify-email-change`        |
| OTP page     | `login-email-change-otp.ftl` |

The required action is added to the user when the email-change REST endpoint accepts a request.

It does not need to be configured as a default required action for all users.

## Realm Configuration

### 1. Register the Required Action

In the Keycloak Admin Console:

1. Open **Authentication → Required actions**.
2. Locate **Verify Email Change**.
3. Register the action if it is not already registered.
4. Enable it.

It does not need to be configured as a default action. The REST endpoint adds it to individual users when needed.

### 2. Configure the Client

Open **Clients → your client**.

Ensure that:

- The frontend can obtain a valid bearer access token.
- The frontend sends the access token in the Authorization header.
- The client supports the OIDC authentication flow needed to resume the required action.
- Web Origins are configured if the API request is cross-origin.

### 3. Configure the Login Theme

Open **Realm settings → Themes → Login theme**.

Select the theme from `keycloak-custom-auth` that contains the email-change OTP page.

For example:

```text
customer-theme-01
```

The theme must contain:

```text
login/login-email-change-otp.ftl
```

### 4. Configure the Email Theme

Open **Realm settings → Themes → Email theme**.

Select the theme containing the email-change OTP email templates.

The theme must contain:

```text
email/html/email-change-otp.ftl
email/text/email-change-otp.ftl
```

### 5. Configure SMTP

Open **Realm settings → Email** and configure SMTP.

The extension uses Keycloak's `EmailTemplateProvider`, so SMTP must be operational before testing OTP delivery.


## Security Considerations

- Require a valid bearer access token for every email-change request.
- Always validate the user's current password before accepting the request.
- Do not update the user's email address before successful OTP verification.
- Send OTP codes only to the pending new email address.
- Keep the OTP resend cooldown enabled.
- Use HTTPS for frontend-to-Keycloak communication.
- Never log passwords, bearer tokens, or OTP values.
- Consider adding OTP expiration and maximum verification-attempt limits.
- Consider storing OTPs as hashes rather than plaintext.
- Consider rate-limiting email-change requests at the API or gateway level.
- Recheck email uniqueness immediately before committing the new email, as the implementation does.

## Important Notes

- Users must have a local Keycloak password. Users authenticated exclusively through a social identity provider may not have a local password configured and therefore may not pass password re-authentication.
- On successful verification, the extension sets `emailVerified` to `true`. This prevents the unverified-email blocker from triggering again for the newly verified address.
- The bearer token identifies the authenticated user. Password re-authentication adds protection against unauthorized email changes.
- The frontend must start a fresh OIDC authentication flow after receiving `{"ok":true}`. The REST endpoint does not return a redirect URL.
- The extension depends on the login and email templates provided by `keycloak-custom-auth`; deploy both extensions and configure their themes together.