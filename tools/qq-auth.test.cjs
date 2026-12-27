const { test } = require('node:test');
const assert = require('node:assert/strict');
const { rewriteQqAuthHeaders, QQ_AUTH_PATTERNS, MOBILE_UA } = require('../app/src/main/assets/compatibility/qq-auth-ua.js');
const { installQqMobileNavigator } = require('../app/src/main/assets/compatibility/qq-auth-mobile.js');

test('QQ auth UA rewriter modifies only exact HTTPS QQ OAuth hosts when enabled', () => {
  const input = {
    url: 'https://xui.ptlogin2.qq.com/cgi-bin/xlogin?appid=716027609',
    requestHeaders: [
      { name: 'User-Agent', value: 'Mozilla/5.0 (X11; Linux x86_64; rv:158.0) Gecko/20100101 Firefox/158.0' },
      { name: 'Cookie', value: 'keep=1' }
    ]
  };
  const out = rewriteQqAuthHeaders(input, true);
  assert.equal(out.requestHeaders[0].value, MOBILE_UA);
  assert.equal(out.requestHeaders[1].value, 'keep=1');
  assert.equal(rewriteQqAuthHeaders(input, false), undefined);

  for (const untouched of [
    'https://17roco.qq.com/',
    'https://web2.17roco.qq.com/game',
    'https://res.17roco.qq.com/main.swf',
    'http://graph.qq.com/oauth2.0/authorize',
    'https://graph.qq.com:8443/oauth2.0/authorize',
    'https://user:pass@graph.qq.com/oauth2.0/authorize',
    'https://graph.qq.com.evil.example/'
  ]) {
    assert.equal(rewriteQqAuthHeaders({ ...input, url: untouched }, true), undefined, untouched);
  }
});

test('QQ mobile navigator shim applies only on exact QQ OAuth origins and manifest grants exact permissions', () => {
  const nav = { userAgent: 'Desktop', platform: 'Linux x86_64', maxTouchPoints: 0 };
  const ok = installQqMobileNavigator({ location: { href: 'https://graph.qq.com/oauth2.0/authorize' }, navigator: nav });
  assert.equal(ok, true);
  assert.equal(nav.userAgent, MOBILE_UA);
  assert(!MOBILE_UA.includes('Chrome'), 'Mobile UA must avoid Chrome to prevent googlechrome:// callback hijack');
  assert(MOBILE_UA.includes('Android') && MOBILE_UA.includes('Firefox'));
  assert.equal(nav.platform, 'Linux armv81');
  assert.equal(nav.maxTouchPoints, 5);

  const gameNav = { userAgent: 'Desktop', platform: 'Linux x86_64', maxTouchPoints: 0 };
  assert.equal(installQqMobileNavigator({ location: { href: 'https://17roco.qq.com/' }, navigator: gameNav }), false);
  assert.equal(installQqMobileNavigator({ location: { href: 'https://web2.17roco.qq.com/' }, navigator: gameNav }), false);
  assert.equal(gameNav.userAgent, 'Desktop');

  const manifest = require('../app/src/main/assets/compatibility/manifest.json');
  for (const pattern of QQ_AUTH_PATTERNS) assert(manifest.permissions.includes(pattern), pattern);
  assert(manifest.background.scripts.includes('qq-auth-ua.js'));
});
