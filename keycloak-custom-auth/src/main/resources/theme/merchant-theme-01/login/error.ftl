<#import "template.ftl" as layout>
<@layout.registrationLayout displayMessage=false; section>
    <#if section = "header">
        ${msg("authErrorTitle")}
    <#elseif section = "subtitle">
    <#elseif section = "form">
        <div role="alert" class="auth-alert auth-alert--error">${kcSanitize(message.summary)?no_esc}</div>
        <#if (client.baseUrl)?has_content>
            <a href="${client.baseUrl}" class="auth-link">${msg("authBackToApp")}</a>
        </#if>
    </#if>
</@layout.registrationLayout>