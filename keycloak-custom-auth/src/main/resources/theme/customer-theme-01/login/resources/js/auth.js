/* Shared helpers for the login and registration pages. */
(function () {
  "use strict";

  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));

  const i18n = $("#auth-i18n");
  const t = (key) => (i18n && i18n.dataset[key]) || "";

  /* ---------- Errors ---------- */

  function showError(id, message) {
    const el = $('[data-error-for="' + id + '"]');
    if (el) {
      el.textContent = message;
      el.classList.remove("is-hidden");
    }
    const input = document.getElementById(id);
    if (input) input.setAttribute("aria-invalid", "true");
  }

  function clearError(id) {
    const el = $('[data-error-for="' + id + '"]');
    if (el) {
      el.textContent = "";
      el.classList.add("is-hidden");
      el.removeAttribute("data-server-error");
    }
    const input = document.getElementById(id);
    if (input) input.setAttribute("aria-invalid", "false");
  }

  /* Clear an error as soon as the user edits the field. */
  function clearOnInput(id) {
    const input = document.getElementById(id);
    if (input) input.addEventListener("input", () => clearError(id));
  }

  /* ---------- Password show / hide ---------- */

  $$("[data-toggle-password]").forEach((button) => {
    const input = document.getElementById(button.dataset.togglePassword);
    const eye = $("[data-eye]", button);
    const eyeOff = $("[data-eye-off]", button);

    button.addEventListener("click", () => {
      const reveal = input.type === "password";
      input.type = reveal ? "text" : "password";
      eye.classList.toggle("is-hidden", reveal);
      eyeOff.classList.toggle("is-hidden", !reveal);
      button.setAttribute("aria-pressed", String(reveal));
      button.setAttribute("aria-label", reveal ? t("hidePassword") : t("showPassword"));
      input.focus();
    });
  });

  /* ---------- Phone input with country code ---------- */

  function setupPhone(root) {
    const button = $("[data-cc-button]", root);
    const menu = $("[data-cc-menu]", root);
    const label = $("[data-cc-label]", root);
    const input = $("[data-phone-input]", root);
    const options = $$("[data-value]", menu);
    let code = label.textContent.trim();

    const close = () => {
      menu.classList.add("is-hidden");
      button.setAttribute("aria-expanded", "false");
    };
    const open = () => {
      menu.classList.remove("is-hidden");
      button.setAttribute("aria-expanded", "true");
    };
    const setCode = (value) => {
      code = value;
      label.textContent = value;
    };

    button.addEventListener("click", (event) => {
      event.stopPropagation();
      menu.classList.contains("is-hidden") ? open() : close();
    });

    options.forEach((option) => {
      const choose = () => {
        setCode(option.dataset.value);
        close();
        input.focus();
      };
      option.addEventListener("click", choose);
      option.addEventListener("keydown", (event) => {
        if (event.key === "Enter" || event.key === " ") {
          event.preventDefault();
          choose();
        }
      });
    });

    document.addEventListener("click", (event) => {
      if (!root.contains(event.target)) close();
    });
    root.addEventListener("keydown", (event) => {
      if (event.key === "Escape") {
        close();
        button.focus();
      }
    });

    /* Digits only, at most 15. */
    input.addEventListener("input", () => {
      input.value = input.value.replace(/\D/g, "").slice(0, 15);
    });

    return {
      input,
      digits() {
        return input.value.replace(/\D/g, "");
      },
      /* "+" + country code + national number, without a leading trunk "0". */
      e164() {
        const digits = this.digits().replace(/^0/, "");
        return digits ? code + digits : "";
      },
      /* Split a stored "+977981..." value back into code and number. */
      fill(full) {
        if (full.startsWith("+")) {
          const match = options
            .map((o) => o.dataset.value)
            .sort((a, b) => b.length - a.length)
            .find((c) => full.startsWith(c));
          if (match) {
            setCode(match);
            input.value = full.slice(match.length).replace(/\D/g, "");
            return;
          }
        }
        input.value = full.replace(/\D/g, "");
      },
    };
  }

  const phones = $$("[data-phone]").map(setupPhone);

  window.Auth = { $, $$, t, showError, clearError, clearOnInput, phones };
})();