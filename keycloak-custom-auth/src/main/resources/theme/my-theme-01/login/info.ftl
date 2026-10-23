<#import "template.ftl" as layout>
<@layout.registrationLayout displayMessage=false; section>
    <#if section = "header">
        <#if messageHeader??>${messageHeader}<#else>${msg("authInfoTitle")}</#if>
    <#elseif section = "subtitle">
    <#elseif section = "form">
        <div role="alert" class="auth-alert auth-alert--${(message.type)!'info'}">${kcSanitize(message.summary)?no_esc}</div>
        <#if skipLink??>
        <#elseif pageRedirectUri?has_content>
            <a href="${pageRedirectUri}" class="auth-btn auth-btn--primary auth-btn--block">${msg("authBackToApp")}</a>
        <#elseif actionUri?has_content>
            <a href="${actionUri}" class="auth-btn auth-btn--primary auth-btn--block">${msg("authProceed")}</a>
        <#elseif (client.baseUrl)?has_content>
            <a href="${client.baseUrl}" class="auth-btn auth-btn--primary auth-btn--block">${msg("authBackToApp")}</a>
        </#if>
    </#if>
</@layout.registrationLayout>