<#-- Country codes offered in the phone selector. Add or remove entries here. -->
<#assign countries = [
    {"name": "Nepal", "code": "+977"},
    {"name": "France", "code": "+33"},
    {"name": "Germany", "code": "+49"},
    {"name": "Spain", "code": "+34"},
    {"name": "USA", "code": "+1"}
]>

<#-- Error line under a field. Shows a server-side message when `field` has one. -->
<#macro fieldError id field="">
    <#local serverError = "">
    <#if field?has_content && messagesPerField.existsError(field)>
        <#local serverError = messagesPerField.get(field)>
    </#if>
    <p data-error-for="${id}" class="auth-error<#if !serverError?has_content> is-hidden</#if>"<#if serverError?has_content> data-server-error</#if>><#if serverError?has_content>${kcSanitize(serverError)?no_esc}</#if></p>
</#macro>

<#macro textField id label name="" type="text" value="" autocomplete="" placeholder="" field="" autofocus=false>
    <div>
        <label for="${id}" class="auth-label">${label}</label>
        <input type="${type}" id="${id}"<#if name?has_content> name="${name}"</#if> value="${value}" placeholder="${placeholder}"<#if autocomplete?has_content> autocomplete="${autocomplete}"</#if><#if autofocus> autofocus</#if>
               class="auth-input" aria-invalid="<#if field?has_content && messagesPerField.existsError(field)>true<#else>false</#if>"/>
        <@fieldError id field/>
    </div>
</#macro>

<#-- Password input with show/hide button. Nested content goes next to the label. -->
<#macro passwordField id label name="" autocomplete="current-password" field="">
    <div>
        <div class="auth-label-row">
            <label for="${id}" class="auth-label">${label}</label>
            <#nested>
        </div>
        <div class="auth-password">
            <input type="password" id="${id}"<#if name?has_content> name="${name}"</#if> placeholder="••••••••" autocomplete="${autocomplete}"
                   class="auth-input auth-input--password" aria-invalid="<#if field?has_content && messagesPerField.existsError(field)>true<#else>false</#if>"/>
            <button type="button" class="auth-toggle" data-toggle-password="${id}" aria-label="${msg("authShowPassword")}" aria-pressed="false">
                <svg data-eye class="auth-icon" xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" stroke-width="1.8" stroke="currentColor">
                    <path stroke-linecap="round" stroke-linejoin="round" d="M2.036 12.322a1.012 1.012 0 0 1 0-.644C3.423 7.51 7.36 4.5 12 4.5c4.638 0 8.573 3.007 9.963 7.178.07.21.07.438 0 .648C20.573 16.49 16.638 19.5 12 19.5c-4.638 0-8.573-3.007-9.964-7.178Z"/>
                    <path stroke-linecap="round" stroke-linejoin="round" d="M15 12a3 3 0 1 1-6 0 3 3 0 0 1 6 0Z"/>
                </svg>
                <svg data-eye-off class="auth-icon is-hidden" xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" stroke-width="1.8" stroke="currentColor">
                    <path stroke-linecap="round" stroke-linejoin="round" d="M3.98 8.223A10.477 10.477 0 0 0 2.036 12.322a1.012 1.012 0 0 0 0 .644C3.423 17.49 7.36 20.5 12 20.5c1.61 0 3.13-.37 4.482-1.03"/>
                    <path stroke-linecap="round" stroke-linejoin="round" d="M6.228 6.228A10.451 10.451 0 0 1 12 4.5c4.638 0 8.573 3.007 9.963 7.178.07.21.07.438 0 .648a10.5 10.5 0 0 1-4.132 5.084"/>
                    <path stroke-linecap="round" stroke-linejoin="round" d="M6.228 6.228 3 3m3.228 3.228 4.944 4.944m5.096 5.096L21 21m-4.732-4.732A3 3 0 0 1 9.757 9.757"/>
                </svg>
            </button>
        </div>
        <@fieldError id field/>
    </div>
</#macro>

<#-- Country-code dropdown + national number. The page script builds the E.164 value. -->
<#macro phoneField id label field="" defaultCode="+977">
    <div data-phone>
        <label for="${id}" class="auth-label">${label}</label>
        <div class="auth-phone-field">
            <div class="auth-phone-prefix">
                <button type="button" class="auth-cc-button" data-cc-button aria-haspopup="listbox" aria-expanded="false">
                    <span data-cc-label>${defaultCode}</span>
                    <svg class="auth-icon auth-icon--sm" xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" stroke-width="1.8" stroke="currentColor">
                        <path stroke-linecap="round" stroke-linejoin="round" d="m19.5 8.25-7.5 7.5-7.5-7.5"/>
                    </svg>
                </button>
                <div class="auth-cc-divider"></div>
                <div class="auth-cc-menu is-hidden" data-cc-menu>
                    <ul role="listbox">
                        <#list countries as country>
                            <li role="option" tabindex="0" class="auth-cc-option" data-value="${country.code}">${country.name} (${country.code})</li>
                        </#list>
                    </ul>
                </div>
            </div>
            <input type="tel" id="${id}" data-phone-input placeholder="324 456 2323" autocomplete="tel-national" inputmode="numeric" maxlength="15"
                   class="auth-input auth-input--phone" aria-invalid="<#if field?has_content && messagesPerField.existsError(field)>true<#else>false</#if>"/>
        </div>
        <@fieldError id field/>
    </div>
</#macro>