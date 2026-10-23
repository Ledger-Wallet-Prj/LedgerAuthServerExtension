<#import "template.ftl" as layout>
<@layout.registrationLayout displayMessage=false; section>
    <#if section = "header">
        ${msg("authVerifyTitle")}
    <#elseif section = "subtitle">
        ${msg("authVerifySubtitle", (user.email!''))}
    <#elseif section = "form">
        <#if message?has_content>
            <div role="alert" class="auth-alert auth-alert--${message.type}">${kcSanitize(message.summary)?no_esc}</div>
        </#if>
        <p class="auth-hint">${msg("authVerifyNoMail")}
            <a href="${url.loginAction}" class="auth-link">${msg("authVerifyResend")}</a>
        </p>
    </#if>
</@layout.registrationLayout>