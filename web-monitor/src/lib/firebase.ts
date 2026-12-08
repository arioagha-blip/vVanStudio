import { initializeApp, getApps, type FirebaseApp, type FirebaseOptions } from 'firebase/app';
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

declare global {
  interface Window {
    KASKU_FIREBASE_CONFIG?: Partial<FirebaseOptions>;
  }
}

export function isValidFirebaseConfig(cfg: unknown): cfg is FirebaseOptions {
  if (!cfg || typeof cfg !== 'object') return false;
  const candidate = cfg as Partial<FirebaseOptions>;
  return Boolean(candidate.apiKey && candidate.projectId && candidate.appId);
}

export async function resolveFirebaseConfig(): Promise<FirebaseOptions | null> {
  try {
    const res = await fetch('/__/firebase/init.json', { cache: 'no-store' });
    if (res.ok) {
      const json: unknown = await res.json();
      if (isValidFirebaseConfig(json)) return json;
    }
  } catch {
    // Running on external static host or local Vite server
  }

  if (isValidFirebaseConfig(window.KASKU_FIREBASE_CONFIG)) {
    return window.KASKU_FIREBASE_CONFIG;
  }

  try {
    const saved = localStorage.getItem(LOCAL_CONFIG_STORAGE_KEY);
    if (saved) {
      const parsed: unknown = JSON.parse(saved);
      if (isValidFirebaseConfig(parsed)) return parsed;
    }
  } catch {
    // Ignore malformed stored JSON
  }

  return null;
}

export function saveLocalFirebaseConfig(config: FirebaseOptions): void {
  localStorage.setItem(LOCAL_CONFIG_STORAGE_KEY, JSON.stringify(config));
  cachedApp = null;
  cachedDb = null;
  cachedAuth = null;
}

export function clearLocalFirebaseConfig(): void {
  localStorage.removeItem(LOCAL_CONFIG_STORAGE_KEY);
  cachedApp = null;
  cachedDb = null;
  cachedAuth = null;
}

let cachedApp: FirebaseApp | null = null;
let cachedDb: Firestore | null = null;
let cachedAuth: Auth | null = null;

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
  if (cachedAuth) return cachedAuth;
  const app = await ensureFirebaseApp();
  if (!app) return null;
  cachedAuth = getAuth(app);
  try {
    await getRedirectResult(cachedAuth);
  } catch {
    // Ignore empty redirect state
  }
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

export async function signInWithGoogleWeb(): Promise<User | null> {
  const auth = await getKasAuth();
  if (!auth) {
    throw new Error('Konfigurasi Firebase Web belum terdeteksi di host ini.');
  }
  const provider = new GoogleAuthProvider();
  provider.setCustomParameters({ prompt: 'select_account' });
  try {
    const result = await signInWithPopup(auth, provider);
    await syncUserProfileAndEmailLookup(result.user);
    return result.user;
  } catch (err: unknown) {
    const code = typeof err === 'object' && err !== null && 'code' in err ? String((err as { code?: unknown }).code) : '';
    if (
      code === 'auth/popup-blocked' ||
      code === 'auth/operation-not-supported-in-this-environment'
    ) {
      await signInWithRedirect(auth, provider);
      return null;
    }
    throw err;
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
