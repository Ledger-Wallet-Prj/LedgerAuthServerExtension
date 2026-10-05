<#import "template.ftl" as layout>
<#macro fieldError name>
    <#if messagesPerField.existsError(name)>
        <span class="field-error" role="alert">${kcSanitize(messagesPerField.get(name))?no_esc}</span>
    </#if>
</#macro>
<@layout.registrationLayout displayMessage=!messagesPerField.existsError('username','email','phoneNumber','firstName','lastName','password','password-confirm'); section>
    <#if section = "header">
        ${msg("authRegisterTitle")}
    <#elseif section = "form">
        <p class="auth-sub">${msg("authRegisterSubtitle")}</p>

        <form id="kc-register-form" action="${url.registrationAction}" method="post" novalidate>
            <div class="${properties.kcFormGroupClass!}">
                <label for="username">${msg("username")}</label>
                <input id="username" name="username" type="text" autofocus
                       value="${(register.formData.username!'')}" autocomplete="username"
                       autocapitalize="none" spellcheck="false"
                       aria-invalid="<#if messagesPerField.existsError('username')>true<#else>false</#if>"/>
                <@fieldError "username"/>
            </div>

            <div class="${properties.kcFormGroupClass!}">
                <label for="email">${msg("email")}</label>
                <input id="email" name="email" type="email"
                       value="${(register.formData.email!'')}" autocomplete="email"
                       aria-invalid="<#if messagesPerField.existsError('email')>true<#else>false</#if>"/>
                <@fieldError "email"/>
            </div>

            <div class="${properties.kcFormGroupClass!}">
                <label for="phoneNumber">${msg("phoneNumber")}</label>
                <input id="phoneNumber" name="phoneNumber" type="tel"
                       value="${(register.formData.phoneNumber!'')}" autocomplete="tel"
                       placeholder="+9779812345678"
                       aria-invalid="<#if messagesPerField.existsError('phoneNumber')>true<#else>false</#if>"/>
                <@fieldError "phoneNumber"/>
                <span class="hint">${msg("authPhoneHint")}</span>
            </div>

            <div class="row-2">
                <div class="${properties.kcFormGroupClass!}">
                    <label for="firstName">${msg("firstName")}</label>
                    <input id="firstName" name="firstName" type="text"
                           value="${(register.formData.firstName!'')}" autocomplete="given-name"
                           aria-invalid="<#if messagesPerField.existsError('firstName')>true<#else>false</#if>"/>
                    <@fieldError "firstName"/>
                </div>
                <div class="${properties.kcFormGroupClass!}">
                    <label for="lastName">${msg("lastName")}</label>
                    <input id="lastName" name="lastName" type="text"
                           value="${(register.formData.lastName!'')}" autocomplete="family-name"
                           aria-invalid="<#if messagesPerField.existsError('lastName')>true<#else>false</#if>"/>
                    <@fieldError "lastName"/>
                </div>
            </div>

            <div class="${properties.kcFormGroupClass!}">
                <label for="password">${msg("password")}</label>
                <input id="password" name="password" type="password" autocomplete="new-password"
                       aria-invalid="<#if messagesPerField.existsError('password')>true<#else>false</#if>"/>
                <@fieldError "password"/>
            </div>

            <div class="${properties.kcFormGroupClass!}">
                <label for="password-confirm">${msg("passwordConfirm")}</label>
                <input id="password-confirm" name="password-confirm" type="password"
                       autocomplete="new-password"
                       aria-invalid="<#if messagesPerField.existsError('password-confirm')>true<#else>false</#if>"/>
                <@fieldError "password-confirm"/>
            </div>

            <input name="register" type="submit"
                   class="${properties.kcButtonClass!} ${properties.kcButtonPrimaryClass!} ${properties.kcButtonBlockClass!}"
                   value="${msg("authCreateAccount")}"/>
        </form>

        <p class="auth-switch">${msg("authHaveAccount")}
            <a href="${url.loginUrl}">${msg("authLogin")}</a></p>
    </#if>
</@layout.registrationLayout>