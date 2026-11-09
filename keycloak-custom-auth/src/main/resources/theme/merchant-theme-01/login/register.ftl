<#import "template.ftl" as layout>
<#import "components.ftl" as c>
<#import "merchant-components.ftl" as m>
<@layout.registrationLayout displayMessage=!messagesPerField.existsError('firstName','lastName','email','password','password-confirm','phoneNumber','companyName','panNumber','businessType'); section>
    <#if section = "header">
        ${msg("authRegisterTitle")}
    <#elseif section = "subtitle">
        ${msg("authRegisterSubtitle")}
    <#elseif section = "form">
        <div id="auth-i18n" hidden
             data-show-password="${msg("authShowPassword")}"
             data-hide-password="${msg("authHidePassword")}"
             data-err-first-name-required="${msg("authErrFirstNameRequired")}"
             data-err-last-name-required="${msg("authErrLastNameRequired")}"
             data-err-email-required="${msg("authErrEmailRequired")}"
             data-err-email-invalid="${msg("authErrEmailInvalid")}"
             data-err-password-required="${msg("authErrPasswordRequired")}"
             data-err-password-min="${msg("authErrPasswordMin")}"
             data-err-password-match="${msg("authErrPasswordMatch")}"
             data-err-company-required="${msg("authErrCompanyRequired")}"
             data-err-pan-required="${msg("authErrPanRequired")}"
             data-err-pan-invalid="${msg("authErrPanInvalid")}"
             data-err-business-type-required="${msg("authErrBusinessTypeRequired")}"
             data-err-phone-required="${msg("authErrPhoneRequired")}"
             data-err-phone-invalid="${msg("authErrPhoneInvalid")}"
             data-err-terms="${msg("authErrTerms")}"
             data-strength-too-weak="${msg("authStrengthTooWeak")}"
             data-strength-weak="${msg("authStrengthWeak")}"
             data-strength-fair="${msg("authStrengthFair")}"
             data-strength-good="${msg("authStrengthGood")}"
             data-strength-strong="${msg("authStrengthStrong")}"
             data-next="${msg("authNext")}"
             data-create-account="${msg("authCreateAccount")}"
             data-step="${msg("authStep")}"
             data-of="${msg("authOf")}"></div>

        <form id="kc-register-form" action="${url.registrationAction}" method="post" class="auth-stack auth-stack--lg" novalidate>
            <#-- Filled by merchant-register.js: country code + number in +E.164 form -->
            <input type="hidden" id="phoneNumber" name="phoneNumber" value="${(register.formData.phoneNumber!'')}"/>

            <#-- Step 1: name -->
            <div data-step="1" class="auth-stack">
                <@c.textField id="firstName" name="firstName" label=msg("authFirstName") value=(register.formData.firstName!'') autocomplete="given-name" placeholder="John" field="firstName"/>
                <@c.textField id="lastName" name="lastName" label=msg("authLastName") value=(register.formData.lastName!'') autocomplete="family-name" placeholder="Doe" field="lastName"/>
            </div>

            <#-- Step 2: email and password (the email is also the username) -->
            <div data-step="2" class="auth-stack is-hidden">
                <@c.textField id="email" name="email" type="email" label=msg("authEmailLabel") value=(register.formData.email!'') autocomplete="email" placeholder="john@example.com" field="email"/>

                <@c.passwordField id="password" name="password" label=msg("authPasswordLabel") autocomplete="new-password" field="password"/>

                <div class="auth-strength" id="strength" data-score="0">
                    <div class="auth-strength-head">
                        <span>${msg("authPasswordStrength")}</span>
                        <span class="auth-strength-label" id="strength-text">${msg("authStrengthTooWeak")}</span>
                    </div>
                    <div class="auth-strength-bars">
                        <div class="auth-strength-bar"></div>
                        <div class="auth-strength-bar"></div>
                        <div class="auth-strength-bar"></div>
                        <div class="auth-strength-bar"></div>
                    </div>
                    <p class="auth-hint">${msg("authPasswordRule")}</p>
                </div>

                <@c.passwordField id="password-confirm" name="password-confirm" label=msg("authConfirmPassword") autocomplete="new-password" field="password-confirm"/>
            </div>

            <#-- Step 3 (merchant only): business details -->
            <div data-step="3" class="auth-stack is-hidden">
                <@c.textField id="companyName" name="companyName" label=msg("authCompanyName") value=(register.formData.companyName!'') autocomplete="organization" placeholder="Acme Pvt. Ltd." field="companyName"/>
                <@c.textField id="panNumber" name="panNumber" label=msg("authPanNumber") value=(register.formData.panNumber!'') placeholder="123456789" field="panNumber"/>
                <@m.selectField id="businessType" name="businessType" label=msg("authBusinessType") options=(businessTypes![]) value=(register.formData.businessType!'') placeholder=msg("authSelectBusinessType") field="businessType"/>
            </div>

            <#-- Step 4: phone and terms -->
            <div data-step="4" class="auth-stack auth-stack--lg is-hidden">
                <@c.phoneField id="registerPhone" label=msg("authPhoneLabel") field="phoneNumber"/>
                <p class="auth-hint auth-hint--pull">${msg("authPhoneHint")}</p>

                <div>
                    <label class="auth-check auth-check--top">
                        <input id="terms" type="checkbox"/>
                        <span>
                            ${msg("authTerms")}
                            <a href="#" class="auth-link">${msg("authTermsLink")}</a>
                        </span>
                    </label>
                    <p class="auth-error is-hidden" data-error-for="terms"></p>
                </div>
            </div>

            <div class="auth-actions">
                <button type="button" id="prev-btn" class="auth-btn auth-btn--secondary is-hidden">${msg("authPrevious")}</button>
                <button type="submit" id="submit-btn" class="auth-btn auth-btn--primary">${msg("authNext")}</button>
            </div>
        </form>

        <div class="auth-dots" role="group" aria-label="${msg("authProgress")}">
            <div class="auth-dot is-active" data-dot></div>
            <div class="auth-dot" data-dot></div>
            <div class="auth-dot" data-dot></div>
            <div class="auth-dot" data-dot></div>
        </div>
        <p class="auth-progress" id="progress-text"></p>

        <div class="auth-switch">
            ${msg("authHaveAccount")}
            <a href="${url.loginUrl}" class="auth-link">${msg("authSignInLink")}</a>
        </div>

        <#-- Self-contained: handles 4 steps, so the shared auth.js / register.js are intentionally not loaded here. -->
        <script src="${url.resourcesPath}/js/merchant-register.js"></script>
    </#if>
</@layout.registrationLayout>
