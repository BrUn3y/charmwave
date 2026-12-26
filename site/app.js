// CharmWave site: scroll reveals, animated progress bars, light parallax.
(function () {
  "use strict";
  var reduced = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  // Mark reveal targets (sections' children blocks, cards, steps, items).
  var targets = document.querySelectorAll(
    ".hero-copy, .hero-watch, .section > h2, .section-lede, .card, .why, " +
    ".flow-step, .overall, .progress-list li, .road-item, .research-link, details"
  );
  targets.forEach(function (el, i) {
    el.classList.add("reveal");
    // gentle stagger within grids
    if (el.classList.contains("card") || el.classList.contains("flow-step")) {
      el.style.transitionDelay = (i % 4) * 90 + "ms";
    }
  });

  function animateBars(scope) {
    scope.querySelectorAll(".bar-fill").forEach(function (fill) {
      fill.style.width = fill.getAttribute("data-width") + "%";
    });
    scope.querySelectorAll("[data-count]").forEach(function (el) {
      var end = parseInt(el.getAttribute("data-count"), 10);
      if (reduced) { el.textContent = end; return; }
      var start = null;
      function tick(ts) {
        if (!start) start = ts;
        var p = Math.min((ts - start) / 1400, 1);
        var eased = 1 - Math.pow(1 - p, 3);
        el.textContent = Math.round(end * eased);
        if (p < 1) requestAnimationFrame(tick);
      }
      requestAnimationFrame(tick);
    });
  }

  if (!("IntersectionObserver" in window) || reduced) {
    targets.forEach(function (el) { el.classList.add("visible"); });
    animateBars(document);
    return;
  }

  var io = new IntersectionObserver(function (entries) {
    entries.forEach(function (entry) {
      if (entry.isIntersecting) {
        entry.target.classList.add("visible");
        animateBars(entry.target);
        io.unobserve(entry.target);
      }
    });
  }, { threshold: 0.15, rootMargin: "0px 0px -40px 0px" });
  targets.forEach(function (el) { io.observe(el); });

  // Light parallax on the hero watch (desktop pointers only).
  var watch = document.querySelector(".hero-watch svg");
  if (watch && window.matchMedia("(pointer: fine)").matches) {
    var ticking = false;
    window.addEventListener("scroll", function () {
      if (ticking) return;
      ticking = true;
      requestAnimationFrame(function () {
        var y = Math.min(window.scrollY, 600);
        watch.style.translate = "0 " + y * 0.06 + "px";
        ticking = false;
      });
    }, { passive: true });
  }
})();
