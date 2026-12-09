import { deleteApp, getApps, initializeApp, type FirebaseApp, type FirebaseOptions } from 'firebase/app';
import { getFirestore, type Firestore } from 'firebase/firestore';

export const FIRESTORE_DB_ID = 'ai-studio-android-kaskelas-f3a49f51-0a0a-4c83-ad93-1e2cf4f95293';
const LOCAL_CONFIG_STORAGE_KEY = 'kasku_firebase_web_config';

export const DEFAULT_KASKU_FIREBASE_META = {
  projectId: __KASKU_DEFAULT_FIREBASE_CONFIG__?.projectId || 'gen-lang-client-0505445186',
  authDomain:
    __KASKU_DEFAULT_FIREBASE_CONFIG__?.authDomain || 'gen-lang-client-0505445186.firebaseapp.com',
  storageBucket:
    __KASKU_DEFAULT_FIREBASE_CONFIG__?.storageBucket ||
    'gen-lang-client-0505445186.firebasestorage.app',
  messagingSenderId: __KASKU_DEFAULT_FIREBASE_CONFIG__?.messagingSenderId || '611636169558',
} as const;

declare global {
  interface Window {
    KASKU_FIREBASE_CONFIG?: Partial<FirebaseOptions>;
  }
}

export function isValidFirebaseConfig(cfg: unknown): cfg is FirebaseOptions {
  if (!cfg || typeof cfg !== 'object') return false;
  const candidate = cfg as Partial<FirebaseOptions>;
  return Boolean(
    typeof candidate.apiKey === 'string' &&
      candidate.apiKey.trim().length >= 10 &&
      typeof candidate.projectId === 'string' &&
      candidate.projectId.trim().length > 0
  );
}

function withDefaultFirebaseMeta(candidate: Partial<FirebaseOptions> | null | undefined): FirebaseOptions | null {
  if (!candidate || typeof candidate !== 'object') return null;
  const normalized: Partial<FirebaseOptions> = {
    apiKey: candidate.apiKey?.trim(),
    authDomain: candidate.authDomain?.trim() || DEFAULT_KASKU_FIREBASE_META.authDomain,
    projectId: candidate.projectId?.trim() || DEFAULT_KASKU_FIREBASE_META.projectId,
    storageBucket: candidate.storageBucket?.trim() || DEFAULT_KASKU_FIREBASE_META.storageBucket,
    messagingSenderId:
      candidate.messagingSenderId?.trim() || DEFAULT_KASKU_FIREBASE_META.messagingSenderId,
    ...(candidate.appId?.trim() ? { appId: candidate.appId.trim() } : {}),
    ...(candidate.measurementId?.trim() ? { measurementId: candidate.measurementId.trim() } : {}),
  };
  return isValidFirebaseConfig(normalized) ? normalized : null;
}

export function parseFirebaseConfigInput(raw: string): FirebaseOptions | null {
  const trimmed = raw.trim();
  if (!trimmed) return null;

  try {
    const parsedJson: unknown = JSON.parse(trimmed);
    if (parsedJson && typeof parsedJson === 'object') {
      const normalized = withDefaultFirebaseMeta(parsedJson as Partial<FirebaseOptions>);
      if (normalized) return normalized;
    }
  } catch {
    // Fall back to safe JS snippet extraction below
  }

  const allowedKeys = [
    'apiKey',
    'authDomain',
    'projectId',
    'storageBucket',
    'messagingSenderId',
    'appId',
    'measurementId',
  ] as const;
  type AllowedKey = (typeof allowedKeys)[number];

  const extracted: Partial<Record<AllowedKey, string>> = {};
  for (const key of allowedKeys) {
    const pattern = new RegExp(
      `(?:["']?${key}["']?)\\s*:\\s*(?:"([^"\\r\\n]+)"|'([^'\\r\\n]+)'|\`([^\`\\r\\n]+)\`)`,
      'i'
    );
    const match = trimmed.match(pattern);
    const val = match?.[1] ?? match?.[2] ?? match?.[3];
    if (val && val.trim()) {
      extracted[key] = val.trim();
    }
  }

  return withDefaultFirebaseMeta(extracted);
}

function readEnvFirebaseConfig(): FirebaseOptions | null {
  const rawEnvConfig = import.meta.env.VITE_FIREBASE_CONFIG;
  if (rawEnvConfig) {
    const parsed = parseFirebaseConfigInput(rawEnvConfig);
    if (parsed) return parsed;
  }

  const apiKey = import.meta.env.VITE_FIREBASE_API_KEY?.trim();
  if (apiKey) {
    return withDefaultFirebaseMeta({
      apiKey,
      ...(import.meta.env.VITE_FIREBASE_APP_ID?.trim()
        ? { appId: import.meta.env.VITE_FIREBASE_APP_ID.trim() }
        : {}),
      authDomain: import.meta.env.VITE_FIREBASE_AUTH_DOMAIN,
      projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID,
      storageBucket: import.meta.env.VITE_FIREBASE_STORAGE_BUCKET,
      messagingSenderId: import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID,
    });
  }

  return null;
}

export function getStoredLocalFirebaseConfig(): FirebaseOptions | null {
  try {
    const saved = localStorage.getItem(LOCAL_CONFIG_STORAGE_KEY);
    if (saved) {
      return parseFirebaseConfigInput(saved);
    }
  } catch {
    // Ignore malformed stored config
  }
  return null;
}

function isFirebaseHostedOrigin(): boolean {
  if (typeof window === 'undefined') return false;
  const host = window.location.hostname.toLowerCase();
  return host.endsWith('.web.app') || host.endsWith('.firebaseapp.com');
}

export function resolveFirebaseConfigSync(): FirebaseOptions | null {
  const windowConfig = withDefaultFirebaseMeta(window.KASKU_FIREBASE_CONFIG);
  if (windowConfig) return windowConfig;

  const envConfig = readEnvFirebaseConfig();
  if (envConfig) return envConfig;

  const localConfig = getStoredLocalFirebaseConfig();
  if (localConfig) return localConfig;

  return withDefaultFirebaseMeta(__KASKU_DEFAULT_FIREBASE_CONFIG__);
}

export async function resolveFirebaseConfig(): Promise<FirebaseOptions | null> {
  if (isFirebaseHostedOrigin()) {
    try {
      const res = await fetch('/__/firebase/init.json', { cache: 'no-store' });
      if (res.ok) {
        const json: unknown = await res.json();
        if (isValidFirebaseConfig(json)) return json;
      }
    } catch {
      // Fall back below
    }
  }

  return resolveFirebaseConfigSync();
}

let cachedApp: FirebaseApp | null = null;
let cachedDb: Firestore | null = null;

export function saveLocalFirebaseConfig(config: FirebaseOptions): void {
  localStorage.setItem(LOCAL_CONFIG_STORAGE_KEY, JSON.stringify(config));
  const prev = cachedApp;
  cachedApp = null;
  cachedDb = null;
  if (prev) void deleteApp(prev).catch(() => undefined);
}

export function clearLocalFirebaseConfig(): void {
  localStorage.removeItem(LOCAL_CONFIG_STORAGE_KEY);
  const prev = cachedApp;
  cachedApp = null;
  cachedDb = null;
  if (prev) void deleteApp(prev).catch(() => undefined);
}

async function ensureFirebaseApp(): Promise<FirebaseApp | null> {
  if (cachedApp) return cachedApp;
  const config = await resolveFirebaseConfig();
  if (!config) return null;
  cachedApp = getApps().length > 0 ? getApps()[0] : initializeApp(config);
  return cachedApp;
}

export async function getKasFirestore(): Promise<Firestore | null> {
  if (cachedDb) return cachedDb;
  const app = await ensureFirebaseApp();
  if (!app) return null;
  cachedDb = getFirestore(app, FIRESTORE_DB_ID);
  return cachedDb;
}
