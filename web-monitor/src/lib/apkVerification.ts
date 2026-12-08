export type DevicePlatform = 'ios' | 'android' | 'desktop';

export interface DeviceEnvironment {
  platform: DevicePlatform;
  label: string;
  isSafari: boolean;
  isInAppBrowser: boolean;
  isStandalone: boolean;
}

export interface ApkDownloadMeta {
  available: boolean;
  fileName: string;
  downloadUrl: string;
  isExternalUrl?: boolean;
  hostingRestriction?: string;
  buildType?: 'release' | 'debug';
  sizeBytes: number;
  sizeLabel: string;
  sha256?: string;
  versionName: string;
  packageId: string;
  builtAt?: string;
}

export function detectDeviceEnvironment(): DeviceEnvironment {
  if (typeof navigator === 'undefined' || typeof window === 'undefined') {
    return {
      platform: 'desktop',
      label: 'Desktop',
      isSafari: false,
      isInAppBrowser: false,
      isStandalone: false,
    };
  }

  const ua = navigator.userAgent || '';
  const platformStr = navigator.platform || '';
  const maxTouchPoints = navigator.maxTouchPoints || 0;

  const isIos =
    /iPad|iPhone|iPod/i.test(ua) || (platformStr === 'MacIntel' && maxTouchPoints > 1);
  const isAndroid = !isIos && /Android/i.test(ua);
  const isInAppBrowser =
    /WhatsApp|Instagram|FBAN|FBAV|FB_IAB|Line|BytedanceWebview|musical_ly|TikTok|MicroMessenger/i.test(
      ua
    );
  const isSafari =
    isIos &&
    /Safari/i.test(ua) &&
    !/CriOS|FxiOS|OPiOS|EdgiOS|DuckDuckGo|GSA/i.test(ua) &&
    !isInAppBrowser;

  const isStandalone =
    Boolean(window.matchMedia?.('(display-mode: standalone)')?.matches) ||
    Boolean((navigator as { standalone?: boolean }).standalone);

  const platform: DevicePlatform = isIos ? 'ios' : isAndroid ? 'android' : 'desktop';
  const label = isIos
    ? /iPad/i.test(ua) || (platformStr === 'MacIntel' && maxTouchPoints > 1)
      ? 'iPad (iPadOS)'
      : 'iPhone (iOS)'
    : isAndroid
    ? 'Android'
    : /Mac/i.test(platformStr || ua)
    ? 'macOS'
    : 'Windows / Desktop';

  return {
    platform,
    label,
    isSafari,
    isInAppBrowser,
    isStandalone,
  };
}

export function normalizeSha256(value?: string | null): string {
  const clean = (value || '').trim().toLowerCase();
  return /^[a-f0-9]{64}$/.test(clean) ? clean : '';
}

export async function computeSha256Hex(buffer: ArrayBuffer): Promise<string> {
  if (typeof window === 'undefined' || !window.crypto?.subtle) {
    throw new Error(
      'Web Crypto SHA-256 tidak tersedia pada koneksi non-HTTPS. Buka situs melalui HTTPS.'
    );
  }
  const digest = await window.crypto.subtle.digest('SHA-256', buffer);
  return Array.from(new Uint8Array(digest))
    .map((b) => b.toString(16).padStart(2, '0'))
    .join('');
}

export function formatBytesReadable(bytes: number): string {
  if (!Number.isFinite(bytes) || bytes <= 0) return '0 B';
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

export function shortSha256(hash: string): string {
  if (hash.length <= 18) return hash;
  return `${hash.slice(0, 12)}…${hash.slice(-12)}`;
}
