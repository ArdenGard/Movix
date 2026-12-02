/**
 * Movix — Internationalisation (PT / EN)
 *
 * Usage in HTML:
 *   data-i18n="key"                 → replaces textContent
 *   data-i18n-html="key"            → replaces innerHTML (trusted dictionary strings only)
 *   data-i18n-attr="attr:key;..."   → sets one or more attributes
 *
 * Dictionaries live in assets/js/locales/*.js (Movix.locales.<lang>).
 */
(function (Movix) {
  'use strict';

  const STORAGE_KEY = 'movix-lang';
  const DEFAULT_LANG = 'pt';
  const HTML_LANG = { pt: 'pt-BR', en: 'en' };
  const OG_LOCALE = { pt: 'pt_BR', en: 'en_US' };
  const SELECTOR = '[data-i18n], [data-i18n-html], [data-i18n-attr]';

  let current = DEFAULT_LANG;

  function isSupported(lang) {
    return Boolean(HTML_LANG[lang] && Movix.locales && Movix.locales[lang]);
  }

  /** Returns the translation for `key`, falling back to the default language. */
  function t(key) {
    const locales = Movix.locales || {};
    const value = (locales[current] || {})[key];
    if (value !== undefined) return value;

    const fallback = (locales[DEFAULT_LANG] || {})[key];
    if (fallback !== undefined) return fallback;

    console.warn('[Movix i18n] Missing translation key:', key);
    return key;
  }

  function translateElement(el) {
    const { i18n, i18nHtml, i18nAttr } = el.dataset;

    if (i18n) el.textContent = t(i18n);
    if (i18nHtml) el.innerHTML = t(i18nHtml);

    if (i18nAttr) {
      i18nAttr.split(';').forEach((pair) => {
        const [attr, key] = pair.split(':').map((part) => part && part.trim());
        if (attr && key) el.setAttribute(attr, t(key));
      });
    }
  }

  function translatePage(root) {
    (root || document).querySelectorAll(SELECTOR).forEach(translateElement);
  }

  function setMeta(selector, value) {
    const meta = document.querySelector(selector);
    if (meta) meta.setAttribute('content', value);
  }

  function updateDocumentMeta() {
    document.title = t('meta.title');
    setMeta('meta[name="description"]', t('meta.description'));
    setMeta('meta[property="og:title"]', t('meta.title'));
    setMeta('meta[property="og:description"]', t('meta.description'));
    setMeta('meta[property="og:locale"]', OG_LOCALE[current]);
  }

  function updateSwitchers() {
    document.querySelectorAll('[data-lang-option]').forEach((button) => {
      button.setAttribute('aria-pressed', String(button.dataset.langOption === current));
    });
  }

  function setLanguage(lang, options) {
    const persist = !options || options.persist !== false;

    current = isSupported(lang) ? lang : DEFAULT_LANG;
    document.documentElement.lang = HTML_LANG[current];

    translatePage();
    updateDocumentMeta();
    updateSwitchers();

    if (persist) Movix.storage.set(STORAGE_KEY, current);
    Movix.emit(Movix.events.LANGUAGE_CHANGE, { lang: current, locale: HTML_LANG[current] });
  }

  function init() {
    document.querySelectorAll('[data-lang-option]').forEach((button) => {
      button.addEventListener('click', () => {
        if (button.dataset.langOption !== current) setLanguage(button.dataset.langOption);
      });
    });

    setLanguage(Movix.storage.get(STORAGE_KEY) || DEFAULT_LANG, { persist: false });
  }

  Movix.i18n = {
    init,
    t,
    setLanguage,
    translateElement,
    getLanguage: () => current,
    getLocale: () => HTML_LANG[current],
  };
})(window.Movix);
