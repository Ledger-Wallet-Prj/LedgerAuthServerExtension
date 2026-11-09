# keycloak-custom-auth

Keycloak login with email OR phone number + password, and a 3-step registration
(name → email + password → phone + terms). **The email is the username**; there is no username field.
The theme `customer-theme-01` is a dark design written in plain CSS (`resources/css/auth.css`), with no build step.

## Build and deploy
```bash
mvn clean package
cp target/keycloak-custom-auth-1.0.0.jar /opt/keycloak/providers/   # not the original-*.jar
/opt/keycloak/bin/kc.sh build
/opt/keycloak/bin/kc.sh start --optimized       # or: kc.sh start-dev
```
Docker: `COPY providers/ /opt/keycloak/providers/` then `RUN /opt/keycloak/bin/kc.sh build`.
Set `keycloak.version` in `pom.xml` to the exact server/image version.

## Realm setup (Admin Console)
1. **Realm settings → Login**: User registration ON, **Email as username ON**, Remember me ON (optional).
2. **Realm settings → User profile → JSON editor**: paste `customer-profile.json`.
3. **Realm settings → Themes → Login theme**: `customer-theme-01`.
4. **Authentication → browser** → Duplicate (`browser-phone`). In its forms subflow add
   **Phone / Email Password Form** (Required), delete *Username Password Form*, then click the gear:
   Phone attribute `phoneNumber` (Default region is not needed; the page always sends `+<code><number>`).
   Action → Bind flow → Browser flow.
5. **Authentication → registration** → Duplicate (`registration-phone`). In its registration form
   subflow add **Phone Registration Validation** (Required) *below* "Registration User Profile Creation";
   gear: Phone attribute `phoneNumber`. Action → Bind flow → Registration flow.

## How the pages work
- **Login** (`login.ftl`, `login.js`): Email / Phone tabs. The script puts the email, or the phone number in
  `+E.164` form, into the hidden `username` field the authenticator reads.
- **Register** (`register.ftl`, `register.js`): the script puts country code + number into the hidden
  `phoneNumber` field. Server-side errors appear under their field; the form opens on the step that has the first one.
- **Shared**: `template.ftl` (page shell for every login page), `components.ftl` (fields, country list),
  `resources/js/auth.js` (password toggle, country dropdown), `resources/css/auth.css` (all styles).
- Country codes: edit the list at the top of `components.ftl`.
- Texts: `messages/messages_en.properties`.

## Changing styles
Edit `resources/css/auth.css`. Colors and the font are variables at the top (`:root`). Class names start with `auth-`.
Then rebuild the JAR.

## Test
- Register with `+977` + `9812345678`. Check **Users → Attributes**: `phoneNumber` = `+9779812345678`.
- Log in with the email, then with the phone number (Phone tab).
- Try an empty phone, a short phone, and a phone that is already used.

Existing users need `phoneNumber` stored in E.164 form (`+977...`) to be found at login.
Login needs JavaScript (a notice is shown otherwise).