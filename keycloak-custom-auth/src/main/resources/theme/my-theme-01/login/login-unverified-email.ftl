<#import "template.ftl" as layout>
<@layout.registrationLayout displayMessage=true; section>
    <#if section = "header">
        ${msg("emailNotVerifiedTitle")}
    <#elseif section = "subtitle">
        ${msg("emailNotVerifiedMessage", email)}
    <#elseif section = "form">
        <form id="kc-unverified-email-form" action="${url.loginAction}" method="post" class="auth-stack" novalidate>
            <div>
                <label for="otp" class="auth-label">${msg("authOtpLabel")}</label>
                <input type="text"
                       id="otp"
                       name="otp"
                       class="auth-input"
                       inputmode="numeric"
                       autocomplete="one-time-code"
                       maxlength="6"
                       placeholder="••••••"
                       required
                       autofocus
                       aria-invalid="<#if message?has_content && message.type = 'error'>true<#else>false</#if>"/>
                <p class="auth-hint">${msg("authOtpHint")}</p>
            </div>

            <div class="auth-actions">
                <button type="submit" class="auth-btn auth-btn--primary auth-btn--block">
                    ${msg("authOtpVerify")}
                </button>
            </div>
        </form>

        <div class="auth-switch">
            ${msg("authOtpNoCode")}
            <form action="${url.loginAction}" method="post" style="display: inline;">
                <button type="submit" name="resend" value="true" class="auth-link"
                        style="background: none; border: none; padding: 0; cursor: pointer;">
                    ${msg("authOtpResend")}
                </button>
            </form>
        </div>
    </#if>
</@layout.registrationLayout>