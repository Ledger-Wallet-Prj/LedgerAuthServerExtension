# keycloak-email-change

Email change for Keycloak with **password re-authentication** and **OTP verification
sent to the new address**. The email is not written to the user until the OTP is
correct, so a stolen session alone cannot hijack the account by changing the email.

This is a standalone provider JAR. It ships no theme — the login page it renders
(`login-email-change-otp.ftl`) and the email template (`email-change-otp.ftl`) live in
the `keycloak-custom-auth` theme (`customer-theme-01`). Both JARs must be deployed together.

## Flow

1. The frontend calls `POST /realms/{realm}/email-change-endpoint/email-change` with the
   user's **bearer access token**, `newEmail`, and `currentPassword`.
2. The provider validates the password (`user.credentialManager().isValid(...)`), checks
   the new email format and uniqueness, stores it in the user attribute
   `pending-email-change`, and adds the `verify-email-change` required action.
   It responds with `{ "redirectUrl": "..." }`.
3. The frontend navigates the browser to that URL. Keycloak renders
   `login-email-change-otp.ftl` and sends a 6-digit OTP **to the new address**.
4. The user enters the OTP. On success the provider sets `email` and `emailVerified=true`,
   clears the pending attributes, and the flow completes.

Resending is rate-limited to one request per 60 seconds. Abandoning the flow leaves the
required action pending, so the next login returns the user to the OTP page.

## Build and deploy

```bash
mvn clean package
cp target/keycloak-email-change-1.0-SNAPSHOT.jar /opt/keycloak/providers/   # not the original-*.jar
/opt/keycloak/bin/kc.sh build
/opt/keycloak/bin/kc.sh start --optimized       # or: kc.sh start-dev
```

## Realm setup (Admin Console)
1. **Authentication → Required actions**: Verify Email Change appears in the
Register dialog. Register it and enable it. It does not need to be a default action —
the REST endpoint adds it per user on demand.

2. **Clients → your client**: make sure the client sends a bearer access token
(the endpoint authenticates with AppAuthManager.BearerTokenAuthenticator).
Add the account/API origin to Web origins if the call is cross-origin.

3. **Realm settings → Themes → Login theme**: my-theme-01 (from keycloak-custom-auth),
otherwise the OTP page will not render.

4. **Realm settings → Themes → Email theme**: my-theme-01, otherwise
email-change-otp.ftl will not be found and the send fails with emailSendError.

5. **Realm settings → Email**: SMTP must already work — the OTP uses the same
EmailTemplateProvider as registration.


## API
``` 
POST /realms/{realm}/email-change-endpoint/email-change
```

```json
{ "newEmail": "new@example.com", "currentPassword": "..." }
```

| Status | Body                                | Meaning                                                          |
|--------|-------------------------------------|------------------------------------------------------------------|
| 200    | `{ "redirectUrl": "..." }`          | Pending change stored, OTP sent, navigate the browser to the URL |
| 400    | `{ "error": "passwordRequired" }`   | `currentPassword` missing or blank                               |
| 400    | `{ "error": "invalidEmail" }`       | `newEmail` missing or malformed                                  |
| 401    | —                                   | No valid bearer token                                            |
| 401    | `{ "error": "invalidPassword" }`    | Password does not match                                          |
| 409    | `{ "error": "emailAlreadyExists" }` | Another user already owns the address                            |

The endpoint authenticates with the caller's own token, so a user can only change
their own email. The new address is not written until the OTP step succeeds.


## How the pages work
- **EmailChangeResourceProvider**: JAX-RS resource behind the custom realm endpoint.
Validates the bearer token, the password (user.credentialManager().isValid), the new
email format and uniqueness, then stores pending-email-change and adds the required
action.

- **VerifyEmailChangeAction**: the required action. requiredActionChallenge sends the
OTP to the pending address on first render; processAction handles resend and OTP
validation, and commits the email change on success.

- **EmailChangeOtpSender**: generates the 6-digit code, stores
email-change-otp / email-change-sent-at on the user, and sends
email-change-otp.ftl through EmailTemplateProvider.

- **EmailChangeResourceProviderFactory / VerifyEmailChangeActionFactory**: SPI
entry points, registered in META-INF/services.

- **META-INF/beans.xml**: empty file; Keycloak requires it for the custom REST
endpoint to be discovered.


## Templates and messages 
##### (in keycloak-custom-auth, theme my-theme-01)

- **login/login-email-change-otp.ftl**: OTP page, reuses auth-* classes and
components.ftl.

- **email/html/email-change-otp.ftl and email/text/email-change-otp.ftl**: the code.
Both are required; the provider fails if the plain-text variant is missing.

- **Login theme messages/messages_en.properties**:
emailChangeOtpSubtitle, noPendingEmailChange, invalidPassword,
passwordRequired, resendTooSoon, otpResentSuccess, invalidOtp,
emailSendError, plus the shared authOtp* keys.

- **Email theme messages/messages_en.properties**: emailChangeOtpSubject.


## Attributes written to the user

| Attribute              | Purpose                                 | Cleared on success |
|------------------------|-----------------------------------------|--------------------|
| `pending-email-change` | The address awaiting verification       | yes                |
| `email-change-otp`     | The current 6-digit code                | yes                |
| `email-change-sent-at` | Timestamp, used for the resend cooldown | yes                |

These are prefixed and independent of the registration/login OTP attributes in
keycloak-custom-auth (email-otp-code, email-otp-sent-at), so the two flows do not
collide.


## Test
- Log in as an existing user and get an access token.

- POST the endpoint with the correct password and a fresh address. Expect 200 and a
redirectUrl.

- Open the URL, receive the OTP on the new address, enter it. Check
Users → Details: Email is the new address and Email verified is ON.

- Repeat with a wrong password (expect 401 invalidPassword), a malformed address
(expect 400 invalidEmail), and an address already used by another user
(expect 409 emailAlreadyExists).

- Click Resend twice in a row: the second click within 60 seconds shows
resendTooSoon.

- Start a change and abandon the OTP page, then log in again: Keycloak returns to the
OTP page because the required action is still pending.

## Notes
- The user must have a local password. A user created only through a social IdP will get
invalidPassword; the commented block in EmailChangeResourceProvider shows the
noPasswordSet guard if you want a distinct error.

- emailVerified is set to true on success so UnverifiedEmailBlocker from
keycloak-custom-auth does not trigger again on the next login.

- The bearer token is the only authentication for the first call; the password check is
what protects against session hijacking. Do not remove it.