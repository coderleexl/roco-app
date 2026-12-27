/* Page-world preferences only: no extension APIs, cookies, auth data or messaging. */
(function (root) {
  function configure(window) {
  'use strict';
  const page = new URL(window.location.href);
  if (page.username || page.password) return;
  const home = page.origin === 'https://17roco.qq.com' && ['/', '/default.html'].includes(page.pathname);
  const game = page.origin === 'https://web2.17roco.qq.com';
  if (!home && !game) return;
  const validQualities = ['low', 'medium', 'high'];
  const validDprCaps = [0, 1, 1.25, 1.5];
  function readStorage(key) {
    try { return window.sessionStorage?.getItem(key) ?? null; } catch (_) { return null; }
  }
  function writeStorage(key, value) {
    try { window.sessionStorage?.setItem(key, value); } catch (_) {}
  }
  function parseQuality(value) {
    return typeof value === 'string' && validQualities.includes(value) ? value : null;
  }
  function parseDprCap(value) {
    if (value === null || value === undefined || value === '') return null;
    const n = typeof value === 'number' ? value : Number(value);
    return validDprCaps.includes(n) ? n : null;
  }
  function applyDprCap(cap) {
    if (!game) return;
    try {
      const current = window.devicePixelRatio;
      if (typeof window.__timeCasketNativeDpr !== 'number' && typeof current === 'number' && Number.isFinite(current) && current > 0) {
        window.__timeCasketNativeDpr = current;
      }
      const nativeDpr = window.__timeCasketNativeDpr;
      if (typeof nativeDpr !== 'number') return;
      const effective = cap > 0 ? Math.min(nativeDpr, cap) : nativeDpr;
      Object.defineProperty(window, 'devicePixelRatio', {
        configurable: true,
        get() { return effective; }
      });
    } catch (_) { /* Keep native DPR if window property is non-configurable. */ }
  }
  // Ruffle documents autoplay:on as immediate start, muted if audio is blocked.
  // Device text in Combat has no embedded outlines. Ruffle's default embedded
  // device-font backend cannot use Android's CJK fonts; its canvas backend can.
  try {
    const player = window.RufflePlayer || (window.RufflePlayer = {});
    const config = player.config || (player.config = {});
    config.autoplay = 'on';
    // Keep automatic/explicit renderers: legacy WebGL failed the game's BitmapData.draw.
    if (game) {
      if (config.deviceFontRenderer === undefined && typeof window.OffscreenCanvas === 'function') {
        try {
          if (new window.OffscreenCanvas(1, 1).getContext('2d')) config.deviceFontRenderer = 'canvas';
        } catch (_) { /* Retain Ruffle's default when a real 2D context is unavailable. */ }
      }
      const storedQuality = parseQuality(readStorage('__tc_quality'));
      const storedDprCap = parseDprCap(readStorage('__tc_dpr_cap'));
      const storedDiag = readStorage('__tc_diag');
      const dprCap = storedDprCap ?? 1;
      const diagnostics = storedDiag === '1';
      if (config.quality === undefined) {
        config.quality = storedQuality || 'low';
      }
      const perf = { quality: storedQuality || config.quality, dprCap, diagnostics };
      window.__timeCasketPerf = perf;
      applyDprCap(dprCap);
      window.__timeCasketApplyPerf = function (quality, nextDprCap, nextDiag) {
        const q = parseQuality(quality);
        if (q) {
          perf.quality = q;
          writeStorage('__tc_quality', q);
          try {
            const p = window.RufflePlayer || (window.RufflePlayer = {});
            const c = p.config || (p.config = {});
            c.quality = q;
          } catch (_) {}
        }
        const cap = parseDprCap(nextDprCap);
        if (cap !== null) {
          perf.dprCap = cap;
          writeStorage('__tc_dpr_cap', String(cap));
          applyDprCap(cap);
        }
        if (typeof nextDiag === 'boolean' && perf.diagnostics !== nextDiag) {
          perf.diagnostics = nextDiag;
          writeStorage('__tc_diag', nextDiag ? '1' : '0');
          try { window.__timeCasketSyncTrace?.(); } catch (_) {}
        }
      };
    }
  } catch (_) { /* A page with immutable config retains its own behavior. */ }
  }
  if (typeof module === 'object' && module.exports) module.exports = configure;
  else { root.applyTimeCasketPlayerOptions = configure; configure(root); }
})(typeof window === 'object' ? window : globalThis);
