# Keycloak Configuration - Ledger Wallet Application

## 1. Realm Configuration

### 1.1 Create Realm

Navigate to **Manage Realms → Create Realm**.

| Setting    | Value               |
|------------|---------------------|
| Realm Name | `ledger-wallet-app` |
| Enabled    | `on`                |

### 1.2 Realm Settings → Login

| Setting           | Value |
|-------------------|-------|
| User Registration | `on`  |
| Email as Username | `on`  |
| Login with Email  | `on`  |
| Duplicate Emails  | `off` |
| Verify Email      | `on`  |
| Edit Username     | `off` |

### 1.3 Realm Settings → Email

| Setting         | Value              |
|-----------------|--------------------|
| From            | Sender email       |
| Host            | `smtp.gmail.com`   |
| Port            | `587`              |
| Enable StartTLS | `on`               |
| Password        | Gmail App Password |

### 1.4 Realm Settings → Themes

| Theme Setting | Value               |
|---------------|---------------------|
| Login Theme   | -                   |
| Email Theme   | `customer-theme-01` |
| Account Theme | `keycloak.v3`       |
| Admin Theme   | `keycloak.v2`       |

### 1.5 Realm Settings → Events

Configure the following event listeners:

- `outbox-event-listner`
- `email`
- `jboss-logging`

### 1.6 Realm Settings → User Profile

1. Open **Realm Settings → User Profile**.
2. Paste the contents of `user-profile.json`.

   Also ensure that every custom attribute is explicitly declared in the JSON configuration.

### 1.7 Realm Roles

Create the following realm roles:

- `customer`
- `merchant`

> **Important:** Both roles must exist. `RegistrationRoleSupport.grantRoleAndAnnounce` throws an `IllegalStateException` if the required role is missing.

---

## 2. Clients Configuration

### 2.1 Customer Client - `ledger-customer-client`

#### General Settings

| Setting     | Value                           |
|-------------|---------------------------------|
| Client Type | `OpenID Connect`                |
| Client ID   | `ledger-customer-client`        |
| Name        | `Ledger Customer Wallet Client` |

#### General Configuration

| Setting               | Value                                 |
|-----------------------|---------------------------------------|
| Client Authentication | `on`                                  |
| Authentication Flow   | Standard Flow + Service Account Roles |
| Require PKCE          | `on`                                  |
| PKCE Method           | `S256`                                |

#### Access Settings

| Setting                         | Value                                 |
|---------------------------------|---------------------------------------|
| Valid Redirect URIs             | `http://localhost:5173/auth/callback` |
| Additional Redirect URI         | `https://www.keycloak.org/app/`       |
| Valid Post Logout Redirect URIs | `http://localhost:5173/`              |
| Web Origins                     | `http://localhost:5173`               |
| Additional Web Origin           | `https://www.keycloak.org`            |

#### Login Settings

| Setting          | Value               |
|------------------|---------------------|
| Login Theme      | `customer-theme-01` |
| Consent Required | `off`               |


### 2.2 Merchant Client - `ledger-merchant-client`

#### General Settings

| Setting     | Value                           |
|-------------|---------------------------------|
| Client Type | `OpenID Connect`                |
| Client ID   | `ledger-merchant-client`        |
| Name        | `Ledger Merchant Wallet Client` |

#### General Configuration

| Setting               | Value                                 |
|-----------------------|---------------------------------------|
| Client Authentication | `on`                                  |
| Authentication Flow   | Standard Flow + Service Account Roles |
| Require PKCE          | `on`                                  |
| PKCE Method           | `S256`                                |

#### Access Settings

| Setting                         | Value                                 |
|---------------------------------|---------------------------------------|
| Valid Redirect URIs             | `http://localhost:5173/auth/callback` |
| Additional Redirect URI         | `https://www.keycloak.org/app/`       |
| Valid Post Logout Redirect URIs | `http://localhost:5173/`              |
| Web Origins                     | `http://localhost:5173`               |
| Additional Web Origin           | `https://www.keycloak.org`            |

#### Login Settings

| Setting          | Value               |
|------------------|---------------------|
| Login Theme      | `merchant-theme-01` |
| Consent Required | `off`               |



> **Important:** Keycloak does not provide a per-client Registration Flow override. Only Browser and Direct Grant flows can be bound at the client level. Both clients therefore use the same realm-level registration flow. Custom FormActions must self-gate based on the client ID.

---

## 3. Authentication Configuration

### 3.1 Browser Flow

#### Step 1: Duplicate the Default Browser Flow

1. Navigate to **Authentication → Flows**.
2. Duplicate the default Browser flow.
3. Name the duplicated flow:

   `browser-client`

#### Step 2: Configure Browser Flow Executions

Inside `browser-client`, under the Forms subflow:

1. Add the execution **Phone / Email Password Form**.
2. Place it above **Browser - Conditional 2FA**.
3. Set its requirement to `REQUIRED`.
4. Configure the execution alias:

   `phone-login-config`

#### Step 3: Configure Phone Login

| Key                  | Value         |
|----------------------|---------------|
| Phone Attribute      | `phoneNumber` |
| Default Phone Region | `NP`          |

#### Step 4: Remove Default Username Password Form

Remove the default **Username Password Form** execution.

#### Step 5: Bind Browser Flow

Navigate to **Authentication → Bind Flow**.

Set:

| Binding      | Flow             |
|--------------|------------------|
| Browser Flow | `browser-client` |

---

### 3.2 Registration Flow

A single registration flow is used for both customer and merchant clients.

Since Keycloak does not support client-level Registration Flow overrides, both custom FormActions must be configured in the same realm-level registration flow. Each FormAction independently checks the client ID and executes only for its configured client.

#### Step 1: Duplicate Default Registration Flow

1. Navigate to **Authentication → Flows**.
2. Duplicate the default Registration flow.
3. Name the duplicated flow:

   `registration-client`

#### Step 2: Configure Registration Executions

Inside `registration-client`, under the Forms subflow, add the executions in the following exact order:

| # | Execution                          | Requirement                |
|---|------------------------------------|----------------------------|
| 1 | Registration User Profile Creation | `REQUIRED` (must be first) |
| 2 | Password Validation                | `REQUIRED`                 |
| 3 | Customer Registration              | `REQUIRED`                 |
| 4 | Merchant Registration              | `REQUIRED`                 |
| 5 | Registration Page                  | `REQUIRED`                 |
| 6 | Terms & Conditions (if used)       | `REQUIRED`                 |


#### Step 3: Configure Custom Executions

**A. Customer Registration**

Configure the `customer-registration` execution with the following values:

| Key                 | Value                    |
|---------------------|--------------------------|
| `phoneAttribute`    | `phoneNumber`            |
| `defaultRegion`     | `NP`                     |
| `customerClientIds` | `ledger-customer-client` |

**B. Merchant Registration**

Configure the `merchant-registration` execution with the following values:

| Key                 | Value                    |
|---------------------|--------------------------|
| `merchantClientIds` | `ledger-merchant-client` |

> **Important:** The factory default for `merchantClientIds` is `wallet-merchant-app`. It must be overridden with `ledger-merchant-client`. Otherwise, the merchant registration action silently skips execution, and the merchant role is never granted.

#### Step 4: Bind Registration Flow

Navigate to **Authentication → Bind Flow**.

Set:

| Binding           | Flow                  |
|-------------------|-----------------------|
| Registration Flow | `registration-client` |

### 3.3 How Client-Based Self-Gating Works

Both custom FormActions are present in the same registration flow. Each action checks whether the current client ID exists in its configured client list.

#### Customer Client – `ledger-customer-client`

| Execution             | Client ID Match | Behavior                                                                                                       |
|-----------------------|-----------------|----------------------------------------------------------------------------------------------------------------|
| Merchant Registration | `false`         | Calls `context.success()` immediately. No merchant validation or role assignment.                              |
| Customer Registration | `true`          | Validates and normalizes the phone number, grants the `customer` role, and writes the `phoneNumber` attribute. |

#### Merchant Client – `ledger-merchant-client`

| Execution             | Client ID Match | Behavior                                                                                              |
|-----------------------|-----------------|-------------------------------------------------------------------------------------------------------|
| Customer Registration | `false`         | Calls `context.success()` immediately. No phone validation or customer role assignment.               |
| Merchant Registration | `true`          | Validates company, PAN, and business type; writes merchant attributes and grants the `merchant` role. |

This ensures that customer-specific and merchant-specific registration logic does not conflict, even though both clients share the same realm-level registration flow.

---

## 4. Required Actions

Navigate to **Authentication → Required Actions**.

Configure the following actions:

| Action                   | Enabled |
|--------------------------|---------|
| Delete Account           | `on`    |
| Verify Email             | `off`   |
| Verify Email Change      | `on`    |
| Unverified Email Blocker | `on`    |

---

## 5. Configuration Summary

### 5.1 Realm and Client Details

| Key                  | Value                    |
|----------------------|--------------------------|
| Realm                | `ledger-wallet-app`      |
| Customer Client ID   | `ledger-customer-client` |
| Merchant Client ID   | `ledger-merchant-client` |
| Customer Login Theme | `customer-theme-01`      |
| Merchant Login Theme | `merchant-theme-01`      |

### 5.2 Realm Roles

| Role       | Purpose                            |
|------------|------------------------------------|
| `customer` | Assigned to customer registrations |
| `merchant` | Assigned to merchant registrations |

---

## 6. Important Implementation Notes

1. Both customer and merchant clients share the same realm-level registration flow.
2. Custom FormActions must self-gate based on the current client ID.
3. Registration User Profile Creation must be the first execution.
4. Customer Registration and Merchant Registration must execute before Registration Page.
5. The `customerClientIds` configuration must contain `ledger-customer-client`.
6. The `merchantClientIds` configuration must contain `ledger-merchant-client`.
7. Both `customer` and `merchant` realm roles must exist before registration.
8. The default merchant client ID (`wallet-merchant-app`) must be overridden.
9. Registration must use `registration-client`.

---

## 7. User Profile JSON

Use the contents of `user-profile.json` when configuring:

**Realm Settings → User Profile**

Ensure all custom attributes required by customer and merchant registration are declared in the profile configuration.

