/**
 * Movix — Contact form
 * Client-side validation with accessible, translated error messages.
 * There is no backend yet: a successful submission only shows a confirmation.
 *
 * Messages are rendered through data-i18n attributes, so they are re-translated
 * automatically when the language changes.
 */
(function (Movix) {
  'use strict';

  const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;

  function setMessage(element, key) {
    if (!element) return;
    if (key) {
      element.dataset.i18n = key;
      Movix.i18n.translateElement(element);
    } else {
      delete element.dataset.i18n;
      element.textContent = '';
    }
  }

  function getErrorKey(field) {
    const value = field.value.trim();

    if (field.required && !value) {
      return field.tagName === 'SELECT' ? 'form.errorSelect' : 'form.errorRequired';
    }
    if (field.type === 'email' && value && !EMAIL_PATTERN.test(value)) {
      return 'form.errorEmail';
    }
    return null;
  }

  function validateField(field) {
    const errorKey = getErrorKey(field);
    const errorElement = document.getElementById(`${field.id}-error`);

    field.setAttribute('aria-invalid', String(Boolean(errorKey)));
    setMessage(errorElement, errorKey);
    return !errorKey;
  }

  function init() {
    const form = document.querySelector('[data-contact-form]');
    if (!form) return;

    const fields = Array.from(form.querySelectorAll('[data-validate]'));
    const status = form.querySelector('[data-form-status]');

    fields.forEach((field) => {
      field.addEventListener('blur', () => {
        if (field.value.trim() || field.getAttribute('aria-invalid') === 'true') validateField(field);
      });
      field.addEventListener('input', () => {
        if (field.getAttribute('aria-invalid') === 'true') validateField(field);
      });
      field.addEventListener('change', () => {
        if (field.getAttribute('aria-invalid') === 'true') validateField(field);
      });
    });

    form.addEventListener('submit', (event) => {
      event.preventDefault();

      const invalidFields = fields.filter((field) => !validateField(field));
      if (invalidFields.length) {
        status.classList.remove('is-success');
        setMessage(status, null);
        invalidFields[0].focus();
        return;
      }

      form.reset();
      fields.forEach((field) => field.removeAttribute('aria-invalid'));
      status.classList.add('is-success');
      setMessage(status, 'form.success');
    });
  }

  Movix.contactForm = { init };
})(window.Movix);
