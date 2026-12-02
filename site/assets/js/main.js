/**
 * Movix — Entry point
 * Initialises every page module once the DOM is ready.
 */
(function (Movix) {
  'use strict';

  function start() {
    Movix.i18n.init();
    Movix.theme.init();
    Movix.navigation.init();
    Movix.reveal.init();
    Movix.hierarchy.init();
    Movix.trafficSim.init();
    Movix.contactForm.init();

    document.querySelectorAll('[data-current-year]').forEach((el) => {
      el.textContent = String(new Date().getFullYear());
    });
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', start);
  } else {
    start();
  }
})(window.Movix);
