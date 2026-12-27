/* Page-world Mobile UA shim strictly scoped to QQ OAuth hosts so Mobile QQ one-tap auth appears. */
(function (root) {
  'use strict';
  const ALLOWED_HOSTS = new Set([
    'graph.qq.com',
    'xui.ptlogin2.qq.com',
    'ssl.ptlogin2.qq.com',
    'ui.ptlogin2.qq.com',
    'ptlogin2.qq.com',
    'openmobile.qq.com'
  ]);
  const MOBILE_UA = 'Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36';

  function installQqMobileNavigator(win) {
    try {
      const url = new URL(win.location.href);
      if (url.protocol !== 'https:' || url.username || url.password || (url.port && url.port !== '443')) return false;
      if (!ALLOWED_HOSTS.has(url.hostname.toLowerCase())) return false;
      const nav = win.navigator;
      if (!nav) return false;
      const define = (key, value) => {
        try { Object.defineProperty(nav, key, { configurable: true, get: () => value }); } catch (_) {}
      };
      define('userAgent', MOBILE_UA);
      define('platform', 'Linux armv81');
      define('maxTouchPoints', 5);
      return true;
    } catch (_) {
      return false;
    }
  }

  if (typeof module === 'object' && module.exports) {
    module.exports = { installQqMobileNavigator, ALLOWED_HOSTS, MOBILE_UA };
  } else {
    root.installTimeCasketQqMobileNavigator = installQqMobileNavigator;
  }
})(typeof window === 'object' ? window : globalThis);
