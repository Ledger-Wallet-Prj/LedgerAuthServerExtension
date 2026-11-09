1. Manage Realms -> Create Realm

2. Create Client
   - General Settings
      - Client type: OpenID Connect
      - Client ID: ledger-customer-client
      - Name: Ledger Customer Wallet Client
   - General config: 
     - Client authentication: on
     - Authentication flow: Standard flow + Service account roles
     - Require PKCE: on
     - PKCE Method: S256
   - Access Settings:
     - Valid redirect URIs:
        - http://localhost:5173/auth/callback
        - https://www.keycloak.org/app/
     - Valid post logout redirect URIs
        - http://localhost:5173/
     - Web origins
        - http://localhost:5173
        - https://www.keycloak.org
   - Login Settings
     - Login theme: customer-theme-01
     - Consent required: off
     
3. Realm Settings
   1. Goto Login Tab
      1. Login screen customization
          1. User Registration: on
      2. Email settings
         1. Email as username: on 
         2. Login with email: on  
         3. Duplicate emails: off 
         4. Verify email: on
      3. User info settings
         1. Edit username: off
   2. Email Tab
      - From: sender email
      - Host: smtp.gmail.com
      - Port: 587
      - Enable StartTLS
      - Password
   3. Themes Tab
      - Email theme: customer-theme-01
      - Account theme: keycloak.v3
      - Admin theme: keycloak.v2
   4. Email Tab
      - Event listeners: webhook, email, jboss-logging
   5. User Profile Tab
      - Copy user-profile.json
      
4. Authentication
    1. Flows
        1. Browser flow
            - Duplicate default browser flow: Name - browser-customer
            - browser-customer forms flow > add execution
            - new execution: Phone / Email Password form above "browser-customer Browser - Conditional 2FA"
            - Phone / Email Password Form config:
              - alias: phone-login-config
              - Phone attribute: phoneNumber
              - Default phone region: NP
            - remove default "Username Password Form"
            - bind flow "Browser Flow"
        2. Registration flow
           - Duplicate default registration flow: Name - registration-client
           - registration-client forms flow > add execution
           - Registration User Profile Creation - Required (must be first)
           - Password Validation - Required
           - Phone Registration Validation - Required
           - Merchant Registration - Required
           - bind flow "Registration Flow"
      2. Required Actions
       - Delete Account: on
       - Verify Email: off
       - Verify Email Change: on
       - Unverified Email Blocker: on

5. Client Scopes
   1. Go to Clients → ledger-merchant-client → Client scopes → ledger-merchant-client-dedicated → Mappers.
   2. Click Add mapper → By configuration → User Attribute.
   3. Add the merchant specific attributes (companyName, panNumber, businessType).
   4. Add to userinfo: Must be enabled.