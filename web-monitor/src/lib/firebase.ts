import { deleteApp, getApps, initializeApp, type FirebaseApp, type FirebaseOptions } from 'firebase/app';
import {
  getAuth,
  getRedirectResult,
  GoogleAuthProvider,
  onAuthStateChanged,
  signInWithPopup,
  signInWithRedirect,
  signOut,
  type Auth,
  type Unsubscribe,
  type User,
} from 'firebase/auth';
import {
  collection,
  doc,
  getDoc,
  getFirestore,
  onSnapshot,
  query,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
  type Firestore,
} from 'firebase/firestore';
import type {
  LiveClassRoom,
  LiveExpense,
  LiveIncome,
  LiveMember,
  LivePayment,
  LivePaymentConfirmation,
  LivePeriod,
  LiveQrisSubmission,
  LiveReminder,
} from '../types/kasku';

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

/**
 * Accepts either strict JSON (`{"apiKey":"...", ...}`) OR the raw JavaScript snippet copied
 * directly from Firebase Console (`const firebaseConfig = { apiKey: "...", ... };`).
 */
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
  if (windowConfig) {
    return windowConfig;
  }

  const envConfig = readEnvFirebaseConfig();
  if (envConfig) {
    return envConfig;
  }

  const localConfig = getStoredLocalFirebaseConfig();
  if (localConfig) {
    return localConfig;
  }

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

function resetCachedFirebaseInstances(): void {
  const prevApp = cachedApp;
  cachedApp = null;
  cachedDb = null;
  cachedAuth = null;
  redirectCheckDone = false;
  if (prevApp) {
    void deleteApp(prevApp).catch(() => undefined);
  }
}

export function saveLocalFirebaseConfig(config: FirebaseOptions): void {
  localStorage.setItem(LOCAL_CONFIG_STORAGE_KEY, JSON.stringify(config));
  resetCachedFirebaseInstances();
}

export function clearLocalFirebaseConfig(): void {
  localStorage.removeItem(LOCAL_CONFIG_STORAGE_KEY);
  resetCachedFirebaseInstances();
}

let cachedApp: FirebaseApp | null = null;
let cachedDb: Firestore | null = null;
let cachedAuth: Auth | null = null;
let redirectCheckDone = false;

function ensureFirebaseAppSync(): FirebaseApp | null {
  if (cachedApp) return cachedApp;
  const config = resolveFirebaseConfigSync();
  if (!config) return null;
  cachedApp = getApps().length > 0 ? getApps()[0] : initializeApp(config);
  return cachedApp;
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

export async function getKasAuth(): Promise<Auth | null> {
  if (!cachedAuth) {
    const app = await ensureFirebaseApp();
    if (!app) return null;
    cachedAuth = getAuth(app);
  }
  if (!redirectCheckDone) {
    redirectCheckDone = true;
    try {
      await getRedirectResult(cachedAuth);
    } catch {
      // Ignore empty redirect state
    }
  }
  return cachedAuth;
}

function getKasAuthSync(): Auth | null {
  if (cachedAuth) return cachedAuth;
  const app = ensureFirebaseAppSync();
  if (!app) return null;
  cachedAuth = getAuth(app);
  return cachedAuth;
}

export async function subscribeAuthState(cb: (user: User | null) => void): Promise<Unsubscribe> {
  const auth = await getKasAuth();
  if (!auth) {
    cb(null);
    return () => undefined;
  }
  return onAuthStateChanged(auth, cb);
}

export function formatFirebaseAuthError(err: unknown): string {
  const code =
    typeof err === 'object' && err !== null && 'code' in err
      ? String((err as { code?: unknown }).code)
      : '';
  const rawMessage = err instanceof Error ? err.message : String(err || '');
  const host = typeof window !== 'undefined' ? window.location.hostname : 'domain ini';

  if (code === 'auth/unauthorized-domain') {
    return `Domain "${host}" belum masuk di Authorized domains Firebase. Buka Firebase Console -> Authentication -> Settings -> Authorized domains -> Add domain -> masukkan "${host}". (${code})`;
  }
  if (code === 'auth/operation-not-allowed') {
    return `Provider Google belum disimpan aktif di Firebase Authentication. Buka Sign-in method -> Google -> aktifkan, pilih Project support email, lalu klik Save. (${code})`;
  }
  if (
    code.includes('requests-from-referer') ||
    rawMessage.includes('HTTP_REFERER_BLOCKED') ||
    rawMessage.includes('requests-from-referer')
  ) {
    return `API Key Firebase saat ini dibatasi oleh Google Cloud Console sehingga menolak website "${host}". Buka Google Cloud Console -> APIs & Services -> Credentials -> klik API Key -> ubah Application restrictions ke None (atau izinkan https://${host}/*), lalu klik Save. (${code || 'referer-blocked'})`;
  }
  if (code === 'auth/invalid-api-key' || code === 'auth/api-key-not-valid') {
    return `API Key Firebase tidak valid untuk website ini. Periksa Google Cloud Console -> Credentials untuk project gen-lang-client-0505445186. (${code})`;
  }
  if (code === 'auth/popup-blocked') {
    return `Browser memblokir jendela login Google (pop-up). Izinkan pop-up untuk situs "${host}" di pengaturan browser Anda lalu coba klik Masuk lagi. (${code})`;
  }
  if (code === 'auth/popup-closed-by-user' || code === 'auth/cancelled-popup-request') {
    return 'Jendela login Google ditutup sebelum selesai.';
  }
  if (code === 'auth/network-request-failed') {
    return `Gagal terhubung ke server Google/Firebase. Periksa koneksi internet Anda lalu coba lagi. (${code})`;
  }
  return rawMessage ? `${rawMessage}${code ? ` (${code})` : ''}` : 'Gagal masuk dengan Google.';
}

export async function signInWithGoogleWeb(): Promise<User | null> {
  // Resolve Auth synchronously whenever possible so browsers preserve the user-gesture popup allowance
  const auth = getKasAuthSync() ?? (await getKasAuth());
  if (!auth) {
    throw new Error('Konfigurasi Firebase Web belum tersedia.');
  }
  const provider = new GoogleAuthProvider();
  provider.setCustomParameters({ prompt: 'select_account' });
  try {
    const result = await signInWithPopup(auth, provider);
    await syncUserProfileAndEmailLookup(result.user);
    return result.user;
  } catch (err: unknown) {
    const code =
      typeof err === 'object' && err !== null && 'code' in err
        ? String((err as { code?: unknown }).code)
        : '';
    if (code === 'auth/operation-not-supported-in-this-environment') {
      await signInWithRedirect(auth, provider);
      return null;
    }
    throw new Error(formatFirebaseAuthError(err));
  }
}

export async function signOutWeb(): Promise<void> {
  const auth = await getKasAuth();
  if (auth) await signOut(auth);
}

export async function sha256Hex(raw: string): Promise<string> {
  const clean = raw.trim().toLowerCase();
  const data = new TextEncoder().encode(clean);
  const hashBuf = await crypto.subtle.digest('SHA-256', data);
  return Array.from(new Uint8Array(hashBuf))
    .map((b) => b.toString(16).padStart(2, '0'))
    .join('');
}

export async function syncUserProfileAndEmailLookup(user: User): Promise<void> {
  const db = await getKasFirestore();
  if (!db || !user.uid) return;
  const safeName = (user.displayName || 'Pengguna KasKU').trim().slice(0, 60);
  const cleanEmail = (user.email || '').trim().toLowerCase();

  try {
    const profRef = doc(db, 'userProfiles', user.uid);
    const snap = await getDoc(profRef);
    if (!snap.exists()) {
      await setDoc(profRef, {
        uid: user.uid,
        displayName: safeName,
        ...(cleanEmail ? { email: cleanEmail } : {}),
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
    } else {
      await updateDoc(profRef, {
        displayName: safeName,
        ...(cleanEmail ? { email: cleanEmail } : {}),
        updatedAt: serverTimestamp(),
      });
    }

    if (cleanEmail) {
      const hash = await sha256Hex(cleanEmail);
      const lookupRef = doc(db, 'emailLookup', hash);
      const lookupSnap = await getDoc(lookupRef);
      if (!lookupSnap.exists()) {
        await setDoc(lookupRef, {
          uid: user.uid,
          displayName: safeName,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      } else if (lookupSnap.data()?.uid === user.uid) {
        await updateDoc(lookupRef, {
          displayName: safeName,
          updatedAt: serverTimestamp(),
        });
      }
    }
  } catch {
    // Non-fatal profile sync error
  }
}

export function subscribeMyClasses(
  db: Firestore,
  uid: string,
  onData: (classes: LiveClassRoom[]) => void,
  onError?: (err: Error) => void
): Unsubscribe {
  const q = query(collection(db, 'classes'), where('memberUids', 'array-contains', uid));
  return onSnapshot(
    q,
    (snap) => {
      const rows: LiveClassRoom[] = snap.docs
        .map((d) => ({ id: d.id, ...(d.data() as Omit<LiveClassRoom, 'id'>) }))
        .sort((a, b) => {
          const sa = (a.createdAt as { seconds?: number } | undefined)?.seconds || 0;
          const sb = (b.createdAt as { seconds?: number } | undefined)?.seconds || 0;
          return sb - sa;
        });
      onData(rows);
    },
    (err) => onError?.(err)
  );
}

export interface WorkspaceCallbacks {
  onClassRoom: (room: LiveClassRoom | null) => void;
  onPeriods: (periods: LivePeriod[]) => void;
  onMembers: (members: LiveMember[]) => void;
  onPayments: (payments: LivePayment[]) => void;
  onIncomes: (incomes: LiveIncome[]) => void;
  onExpenses: (expenses: LiveExpense[]) => void;
  onSubmissions: (subs: LiveQrisSubmission[]) => void;
  onConfirmations: (confs: LivePaymentConfirmation[]) => void;
  onReminders?: (reminders: LiveReminder[]) => void;
}

export function subscribeClassWorkspace(
  db: Firestore,
  classId: string,
  uid: string,
  hasTreasurerAccess: boolean,
  callbacks: WorkspaceCallbacks
): Unsubscribe {
  const classRef = doc(db, 'classes', classId);
  const unsubs: Unsubscribe[] = [];

  unsubs.push(
    onSnapshot(classRef, (snap) => {
      if (!snap.exists()) {
        callbacks.onClassRoom(null);
        return;
      }
      const raw = snap.data() as Record<string, unknown>;
      const coTreas = (raw.coTreasurerProfiles || raw.coTreasurers || []) as LiveClassRoom['coTreasurerProfiles'];
      callbacks.onClassRoom({
        id: snap.id,
        ...(raw as Omit<LiveClassRoom, 'id'>),
        coTreasurerProfiles: coTreas,
      });
    })
  );

  unsubs.push(
    onSnapshot(collection(classRef, 'periods'), (snap) => {
      const rows = snap.docs
        .map((d) => ({ id: d.id, ...(d.data() as Omit<LivePeriod, 'id'>) }))
        .sort((a, b) => {
          const sa = (a.createdAt as { seconds?: number } | undefined)?.seconds || 0;
          const sb = (b.createdAt as { seconds?: number } | undefined)?.seconds || 0;
          return sa - sb;
        });
      callbacks.onPeriods(rows);
    })
  );

  unsubs.push(
    onSnapshot(collection(classRef, 'members'), (snap) => {
      const rows = snap.docs
        .map((d) => ({ id: d.id, ...(d.data() as Omit<LiveMember, 'id'>) }))
        .sort((a, b) => a.name.localeCompare(b.name, 'id'));
      callbacks.onMembers(rows);
    })
  );

  unsubs.push(
    onSnapshot(collection(classRef, 'payments'), (snap) => {
      callbacks.onPayments(
        snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<LivePayment, 'id'>) }))
      );
    })
  );

  unsubs.push(
    onSnapshot(collection(classRef, 'incomes'), (snap) => {
      callbacks.onIncomes(
        snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<LiveIncome, 'id'>) }))
      );
    })
  );

  unsubs.push(
    onSnapshot(collection(classRef, 'expenses'), (snap) => {
      callbacks.onExpenses(
        snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<LiveExpense, 'id'>) }))
      );
    })
  );

  const subQuery = hasTreasurerAccess
    ? collection(classRef, 'qrisSubmissions')
    : query(collection(classRef, 'qrisSubmissions'), where('submittedByUid', '==', uid));

  unsubs.push(
    onSnapshot(
      subQuery,
      (snap) => {
        callbacks.onSubmissions(
          snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<LiveQrisSubmission, 'id'>) }))
        );
      },
      () => callbacks.onSubmissions([])
    )
  );

  if (hasTreasurerAccess) {
    const confQuery = query(
      collection(db, 'payment_confirmations'),
      where('classId', '==', classId),
      where('treasurerUid', '==', uid)
    );
    unsubs.push(
      onSnapshot(
        confQuery,
        (snap) => {
          callbacks.onConfirmations(
            snap.docs.map((d) => ({
              id: d.id,
              ...(d.data() as Omit<LivePaymentConfirmation, 'id'>),
            }))
          );
        },
        () => callbacks.onConfirmations([])
      )
    );
  } else {
    callbacks.onConfirmations([]);
  }

  if (callbacks.onReminders) {
    unsubs.push(
      onSnapshot(
        collection(classRef, 'reminders'),
        (snap) => {
          const rows = snap.docs
            .map((d) => ({ id: d.id, ...(d.data() as Omit<LiveReminder, 'id'>) }))
            .sort((a, b) => {
              const sa = (a.createdAt as { seconds?: number } | undefined)?.seconds || 0;
              const sb = (b.createdAt as { seconds?: number } | undefined)?.seconds || 0;
              return sb - sa;
            });
          callbacks.onReminders?.(rows);
        },
        () => callbacks.onReminders?.([])
      )
    );
  }

  return () => {
    unsubs.forEach((fn) => fn());
  };
}
