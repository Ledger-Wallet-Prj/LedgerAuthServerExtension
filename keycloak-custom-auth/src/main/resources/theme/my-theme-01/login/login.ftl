<#import "template.ftl" as layout>
<@layout.registrationLayout displayMessage=true; section>
    <#if section = "header">
        ${msg("authLoginTitle")}
    <#elseif section = "form">
        <p class="auth-sub">${msg("authLoginSubtitle")}</p>

        <form id="kc-form-login" action="${url.loginAction}" method="post" novalidate>
            <div class="${properties.kcFormGroupClass!}">
                <label for="username">${msg("authIdentifier")}</label>
                <input tabindex="1" id="username" name="username"
                       value="${(login.username!'')}" type="text" autofocus
                       autocomplete="username" autocapitalize="none" spellcheck="false"
                       placeholder="${msg("authIdentifierPlaceholder")}"
                       <#if message?has_content && message.type = 'error'>aria-invalid="true"</#if>/>
                <span class="hint">${msg("authIdentifierHint")}</span>
            </div>

            <div class="${properties.kcFormGroupClass!}">
                <div class="label-row">
                    <label for="password">${msg("password")}</label>
                    <#if realm.resetPasswordAllowed>
                        <a tabindex="5" href="${url.loginResetCredentialsUrl}">${msg("doForgotPassword")}</a>
                    </#if>
                </div>
                <input tabindex="2" id="password" name="password" type="password"
                       autocomplete="current-password"/>
            </div>

            <input tabindex="3" id="kc-login" name="login" type="submit"
                   class="${properties.kcButtonClass!} ${properties.kcButtonPrimaryClass!} ${properties.kcButtonBlockClass!}"
                   value="${msg("authLogin")}"/>
        </form>

        <#if realm.registrationAllowed>
            <p class="auth-switch">${msg("authNoAccount")}
                <a tabindex="4" href="${url.registrationUrl}">${msg("authSignUp")}</a></p>
        </#if>
    </#if>
</@layout.registrationLayout>
