const CACHE_VERSION = '__KASKU_BUILD_VERSION__';
const CACHE_NAME = `kasku-pwa-${CACHE_VERSION}`;
const APP_SHELL_URLS = [
  '/',
  '/index.html',
  '/manifest.webmanifest',
  '/favicon.svg',
  '/icons/icon-192.png',
  '/icons/icon-512.png',
  '/icons/apple-touch-icon-180.png',
];

const BYPASS_HOSTS = [
  'firestore.googleapis.com',
  'identitytoolkit.googleapis.com',
  'securetoken.googleapis.com',
  'www.googleapis.com',
  'accounts.google.com',
  'apis.google.com',
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => cache.addAll(APP_SHELL_URLS).catch(() => undefined))
  );
  self.skipWaiting();
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(
        keys
          .filter((key) => key !== CACHE_NAME)
          .map((oldKey) => caches.delete(oldKey))
      )
    )
  );
  self.clients.claim();
});

self.addEventListener('message', (event) => {
  const msgType = event.data && typeof event.data === 'object' ? event.data.type : '';
  if (msgType === 'SKIP_WAITING') {
    self.skipWaiting();
  }
  if (msgType === 'PURGE_ALL_CACHES') {
    event.waitUntil(
      caches.keys().then((keys) => Promise.all(keys.map((k) => caches.delete(k))))
    );
  }
});

self.addEventListener('fetch', (event) => {
  const { request } = event;
  if (request.method !== 'GET') return;

  const url = new URL(request.url);
  if (BYPASS_HOSTS.some((host) => url.hostname.includes(host))) return;
  if (url.pathname.startsWith('/__/')) return;

  // Never intercept or cache large APK installers or live metadata
  if (url.pathname.endsWith('.apk') || url.pathname === '/downloads/apk-meta.json') {
    return;
  }

  // Never cache version check or app-ads verification files
  if (url.pathname === '/version.json' || url.pathname === '/app-ads.txt') {
    event.respondWith(fetch(request, { cache: 'no-store' }));
    return;
  }

  // Network-first for HTML navigation & JS/CSS bundles to avoid stale UI state
  const isNavigation = request.mode === 'navigate';
  const isAssetBundle = /\.(js|css|html)$/i.test(url.pathname);

  if (isNavigation || isAssetBundle) {
    event.respondWith(
      fetch(request)
        .then((response) => {
          if (response && response.status === 200 && url.origin === self.location.origin) {
            const copy = response.clone();
            caches.open(CACHE_NAME).then((cache) => cache.put(request, copy));
          }
          return response;
        })
        .catch(async () => {
          const cached = await caches.match(request);
          if (cached) return cached;
          if (isNavigation) {
            const shell = await caches.match('/index.html');
            if (shell) return shell;
          }
          return new Response('KasKU sedang offline.', { status: 503 });
        })
    );
    return;
  }

  // Stale-while-revalidate for icons & static media
  if (url.origin === self.location.origin) {
    event.respondWith(
      caches.match(request).then((cached) => {
        const networkPromise = fetch(request)
          .then((response) => {
            if (response && response.status === 200) {
              const copy = response.clone();
              caches.open(CACHE_NAME).then((cache) => cache.put(request, copy));
            }
            return response;
          })
          .catch(() => cached);
        return cached || networkPromise;
      })
    );
  }
});
