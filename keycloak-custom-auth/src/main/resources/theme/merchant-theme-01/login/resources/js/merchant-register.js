/*
 * Merchant registration: 4-step form (name / email+password / business / phone+terms).
 * Self-contained: password toggle, strength meter, country-code dropdown, stepper and validation.
 * Server messages (data-server-error) are kept and the wizard opens on the step that has one.
 */
(function () {
    'use strict';

    var form = document.getElementById('kc-register-form');
    if (!form) return;

    var i18n = (document.getElementById('auth-i18n') || {}).dataset || {};
    function t(key, fallback) { return i18n[key] || fallback || ''; }
    function $(id) { return document.getElementById(id); }
    function val(id) { var el = $(id); return el ? el.value.trim() : ''; }

    var steps = Array.prototype.slice.call(form.querySelectorAll('[data-step]'));
    var dots = Array.prototype.slice.call(document.querySelectorAll('[data-dot]'));
    var prevBtn = $('prev-btn');
    var submitBtn = $('submit-btn');
    var progress = $('progress-text');
    var total = steps.length;
    var current = 1;

    var EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    var MIN_PASSWORD = 8;

    // ---- errors -------------------------------------------------------------------------------

    function setError(id, message) {
        var el = form.querySelector('[data-error-for="' + id + '"]');
        var input = $(id);
        if (el) {
            el.textContent = message || '';
            el.removeAttribute('data-server-error');
            el.classList.toggle('is-hidden', !message);
        }
        if (input) input.setAttribute('aria-invalid', message ? 'true' : 'false');
    }

    // ---- stepper ------------------------------------------------------------------------------

    function show(n) {
        current = n;
        steps.forEach(function (step, i) { step.classList.toggle('is-hidden', i !== n - 1); });
        dots.forEach(function (dot, i) { dot.classList.toggle('is-active', i < n); });
        prevBtn.classList.toggle('is-hidden', n === 1);
        submitBtn.textContent = n === total ? t('createAccount', 'Create account') : t('next', 'Next');
        if (progress) progress.textContent = t('step', 'Step') + ' ' + n + ' ' + t('of', 'of') + ' ' + total;

        var first = steps[n - 1].querySelector('input:not([type=hidden]), select');
        if (first) first.focus();
    }

    // ---- password toggle + strength -----------------------------------------------------------

    Array.prototype.forEach.call(form.querySelectorAll('[data-toggle-password]'), function (btn) {
        btn.addEventListener('click', function () {
            var input = $(btn.getAttribute('data-toggle-password'));
            if (!input) return;
            var reveal = input.type === 'password';
            input.type = reveal ? 'text' : 'password';
            btn.setAttribute('aria-pressed', reveal ? 'true' : 'false');
            btn.setAttribute('aria-label', reveal ? t('hidePassword', 'Hide password') : t('showPassword', 'Show password'));
            var eye = btn.querySelector('[data-eye]');
            var eyeOff = btn.querySelector('[data-eye-off]');
            if (eye) eye.classList.toggle('is-hidden', reveal);
            if (eyeOff) eyeOff.classList.toggle('is-hidden', !reveal);
        });
    });

    function passwordScore(p) {
        if (!p) return 0;
        var s = 0;
        if (p.length >= MIN_PASSWORD) s++;
        if (/[a-z]/.test(p) && /[A-Z]/.test(p)) s++;
        if (/\d/.test(p)) s++;
        if (/[^A-Za-z0-9]/.test(p)) s++;
        if (p.length < MIN_PASSWORD) s = Math.min(s, 1);
        return s;
    }

    var strengthBox = $('strength');
    var strengthText = $('strength-text');
    var strengthLabels = [
        t('strengthTooWeak', 'Too weak'), t('strengthWeak', 'Weak'), t('strengthFair', 'Fair'),
        t('strengthGood', 'Good'), t('strengthStrong', 'Strong')
    ];

    function updateStrength() {
        if (!strengthBox) return;
        var score = passwordScore($('password').value);
        strengthBox.setAttribute('data-score', String(score));
        if (strengthText) strengthText.textContent = strengthLabels[score];
        Array.prototype.forEach.call(strengthBox.querySelectorAll('.auth-strength-bar'), function (bar, i) {
            bar.classList.toggle('is-active', i < score);
        });
    }
    $('password').addEventListener('input', updateStrength);

    // ---- phone: country code dropdown + national number -------------------------------------

    var phoneWrap = form.querySelector('[data-phone]');
    var phoneInput = form.querySelector('[data-phone-input]');
    var phoneHidden = $('phoneNumber');
    var ccBtn = phoneWrap.querySelector('[data-cc-button]');
    var ccLabel = phoneWrap.querySelector('[data-cc-label]');
    var ccMenu = phoneWrap.querySelector('[data-cc-menu]');
    var ccOptions = Array.prototype.slice.call(phoneWrap.querySelectorAll('.auth-cc-option'));

    function setMenu(open) {
        ccMenu.classList.toggle('is-hidden', !open);
        ccBtn.setAttribute('aria-expanded', open ? 'true' : 'false');
    }

    function chooseCode(option) {
        ccLabel.textContent = option.getAttribute('data-value');
        setMenu(false);
        phoneInput.focus();
    }

    ccBtn.addEventListener('click', function (e) {
        e.stopPropagation();
        setMenu(ccMenu.classList.contains('is-hidden'));
    });
    ccOptions.forEach(function (option) {
        option.addEventListener('click', function () { chooseCode(option); });
        option.addEventListener('keydown', function (e) {
            if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); chooseCode(option); }
        });
    });
    document.addEventListener('click', function (e) { if (!phoneWrap.contains(e.target)) setMenu(false); });
    document.addEventListener('keydown', function (e) { if (e.key === 'Escape') setMenu(false); });

    phoneInput.addEventListener('input', function () {
        phoneInput.value = phoneInput.value.replace(/\D/g, '');
    });

    function nationalDigits() {
        return phoneInput.value.replace(/\D/g, '').replace(/^0+/, '');
    }

    function buildPhone() {
        var digits = nationalDigits();
        phoneHidden.value = digits ? ccLabel.textContent.trim() + digits : '';
    }

    // Re-render after a server error: split the stored +E.164 value back into code + number.
    (function restorePhone() {
        var stored = phoneHidden.value;
        if (!stored || stored.charAt(0) !== '+') return;
        var codes = ccOptions.map(function (o) { return o.getAttribute('data-value'); })
            .sort(function (a, b) { return b.length - a.length; });
        for (var i = 0; i < codes.length; i++) {
            if (stored.indexOf(codes[i]) === 0) {
                ccLabel.textContent = codes[i];
                phoneInput.value = stored.slice(codes[i].length);
                return;
            }
        }
        phoneInput.value = stored.replace(/\D/g, '');
    })();

    // ---- validation ---------------------------------------------------------------------------

    function validateStep(n) {
        var ok = true;
        function check(id, message) {
            if (message) { setError(id, message); ok = false; } else { setError(id, ''); }
        }

        if (n === 1) {
            check('firstName', val('firstName') ? '' : t('errFirstNameRequired', 'First name is required.'));
            check('lastName', val('lastName') ? '' : t('errLastNameRequired', 'Last name is required.'));
        } else if (n === 2) {
            var email = val('email');
            check('email', !email ? t('errEmailRequired', 'Email is required.')
                : !EMAIL_RE.test(email) ? t('errEmailInvalid', 'Enter a valid email.') : '');

            var password = $('password').value;
            check('password', !password ? t('errPasswordRequired', 'Password is required.')
                : password.length < MIN_PASSWORD ? t('errPasswordMin', 'Password is too short.') : '');

            check('password-confirm', $('password-confirm').value !== password
                ? t('errPasswordMatch', 'Passwords do not match.') : '');
        } else if (n === 3) {
            check('companyName', val('companyName') ? '' : t('errCompanyRequired', 'Company name is required.'));

            var pan = val('panNumber').replace(/\s+/g, '');
            check('panNumber', !pan ? t('errPanRequired', 'PAN number is required.')
                : !/^\d{9}$/.test(pan) ? t('errPanInvalid', 'PAN must be 9 digits.') : '');

            check('businessType', val('businessType') ? '' : t('errBusinessTypeRequired', 'Please select a business type.'));
        } else if (n === 4) {
            var digits = nationalDigits();
            check(phoneInput.id, !digits ? t('errPhoneRequired', 'Phone number is required.')
                : (digits.length < 6 || digits.length > 14) ? t('errPhoneInvalid', 'Enter a valid phone number.') : '');

            check('terms', $('terms').checked ? '' : t('errTerms', 'You must accept the terms.'));
        }

        if (!ok) {
            var bad = steps[n - 1].querySelector('[aria-invalid="true"]');
            if (bad) bad.focus();
        }
        return ok;
    }

    // Clear an error as soon as the field is edited.
    function clearOnEdit(e) {
        if (e.target && e.target.id) setError(e.target.id, '');
    }
    form.addEventListener('input', clearOnEdit);
    form.addEventListener('change', clearOnEdit);

    // ---- navigation ---------------------------------------------------------------------------

    prevBtn.addEventListener('click', function () {
        if (current > 1) show(current - 1);
    });

    form.addEventListener('submit', function (e) {
        if (!validateStep(current)) { e.preventDefault(); return; }
        if (current < total) { e.preventDefault(); show(current + 1); return; }
        buildPhone();
        submitBtn.disabled = true;     // avoid a double submit
    });

    // ---- start --------------------------------------------------------------------------------

    updateStrength();

    // After a server-side failure, open on the first step that has a server error.
    var serverError = form.querySelector('[data-server-error]');
    var start = 1;
    if (serverError) {
        var stepEl = serverError.closest('[data-step]');
        var idx = steps.indexOf(stepEl);
        if (idx >= 0) start = idx + 1;
    }
    show(start);
})();
