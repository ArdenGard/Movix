/**
 * Movix — Hierarchy diagram (Vision section)
 * Selecting / hovering a level card highlights the matching row of nodes in
 * the SVG diagram.
 */
(function (Movix) {
  'use strict';

  function init() {
    const root = document.querySelector('[data-hierarchy]');
    if (!root) return;

    const diagram = root.querySelector('[data-hierarchy-diagram]');
    const triggers = Array.from(root.querySelectorAll('[data-level-trigger]'));
    const groups = diagram ? Array.from(diagram.querySelectorAll('[data-level]')) : [];
    let selected = '1';

    const highlight = (level) => {
      groups.forEach((group) => group.classList.toggle('is-active', group.dataset.level === level));
      triggers.forEach((trigger) =>
        trigger.classList.toggle('is-highlighted', trigger.dataset.levelTrigger === level)
      );
    };

    const select = (level) => {
      selected = level;
      triggers.forEach((trigger) =>
        trigger.setAttribute('aria-pressed', String(trigger.dataset.levelTrigger === level))
      );
      highlight(level);
    };

    triggers.forEach((trigger) => {
      const level = trigger.dataset.levelTrigger;
      trigger.addEventListener('click', () => select(level));
      trigger.addEventListener('mouseenter', () => highlight(level));
      trigger.addEventListener('mouseleave', () => highlight(selected));
    });

    select(selected);
  }

  Movix.hierarchy = { init };
})(window.Movix);
