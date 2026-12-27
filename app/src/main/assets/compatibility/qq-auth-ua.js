/* Background per-domain Mobile UA switcher for QQ OAuth hosts only. Never touches game/homepage or credentials. */
(function (root) {
  'use strict';
  const QQ_AUTH_HOSTS = new Set([
    'graph.qq.com',
    'xui.ptlogin2.qq.com',
    'ssl.ptlogin2.qq.com',
    'ui.ptlogin2.qq.com',
    'ptlogin2.qq.com',
    'openmobile.qq.com'
  ]);
  const QQ_AUTH_PATTERNS = Array.from(QQ_AUTH_HOSTS, host => 'https://' + host + '/*');
  const MOBILE_UA = 'Mozilla/5.0 (Android 14; Mobile; rv:136.0) Gecko/136.0 Firefox/136.0';

  // Default false until native confirms both user setting AND Android link handling are enabled;
  // otherwise keep Desktop UA so login cleanly falls back to QR code / password.
  let enabled = false;
  let scriptRegistration = null;
  let scriptUpdates = Promise.resolve();

  function isQqAuthRequest(rawUrl) {
    try {
      const url = new URL(rawUrl);
      if (url.protocol !== 'https:' || url.username || url.password || (url.port && url.port !== '443')) return false;
      return QQ_AUTH_HOSTS.has(url.hostname.toLowerCase());
    } catch (_) {
      return false;
    }
  }

  function rewriteQqAuthHeaders(details, isEnabled = enabled) {
    if (!isEnabled || !Array.isArray(details?.requestHeaders)) return;
    if (!isQqAuthRequest(details.url)) return;
    let found = false;
    const headers = details.requestHeaders.map(header => {
      if (header && typeof header.name === 'string' && header.name.toLowerCase() === 'user-agent') {
        found = true;
        return { name: header.name, value: MOBILE_UA };
      }
      return header;
    });
    if (!found) headers.push({ name: 'User-Agent', value: MOBILE_UA });
    return { requestHeaders: headers };
  }

  async function syncContentScript() {
    if (!root.browser?.contentScripts?.register) return;
    if (enabled && !scriptRegistration) {
      const source = await (await fetch(root.browser.runtime.getURL('qq-auth-mobile.js'))).text();
      if (!enabled) return;
      scriptRegistration = await root.browser.contentScripts.register({
        matches: QQ_AUTH_PATTERNS,
        allFrames: true,
        runAt: 'document_start',
        world: 'MAIN',
        js: [{ code: source + '\ninstallTimeCasketQqMobileNavigator(window);' }]
      });
    } else if (!enabled && scriptRegistration) {
      await scriptRegistration.unregister();
      scriptRegistration = null;
    }
  }

  function applyEnabled(nextEnabled) {
    if (typeof nextEnabled !== 'boolean') return;
    enabled = nextEnabled;
    // Native can push the same state on connect and in response to 'status'.
    // Serialize script changes and read the latest state after any pending registration.
    scriptUpdates = scriptUpdates.then(syncContentScript).catch(() => {});
  }

  if (typeof module === 'object' && module.exports) {
    module.exports = { rewriteQqAuthHeaders, isQqAuthRequest, QQ_AUTH_PATTERNS, MOBILE_UA };
  }

  if (root.browser?.webRequest?.onBeforeSendHeaders) {
    root.browser.webRequest.onBeforeSendHeaders.addListener(
      details => rewriteQqAuthHeaders(details, enabled),
      { urls: QQ_AUTH_PATTERNS },
      ['blocking', 'requestHeaders']
    );
  }

  function connectNativeWithRetry(attempt = 0) {
    if (!root.browser?.runtime?.connectNative) return;
    try {
      const port = root.browser.runtime.connectNative('time_casket_qq_auth');
      let received = false;
      port.onMessage.addListener(msg => {
        if (msg && typeof msg.enabled === 'boolean') {
          received = true;
          applyEnabled(msg.enabled);
        }
      });
      port.onDisconnect.addListener(() => {
        if (!received && attempt < 40) {
          setTimeout(() => connectNativeWithRetry(attempt + 1), 150);
        }
      });
      port.postMessage({ kind: 'status' });
    } catch (_) {
      if (attempt < 40) setTimeout(() => connectNativeWithRetry(attempt + 1), 150);
    }
  }

  connectNativeWithRetry();
})(globalThis);
