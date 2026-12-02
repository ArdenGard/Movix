/**
 * Movix — Theme switcher (dark / light). Dark is the default.
 * The initial theme is applied early by theme-init.js; this module wires the
 * toggle button, persists the choice and notifies other modules.
 */
(function (Movix) {
  'use strict';

  const STORAGE_KEY = 'movix-theme';
  const META_COLORS = { dark: '#0A0F1C', light: '#F7F9FC' };

  function getTheme() {
    return document.documentElement.dataset.theme === 'light' ? 'light' : 'dark';
  }

  function updateToggles(theme) {
    const labelKey = theme === 'dark' ? 'theme.toLight' : 'theme.toDark';

    document.querySelectorAll('[data-theme-toggle]').forEach((button) => {
      button.dataset.i18nAttr = `aria-label:${labelKey};title:${labelKey}`;
      if (Movix.i18n) Movix.i18n.translateElement(button);
    });
  }

  function applyTheme(theme) {
    document.documentElement.dataset.theme = theme;

    const metaColor = document.querySelector('meta[name="theme-color"]');
    if (metaColor) metaColor.setAttribute('content', META_COLORS[theme]);

    updateToggles(theme);
    Movix.emit(Movix.events.THEME_CHANGE, { theme });
  }

  function setTheme(theme) {
    applyTheme(theme === 'light' ? 'light' : 'dark');
    Movix.storage.set(STORAGE_KEY, getTheme());
  }

  function toggleTheme() {
    setTheme(getTheme() === 'dark' ? 'light' : 'dark');
  }

  function init() {
    document.querySelectorAll('[data-theme-toggle]').forEach((button) => {
      button.addEventListener('click', toggleTheme);
    });
    applyTheme(getTheme());
  }

  Movix.theme = { init, getTheme, setTheme, toggleTheme };
})(window.Movix);
