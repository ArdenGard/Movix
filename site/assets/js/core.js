/**
 * Movix — Core
 * Shared namespace and small utilities used by every module.
 * All modules attach themselves to `window.Movix` so the site works when
 * opened directly from the file system (no build step, no ES modules).
 */
window.Movix = window.Movix || {};

(function (Movix) {
  'use strict';

  /** Safe wrapper around localStorage (it may throw in private mode). */
  Movix.storage = {
    get(key) {
      try {
        return window.localStorage.getItem(key);
      } catch (error) {
        return null;
      }
    },
    set(key, value) {
      try {
        window.localStorage.setItem(key, value);
      } catch (error) {
        /* Ignore: preference simply won't persist. */
      }
    },
  };

  /** Custom events used for cross-module communication. */
  Movix.events = {
    LANGUAGE_CHANGE: 'movix:languagechange',
    THEME_CHANGE: 'movix:themechange',
  };

  Movix.emit = function (name, detail) {
    document.dispatchEvent(new CustomEvent(name, { detail: detail }));
  };

  Movix.on = function (name, handler) {
    document.addEventListener(name, handler);
  };

  Movix.prefersReducedMotion = function () {
    return window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  };
})(window.Movix);
