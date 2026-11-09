<#-- Merchant-only form components. Imported next to the shared components.ftl, so my-theme-01 stays untouched. -->
<#import "components.ftl" as c>

<#-- Dropdown. Option labels come from the message key "authBusinessType.<value>". -->
<#macro selectField id label name options value="" placeholder="" field="">
    <div>
        <label for="${id}" class="auth-label">${label}</label>
        <select id="${id}" name="${name}" class="auth-input"
                aria-invalid="<#if field?has_content && messagesPerField.existsError(field)>true<#else>false</#if>">
            <option value="">${placeholder}</option>
            <#list options as o>
                <option value="${o}"<#if o == value> selected</#if>>${msg("authBusinessType." + o)}</option>
            </#list>
        </select>
        <@c.fieldError id field/>
    </div>
</#macro>
