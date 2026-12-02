/**
 * Movix — Theme bootstrap
 * Loaded synchronously in <head> to apply the saved theme before the first
 * paint, preventing a flash of the wrong theme. Dark is the default.
 */
(function () {
  'use strict';

  var root = document.documentElement;
  var theme = 'dark';

  root.classList.add('js');

  try {
    if (window.localStorage.getItem('movix-theme') === 'light') {
      theme = 'light';
    }
  } catch (error) {
    /* Storage unavailable (private mode, blocked cookies): keep default. */
  }

  root.setAttribute('data-theme', theme);
})();
