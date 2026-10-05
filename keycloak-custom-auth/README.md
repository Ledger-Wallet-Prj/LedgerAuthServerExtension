# keycloak-custom-auth

Login with email OR phone number + password; registration with username, email, phone number,
first/last name and password. Includes a styled login theme (`my-theme-01`).

## Build and deploy

```bash
mvn clean package
cp target/keycloak-custom-auth-1.0.0.jar /opt/keycloak/providers/   # not the original-*.jar
/opt/keycloak/bin/kc.sh build
/opt/keycloak/bin/kc.sh start --optimized       # or: kc.sh start-dev
```

Docker: `COPY providers/ /opt/keycloak/providers/` then `RUN /opt/keycloak/bin/kc.sh build`.
Set `keycloak.version` in pom.xml to the exact server/image version.

## Realm setup (Admin Console)

1. **Realm settings → Login**: User registration ON, **Email as username OFF**.
2. **Realm settings → User profile → JSON editor**: paste `user-profile.json`.
3. **Realm settings → Themes → Login theme**: `my-theme-01`.
4. **Authentication → browser** → Duplicate (`browser-phone`). In its forms subflow add **Phone / Email Password Form**
   (Required), delete *Username Password Form*, then click the gear:
   Phone attribute `phoneNumber`, Default region `NP`. Action → Bind flow → Browser flow.
5. **Authentication → registration** → Duplicate (`registration-phone`). In its registration form
   subflow add **Phone Registration Validation** (Required) *below* "Registration User Profile Creation";
   gear: Phone attribute `phoneNumber`, Default region `NP`. Action → Bind flow → Registration flow.

## Test

- Register with `+9779812345678` (or `9812345678` with region NP). Check **Users → Attributes**:
  `phoneNumber` must be `+9779812345678`.
- Log in with the email, then with the phone number. The username is not accepted at login.
- Try an empty phone, `123`, and an already used phone to see the field messages.

Existing users need `phoneNumber` stored in E.164 form (`+977...`) to be found at login.