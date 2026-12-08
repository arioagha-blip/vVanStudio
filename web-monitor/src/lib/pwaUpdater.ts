export const APP_BUILD_VERSION: string =
  typeof __APP_BUILD_VERSION__ !== 'undefined' ? __APP_BUILD_VERSION__ : 'dev';

interface VersionManifest {
  version?: string;
  builtAt?: string;
}

const MIN_CHECK_INTERVAL_MS = 30_000;

export async function fetchRemoteBuildVersion(): Promise<string | null> {
  try {
    const response = await fetch(`/version.json?t=${Date.now()}`, {
      cache: 'no-store',
      headers: {
        'Cache-Control': 'no-cache, no-store, must-revalidate',
        Pragma: 'no-cache',
      },
    });
    if (!response.ok) return null;
    const data = (await response.json()) as VersionManifest;
    return typeof data.version === 'string' && data.version.trim().length > 0
      ? data.version.trim()
      : null;
  } catch {
    return null;
  }
}

export function subscribeToAppUpdates(
  onUpdateAvailable: (remoteVersion: string) => void
): () => void {
  let disposed = false;
  let lastCheckAt = 0;

  const checkForUpdates = async (force = false) => {
    if (disposed) return;
    const now = Date.now();
    if (!force && now - lastCheckAt < MIN_CHECK_INTERVAL_MS) return;
    lastCheckAt = now;

    if ('serviceWorker' in navigator) {
      try {
        const reg = await navigator.serviceWorker.getRegistration();
        if (reg) {
          if (reg.waiting) {
            onUpdateAvailable('Versi baru');
          }
          await reg.update().catch(() => undefined);
        }
      } catch {
        // Ignore service worker registration lookup failures
      }
    }

    if (APP_BUILD_VERSION === 'dev') return;
    const remoteVersion = await fetchRemoteBuildVersion();
    if (!disposed && remoteVersion && remoteVersion !== APP_BUILD_VERSION) {
      onUpdateAvailable(remoteVersion);
    }
  };

  const handleFocus = () => {
    void checkForUpdates(false);
  };

  const handleVisibilityChange = () => {
    if (document.visibilityState === 'visible') {
      void checkForUpdates(false);
    }
  };

  const hadInitialController =
    'serviceWorker' in navigator && Boolean(navigator.serviceWorker.controller);

  const handleControllerChange = () => {
    if (hadInitialController && !disposed) {
      onUpdateAvailable('Versi baru');
    }
  };

  let attachedRegistration: ServiceWorkerRegistration | null = null;
  const handleUpdateFound = () => {
    const installing = attachedRegistration?.installing;
    if (!installing) return;
    installing.addEventListener('statechange', () => {
      if (
        !disposed &&
        installing.state === 'installed' &&
        navigator.serviceWorker.controller
      ) {
        onUpdateAvailable('Versi baru');
      }
    });
  };

  if ('serviceWorker' in navigator) {
    navigator.serviceWorker.addEventListener('controllerchange', handleControllerChange);
    navigator.serviceWorker
      .getRegistration()
      .then((reg) => {
        if (!reg || disposed) return;
        attachedRegistration = reg;
        reg.addEventListener('updatefound', handleUpdateFound);
      })
      .catch(() => undefined);
  }

  window.addEventListener('focus', handleFocus);
  document.addEventListener('visibilitychange', handleVisibilityChange);

  const initialTimer = window.setTimeout(() => {
    void checkForUpdates(true);
  }, 1200);

  return () => {
    disposed = true;
    window.clearTimeout(initialTimer);
    window.removeEventListener('focus', handleFocus);
    document.removeEventListener('visibilitychange', handleVisibilityChange);
    if ('serviceWorker' in navigator) {
      navigator.serviceWorker.removeEventListener('controllerchange', handleControllerChange);
      attachedRegistration?.removeEventListener('updatefound', handleUpdateFound);
    }
  };
}

export async function forceRefreshApp(): Promise<void> {
  if ('caches' in window) {
    try {
      const keys = await caches.keys();
      await Promise.all(keys.map((key) => caches.delete(key)));
    } catch {
      // Ignore cache deletion errors
    }
  }

  if ('serviceWorker' in navigator) {
    try {
      const registrations = await navigator.serviceWorker.getRegistrations();
      await Promise.all(
        registrations.map(async (reg) => {
          reg.waiting?.postMessage({ type: 'SKIP_WAITING' });
          reg.active?.postMessage({ type: 'PURGE_ALL_CACHES' });
          await reg.update().catch(() => undefined);
        })
      );
    } catch {
      // Ignore service worker update errors
    }
  }

  const nextUrl = new URL(window.location.href);
  nextUrl.searchParams.set('v', String(Date.now()));
  window.location.replace(nextUrl.toString());
}
