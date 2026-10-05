(function () {
  "use strict";

  const A = window.Auth;
  const form = document.getElementById("kc-register-form");
  if (!form) return;

  const steps = A.$$("[data-step]", form);
  const dots = A.$$("[data-dot]");
  const total = steps.length;
  const prevButton = document.getElementById("prev-btn");
  const nextButton = document.getElementById("submit-btn");
  const progressText = document.getElementById("progress-text");

  const firstName = document.getElementById("firstName");
  const lastName = document.getElementById("lastName");
  const email = document.getElementById("email");
  const password = document.getElementById("password");
  const confirm = document.getElementById("password-confirm");
  const terms = document.getElementById("terms");
  const phoneHidden = document.getElementById("phoneNumber");
  const phone = A.phones[0];
  const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

  /* ---------- Password strength ---------- */

  const strengthBox = document.getElementById("strength");
  const strengthText = document.getElementById("strength-text");
  const labels = ["strengthTooWeak", "strengthWeak", "strengthFair", "strengthGood", "strengthStrong"];

  function strengthScore(value) {
    if (!value) return 0;
    let points = 0;
    if (value.length >= 8) points++;
    if (value.length >= 12) points++;
    if (/[a-z]/.test(value)) points++;
    if (/[A-Z]/.test(value)) points++;
    if (/[0-9]/.test(value)) points++;
    if (/[^A-Za-z0-9]/.test(value)) points++;
    if (points <= 2) return 1;
    if (points <= 4) return 2;
    return points === 5 ? 3 : 4;
  }

  function updateStrength() {
    const score = strengthScore(password.value);
    strengthBox.dataset.score = String(score); /* colors are set in auth.css */
    strengthText.textContent = A.t(labels[score]);
  }

  /* ---------- Validation ---------- */

  function check(condition, id, messageKey) {
    if (condition) {
      A.clearError(id);
      return true;
    }
    A.showError(id, A.t(messageKey));
    return false;
  }

  function validateMatch() {
    return check(confirm.value !== "" && confirm.value === password.value, "password-confirm", "errPasswordMatch");
  }

  function validateStep(step) {
    if (step === 1) {
      return [
        check(firstName.value.trim() !== "", "firstName", "errFirstNameRequired"),
        check(lastName.value.trim() !== "", "lastName", "errLastNameRequired"),
      ].every(Boolean);
    }

    if (step === 2) {
      const emailValue = email.value.trim();
      const emailOk = emailValue
        ? check(EMAIL.test(emailValue), "email", "errEmailInvalid")
        : check(false, "email", "errEmailRequired");

      const passwordOk = password.value
        ? check(password.value.length >= 8, "password", "errPasswordMin")
        : check(false, "password", "errPasswordRequired");

      return [emailOk, passwordOk, validateMatch()].every(Boolean);
    }

    const length = phone.digits().length;
    const phoneOk = length
      ? check(length >= 6 && length <= 15, phone.input.id, "errPhoneInvalid")
      : check(false, phone.input.id, "errPhoneRequired");

    return [phoneOk, check(terms.checked, "terms", "errTerms")].every(Boolean);
  }

  /* ---------- Steps ---------- */

  let current = 1;

  function showStep(step, focus) {
    current = step;

    steps.forEach((el) => el.classList.toggle("is-hidden", Number(el.dataset.step) !== step));

    dots.forEach((dot, index) => dot.classList.toggle("is-active", index + 1 === step));

    prevButton.classList.toggle("is-hidden", step === 1);
    nextButton.textContent = step === total ? A.t("createAccount") : A.t("next");
    progressText.textContent = A.t("step") + " " + step + " " + A.t("of") + " " + total;

    if (focus) {
      const first = A.$("input:not([type=hidden]):not([type=checkbox]), [data-phone-input]", steps[step - 1]);
      if (first) first.focus();
    }
  }

  prevButton.addEventListener("click", () => {
    if (current > 1) showStep(current - 1, true);
  });

  form.addEventListener("submit", (event) => {
    if (!validateStep(current)) {
      event.preventDefault();
      return;
    }

    if (current < total) {
      event.preventDefault();
      showStep(current + 1, true);
      return;
    }

    phoneHidden.value = phone.e164();
    nextButton.disabled = true;
  });

  /* ---------- Wiring ---------- */

  ["firstName", "lastName", "email", "password", "password-confirm", phone.input.id].forEach(A.clearOnInput);
  terms.addEventListener("change", () => terms.checked && A.clearError("terms"));
  password.addEventListener("input", () => {
    updateStrength();
    if (confirm.value) validateMatch();
  });
  confirm.addEventListener("input", () => confirm.value && validateMatch());

  if (phoneHidden.value) phone.fill(phoneHidden.value);

  /* Open on the step that holds the first server-side error. */
  const serverError = A.$("[data-server-error]");
  const errorStep = serverError && serverError.closest("[data-step]");
  showStep(errorStep ? Number(errorStep.dataset.step) : 1, false);
  updateStrength();

  window.addEventListener("pageshow", () => {
    nextButton.disabled = false;
  });
})();