<#macro registrationLayout bodyClass="" displayInfo=false displayMessage=true displayRequiredFields=false>
<!DOCTYPE html>
<html lang="<#if realm.internationalizationEnabled>${locale.currentLanguageTag}<#else>en</#if>">
<head>
    <meta charset="UTF-8"/>
    <meta name="viewport" content="width=device-width, initial-scale=1.0"/>
    <meta name="robots" content="noindex, nofollow"/>
    <title>${msg("loginTitle", (realm.displayName!''))}</title>
    <#if properties.styles?has_content>
        <#list properties.styles?split(' ') as style>
            <link href="${url.resourcesPath}/${style}" rel="stylesheet"/>
        </#list>
    </#if>
</head>
<body class="auth-body ${bodyClass}">
<main class="auth-main">
    <div class="auth-wrap">
        <div class="auth-card">

            <#-- Illustration -->
            <div class="auth-illustration">
                <#assign illustration = properties.authIllustration!''>
                <#if illustration?has_content>
                    <div class="auth-illustration-box">
                        <img src="<#if illustration?starts_with('http')>${illustration}<#else>${url.resourcesPath}/${illustration}</#if>" alt=""/>
                    </div>
                </#if>
            </div>

            <#-- Content -->
            <div class="auth-panel">
                <div class="auth-panel-inner">

                    <#if realm.internationalizationEnabled && locale.supported?size gt 1>
                        <div class="auth-locales">
                            <#list locale.supported as l>
                                <a href="${l.url}" class="auth-locale<#if l.languageTag == locale.currentLanguageTag> is-current</#if>">${l.label}</a>
                            </#list>
                        </div>
                    </#if>

                    <div class="auth-header">
                        <h1 id="kc-page-title" class="auth-title"><#nested "header"></h1>
                        <p class="auth-subtitle"><#nested "subtitle"></p>
                    </div>

                    <noscript>
                        <div class="auth-alert auth-alert--warning">${msg("authNoScript")}</div>
                    </noscript>

                    <#if displayMessage && message?has_content && (message.type != 'warning' || !isAppInitiatedAction??)>
                        <div role="alert" class="auth-alert auth-alert--${message.type}">
                            ${kcSanitize(message.summary)?no_esc}
                        </div>
                    </#if>

                    <#nested "form">

                    <#if auth?has_content && auth.showTryAnotherWayLink()>
                        <form id="kc-select-try-another-way-form" action="${url.loginAction}" method="post" class="auth-switch auth-switch--compact">
                            <input type="hidden" name="tryAnotherWay" value="on"/>
                            <a href="#" class="auth-link" onclick="document.forms['kc-select-try-another-way-form'].requestSubmit();return false;">${msg("doTryAnotherWay")}</a>
                        </form>
                    </#if>

                    <#nested "socialProviders">

                    <#if displayInfo>
                        <div id="kc-info" class="auth-info"><#nested "info"></div>
                    </#if>
                </div>
            </div>
        </div>
    </div>
</main>
</body>
</html>
</#macro>
