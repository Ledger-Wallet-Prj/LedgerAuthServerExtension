<#import "template.ftl" as layout>
<#import "components.ftl" as c>
<@layout.registrationLayout displayMessage=true; section>
    <#if section = "header">
        ${msg("authLoginTitle")}
    <#elseif section = "subtitle">
        ${msg("authLoginSubtitle")}
    <#elseif section = "form">
        <div id="auth-i18n" hidden
             data-show-password="${msg("authShowPassword")}"
             data-hide-password="${msg("authHidePassword")}"
             data-err-email-required="${msg("authErrEmailRequired")}"
             data-err-email-invalid="${msg("authErrEmailInvalid")}"
             data-err-phone-required="${msg("authErrPhoneRequired")}"
             data-err-phone-invalid="${msg("authErrPhoneInvalid")}"
             data-err-password-required="${msg("authErrPasswordRequired")}"
             data-sign-in="${msg("authSignIn")}"
             data-signing-in="${msg("authSigningIn")}"></div>

        <form id="kc-form-login" action="${url.loginAction}" method="post" class="auth-stack" novalidate>
            <#-- Filled by login.js: the email, or the phone number in +E.164 form -->
            <input type="hidden" id="username" name="username" value="${(login.username!'')}"/>

            <div class="auth-tabs" role="tablist" aria-label="${msg("authLoginMethod")}">
                <button type="button" class="auth-tab is-active" role="tab" data-tab="email" aria-selected="true">
                    <span class="auth-tab-label">${msg("authTabEmail")}<span class="auth-tab-underline"></span></span>
                </button>
                <button type="button" class="auth-tab" role="tab" data-tab="phone" aria-selected="false">
                    <span class="auth-tab-label">${msg("authTabPhone")}<span class="auth-tab-underline"></span></span>
                </button>
            </div>

            <div data-panel="email">
                <@c.textField id="email" label=msg("authEmailLabel") type="email" autocomplete="email" placeholder="john@example.com"/>
            </div>

            <div data-panel="phone" class="is-hidden">
                <@c.phoneField id="phone" label=msg("authPhoneLabel")/>
            </div>

            <@c.passwordField id="password" name="password" label=msg("authPasswordLabel")>
                <#if realm.resetPasswordAllowed>
                    <a href="${url.loginResetCredentialsUrl}" class="auth-link auth-link--small">${msg("authForgot")}</a>
                </#if>
            </@c.passwordField>

            <#if realm.rememberMe>
                <label class="auth-check">
                    <input id="rememberMe" name="rememberMe" type="checkbox" <#if (login.rememberMe!'') == 'on'>checked</#if>/>
                    <span>${msg("authRemember")}</span>
                </label>
            </#if>

            <button type="submit" id="submit-button" class="auth-btn auth-btn--primary auth-btn--block">
                <span data-button-text>${msg("authSignIn")}</span>
                <svg data-spinner class="auth-spinner is-hidden" xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24">
                    <circle class="track" cx="12" cy="12" r="10" stroke="currentColor" stroke-width="4"></circle>
                    <path class="head" fill="currentColor" d="M4 12a8 8 0 018-8v4a4 4 0 00-4 4H4z"></path>
                </svg>
            </button>
        </form>

        <#if realm.registrationAllowed>
            <div class="auth-switch">
                ${msg("authNoAccount")}
                <a href="${url.registrationUrl}" class="auth-link">${msg("authCreateAccountLink")}</a>
            </div>
        </#if>

        <script src="${url.resourcesPath}/js/auth.js"></script>
        <script src="${url.resourcesPath}/js/login.js"></script>
    </#if>
</@layout.registrationLayout>