/**
 * Movix — Header & navigation
 * - Adds a background to the sticky header after scrolling
 * - Mobile menu (open/close, Escape key, focus return, scroll lock)
 * - Scroll-spy: highlights the nav link of the section in view
 */
(function (Movix) {
  'use strict';

  const DESKTOP_QUERY = '(min-width: 1101px)';

  function setupScrolledState(header) {
    const update = () => header.classList.toggle('is-scrolled', window.scrollY > 8);
    update();
    window.addEventListener('scroll', update, { passive: true });
  }

  function setupMobileMenu(header) {
    const toggle = header.querySelector('[data-nav-toggle]');
    const nav = header.querySelector('[data-nav]');
    if (!toggle || !nav) return;

    const setOpen = (open, { returnFocus = false } = {}) => {
      header.classList.toggle('is-nav-open', open);
      document.body.classList.toggle('has-nav-open', open);
      toggle.setAttribute('aria-expanded', String(open));
      toggle.dataset.i18nAttr = `aria-label:${open ? 'nav.menuClose' : 'nav.menuOpen'}`;
      Movix.i18n.translateElement(toggle);
      if (!open && returnFocus) toggle.focus();
    };

    toggle.addEventListener('click', () => {
      setOpen(toggle.getAttribute('aria-expanded') !== 'true');
    });

    nav.addEventListener('click', (event) => {
      if (event.target.closest('a')) setOpen(false);
    });

    document.addEventListener('keydown', (event) => {
      if (event.key === 'Escape' && header.classList.contains('is-nav-open')) {
        setOpen(false, { returnFocus: true });
      }
    });

    window.matchMedia(DESKTOP_QUERY).addEventListener('change', (event) => {
      if (event.matches) setOpen(false);
    });
  }

  function setupScrollSpy(header) {
    const links = Array.from(header.querySelectorAll('.site-nav__link[href^="#"]'));
    if (!links.length || !('IntersectionObserver' in window)) return;

    const linkById = new Map(links.map((link) => [link.getAttribute('href').slice(1), link]));
    const sections = Array.from(linkById.keys())
      .map((id) => document.getElementById(id))
      .filter(Boolean);

    const setActive = (id) => {
      links.forEach((link) => {
        const active = link === linkById.get(id);
        link.classList.toggle('is-active', active);
        if (active) link.setAttribute('aria-current', 'location');
        else link.removeAttribute('aria-current');
      });
    };

    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) setActive(entry.target.id);
        });
      },
      { rootMargin: '-45% 0px -50% 0px' }
    );

    sections.forEach((section) => observer.observe(section));
  }

  function init() {
    const header = document.querySelector('[data-header]');
    if (!header) return;

    setupScrolledState(header);
    setupMobileMenu(header);
    setupScrollSpy(header);
  }

  Movix.navigation = { init };
})(window.Movix);
