(function () {
  "use strict";

  const A = window.Auth;
  const form = document.getElementById("kc-form-login");
  if (!form) return;

  const username = document.getElementById("username");
  const emailInput = document.getElementById("email");
  const passwordInput = document.getElementById("password");
  const phone = A.phones[0];
  const submitButton = document.getElementById("submit-button");
  const buttonText = A.$("[data-button-text]", submitButton);
  const spinner = A.$("[data-spinner]", submitButton);
  const tabs = A.$$("[data-tab]");
  const panels = A.$$("[data-panel]");
  const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

  let method = "email";

  function setMethod(next, focus) {
    method = next;

    tabs.forEach((tab) => {
      const active = tab.dataset.tab === next;
      tab.setAttribute("aria-selected", String(active));
      tab.classList.toggle("is-active", active);
    });

    panels.forEach((panel) => panel.classList.toggle("is-hidden", panel.dataset.panel !== next));

    A.clearError("email");
    A.clearError(phone.input.id);

    if (focus) (next === "email" ? emailInput : phone.input).focus();
  }

  tabs.forEach((tab) => tab.addEventListener("click", () => setMethod(tab.dataset.tab, true)));

  A.clearOnInput("email");
  A.clearOnInput(phone.input.id);
  A.clearOnInput("password");

  /* After a failed login, restore what the user typed. */
  const previous = username.value.trim();
  if (previous.startsWith("+")) {
    phone.fill(previous);
    setMethod("phone", false);
    phone.input.focus();
  } else {
    emailInput.value = previous;
    setMethod("email", false);
    emailInput.focus();
  }

  function setLoading(loading) {
    submitButton.disabled = loading;
    spinner.classList.toggle("is-hidden", !loading);
    buttonText.textContent = loading ? A.t("signingIn") : A.t("signIn");
  }

  form.addEventListener("submit", (event) => {
    let valid = true;

    if (method === "email") {
      const value = emailInput.value.trim();
      if (!value) {
        A.showError("email", A.t("errEmailRequired"));
        valid = false;
      } else if (!EMAIL.test(value)) {
        A.showError("email", A.t("errEmailInvalid"));
        valid = false;
      }
    } else {
      const length = phone.digits().length;
      if (!length) {
        A.showError(phone.input.id, A.t("errPhoneRequired"));
        valid = false;
      } else if (length < 6 || length > 15) {
        A.showError(phone.input.id, A.t("errPhoneInvalid"));
        valid = false;
      }
    }

    if (!passwordInput.value) {
      A.showError("password", A.t("errPasswordRequired"));
      valid = false;
    }

    if (!valid) {
      event.preventDefault();
      return;
    }

    username.value = method === "email" ? emailInput.value.trim() : phone.e164();
    setLoading(true);
  });

  /* Restore the button when the user comes back with the browser's back button. */
  window.addEventListener("pageshow", () => setLoading(false));
})();