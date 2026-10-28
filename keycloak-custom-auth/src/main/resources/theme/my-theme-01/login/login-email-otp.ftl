<#import "template.ftl" as layout>
<#import "components.ftl" as c>
<@layout.registrationLayout displayMessage=true; section>
    <#if section = "header">
        ${msg("authOtpTitle")}
    <#elseif section = "subtitle">
        ${msg("authOtpSubtitle", email)}
    <#elseif section = "form">
        <form id="kc-otp-form" action="${url.loginAction}" method="post" class="auth-stack" novalidate>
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
            <a href="${url.loginUrl}" class="auth-link">${msg("authOtpResend")}</a>
        </div>
    </#if>
</@layout.registrationLayout>