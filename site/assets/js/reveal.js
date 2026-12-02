/**
 * Movix — Reveal on scroll
 * Elements marked with [data-reveal] fade in once when they enter the viewport.
 * Content is fully visible without JavaScript or with reduced motion.
 */
(function (Movix) {
  'use strict';

  function init() {
    const elements = document.querySelectorAll('[data-reveal]');
    if (!elements.length) return;

    if (!('IntersectionObserver' in window) || Movix.prefersReducedMotion()) {
      elements.forEach((el) => el.classList.add('is-visible'));
      return;
    }

    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (!entry.isIntersecting) return;
          entry.target.classList.add('is-visible');
          observer.unobserve(entry.target);
        });
      },
      { rootMargin: '0px 0px -8% 0px', threshold: 0.12 }
    );

    elements.forEach((el) => observer.observe(el));
  }

  Movix.reveal = { init };
})(window.Movix);
