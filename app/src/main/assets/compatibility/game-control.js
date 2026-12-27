/* Isolated world: native toolbar -> current game's public Ruffle reload/audio/perf APIs. */
(function () {
  'use strict';
  const gameOrigin = window.location.origin === 'https://web2.17roco.qq.com';
  const presentationOwner = window === window.top;
  if (!gameOrigin && !(presentationOwner && window.location.origin === 'https://17roco.qq.com' &&
      ['/', '/default.html'].includes(window.location.pathname))) return;
  let port;
  try { port = browser.runtime.connectNative('time_casket_game_control'); }
  catch (_) { return; }
  let busy = false;
  let lastReady;
  let lastSignals;
  let viewRequested = false, viewActive = false, viewFailed = false;
  let desiredAudio = null;
  let desiredQuality = null;
  let callbackGeneration = 0;
  let diagnosticsEnabled = true;
  const view = createTimeCasketGameView(window);
  function reportView(active) {
    if (active === viewActive) return;
    viewActive = active; send({kind: 'game-view-state', enabled: active});
  }
  function game() {
    if (!gameOrigin) return null;
    for (const element of [...document.querySelectorAll('ruffle-object,ruffle-embed,ruffle-player')].slice(0, 4)) {
      try {
        // Firefox Xray waiver; pass no extension objects or callbacks into page code.
        const player = element.wrappedJSObject || element;
        const api = player.ruffle?.();
        if (api?.readyState !== 2 || typeof api.reload !== 'function') continue;
        const url = api.loadedConfig?.url;
        if (typeof url !== 'string' || url.length > 4096) continue;
        const movie = new URL(url, document.baseURI);
        if (movie.origin === 'https://res.17roco.qq.com' && movie.pathname === '/main.swf') return {api, element: player};
      } catch (_) { /* A frame with no ready main movie is not a reload target. */ }
    }
    return null;
  }
  function applyAudio(api) {
    if (!api || !desiredAudio) return;
    try {
      const targetVol = desiredAudio.muted ? 0 : desiredAudio.volume;
      if (typeof api.volume === 'number' || 'volume' in api) api.volume = targetVol;
    } catch (_) {}
  }
  function focusPlayer(target) {
    if (!target) return;
    try {
      const el = target.element;
      if (typeof el.focus === 'function') el.focus({preventScroll: true});
      const canvas = el.shadowRoot?.querySelector?.('canvas');
      if (canvas && typeof canvas.focus === 'function') canvas.focus({preventScroll: true});
    } catch (_) {}
  }
  function send(message) { try { port.postMessage(message); } catch (_) {} }
  function publish() {
    const target = game(), ready = !!target;
    if (viewRequested && presentationOwner) {
      const active = view.enterGame();
      if (!active) view.exit();
      reportView(active);
      if (!active && ready && !viewFailed) send({kind: 'game-view-failed'});
      viewFailed = !active && ready;
    } else { view.exit(); reportView(false); viewFailed = false; }
    if (ready !== lastReady) {
      lastReady = ready;
      send({kind: 'ready', ready});
      if (ready) applyAudio(target.api);
    }
    if (ready && diagnosticsEnabled) {
      try {
        const raw = (window.wrappedJSObject || window).__timeCasketEngineSignals;
        if (!raw) return;
        const values = {};
        for (const key of ['traceAttached', 'configsLoaded', 'loginInitialized', 'directoryRequests', 'traceErrors', 'ioErrors', 'httpErrors', 'missingSocketProxy',
          'scriptErrors', 'unsupportedFeatures', 'nullObjectErrors', 'undefinedAccessErrors', 'streamErrors', 'fontWarnings', 'bitmapDrawErrors',
          'dirWsAttempt', 'dirWsOpen', 'dirWsError', 'dirWsClose', 'statWsAttempt', 'statWsOpen', 'statWsError', 'statWsClose']) {
          const value = raw[key];
          if (Number.isInteger(value) && value >= 0 && value <= 1000) values[key] = value;
        }
        const http = (window.wrappedJSObject || window).__timeCasketHttpState;
        for (const key of ['httpBridgeAttempt', 'httpBridgeComplete', 'httpBridgeFailed', 'httpBridgeUnavailable',
          'httpBridgeProbeAttempt', 'httpBridgeProbeAccepted', 'httpBridgeProbeRejected', 'httpBridgeProbeFailed',
          'httpBridgeProbeLimited', 'httpBridgeHttpErrors']) {
          const value = http?.[key];
          if (Number.isInteger(value) && value >= 0 && value <= 1000) values[key] = value;
        }
        const signature = JSON.stringify(values);
        if (signature !== lastSignals) { lastSignals = signature; send({kind: 'signals', values}); }
      } catch (_) { /* Only validated counters cross into native diagnostics. */ }
    }
  }
  port.onMessage.addListener(message => {
    if (message?.kind === 'game-view' && typeof message.enabled === 'boolean') {
      viewRequested = message.enabled; publish(); return;
    }
    if (message?.kind === 'view-zoom' && presentationOwner) {
      if (typeof message.scale === 'number') {
        view.setZoom?.(message.scale, typeof message.panX === 'number' ? message.panX : 0, typeof message.panY === 'number' ? message.panY : 0);
      }
      return;
    }
    if (message?.kind === 'qq-callback' && presentationOwner && !gameOrigin && typeof message.url === 'string') {
      try {
        const target = new URL(message.url);
        if (target.protocol === 'https:' && target.hostname === 'ssl.ptlogin2.qq.com' &&
            target.pathname === '/jump' && !target.username && !target.password && (!target.port || target.port === '443')) {
          const generation = ++callbackGeneration;
          const applyCallback = (href, attemptsLeft) => {
            if (generation !== callbackGeneration) return;
            const frame = document.getElementById?.('mainiframe');
            const initialSrc = frame?.getAttribute?.('src');
            if (frame?.tagName === 'IFRAME' && initialSrc?.trim()) {
              frame.src = href;
              return;
            }
            if (attemptsLeft > 0 && typeof window.setTimeout === 'function') {
              window.setTimeout(() => applyCallback(href, attemptsLeft - 1), 100);
            } else send({kind: 'qq-frame-unavailable'});
          };
          applyCallback(target.href, 100);
        }
      } catch (_) {}
      return;
    }
    if (message?.kind === 'audio' && gameOrigin) {
      const muted = message.muted === true;
      const vol = typeof message.volume === 'number' && Number.isFinite(message.volume)
        ? Math.min(1, Math.max(0, message.volume)) : 1;
      desiredAudio = {muted, volume: vol};
      applyAudio(game()?.api);
      return;
    }
    if (message?.kind === 'focus' && gameOrigin) {
      focusPlayer(game());
      return;
    }
    if (message?.kind === 'perf' && gameOrigin) {
      const quality = ['low', 'medium', 'high'].includes(message.quality) ? message.quality : '';
      if (quality) desiredQuality = quality;
      const dprCap = [0, 1, 1.25, 1.5].includes(message.dprCap) ? message.dprCap : -1;
      const diag = typeof message.diagnostics === 'boolean' ? message.diagnostics : undefined;
      if (diag !== undefined) diagnosticsEnabled = diag;
      try {
        const pageWin = window.wrappedJSObject || window;
        if (typeof pageWin.__timeCasketApplyPerf === 'function') {
          pageWin.__timeCasketApplyPerf(quality, dprCap, diag);
        }
        const api = game()?.api;
        if (quality && api && api.config) {
          try { api.config.quality = quality; } catch (_) {}
        }
      } catch (_) {}
      return;
    }
    if (message?.kind !== 'reload' || busy) return;
    const api = game()?.api;
    if (!api) { send({kind: 'reload-unavailable'}); publish(); return; }
    busy = true;
    try {
      // Ruffle 0.7.1 reloads with loadedConfig as the final override, including
      // the previous quality. Change only that scalar on the validated main movie.
      if (desiredQuality) {
        const loaded = api.loadedConfig;
        if (loaded.quality !== desiredQuality) loaded.quality = desiredQuality;
      }
      Promise.resolve(api.reload()).then(() => {
        busy = false; send({kind: 'reloaded'}); publish();
      }, () => { busy = false; send({kind: 'reload-failed'}); publish(); });
    } catch (_) { busy = false; send({kind: 'reload-failed'}); }
  });
  const timer = window.setInterval(publish, 500);
  function stop() { callbackGeneration++; window.clearInterval(timer); view.exit(); }
  port.onDisconnect.addListener(stop);
  window.addEventListener('pagehide', () => { stop(); port.disconnect(); }, {once: true});
  publish();
})();
