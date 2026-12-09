import { useEffect, useRef, useState } from 'react';
import type { User } from 'firebase/auth';
import { RefreshCw, X } from 'lucide-react';
import { DownloadPage } from './components/DownloadPage';
import { LandingPage } from './components/LandingPage';
import { LiveMonitorPage } from './components/LiveMonitorPage';
import { PrivacyPolicyPage } from './components/PrivacyPolicyPage';
import { PublicReportPage } from './components/PublicReportPage';
import { TopBar } from './components/TopBar';
import { TreasurerPortal } from './components/TreasurerPortal';
import { InstallPwaModal } from './components/TreasurerSheets';
import {
  signInWithGoogleWeb,
  signOutWeb,
  subscribeAuthState,
  syncUserProfileAndEmailLookup,
} from './lib/firebase';
import { normalizeClassCode } from './lib/formatters';
import {
  APP_BUILD_VERSION,
  forceRefreshApp,
  subscribeToAppUpdates,
} from './lib/pwaUpdater';
import { THEME_PALETTES, type PortalPageId, type ThemeId } from './types/kasku';

type ActiveRoute =
  | { kind: 'landing' }
  | { kind: 'portal'; isDemo: boolean; initialPage?: PortalPageId }
  | { kind: 'report'; shareId: string }
  | { kind: 'monitor'; classCode: string; isDemo: boolean }
  | { kind: 'privacy' }
  | { kind: 'download' };

interface BeforeInstallPromptEvent extends Event {
  prompt: () => Promise<void>;
  userChoice: Promise<{ outcome: 'accepted' | 'dismissed' }>;
}

function parseInitialRoute(): { route: ActiveRoute; theme: ThemeId } {
  const params = new URLSearchParams(window.location.search);
  const rawTheme = (params.get('tema') || params.get('theme') || 'zamrud').toLowerCase();
  const theme: ThemeId = rawTheme in THEME_PALETTES ? (rawTheme as ThemeId) : 'zamrud';

  const pathname = (window.location.pathname || '/').replace(/\/+$/, '') || '/';
  if (
    pathname === '/download' ||
    pathname === '/unduh' ||
    params.get('page') === 'download'
  ) {
    return { route: { kind: 'download' }, theme };
  }
  if (
    pathname === '/privasi' ||
    pathname === '/privacy-policy' ||
    pathname === '/privacy' ||
    params.get('kebijakan') === 'privasi' ||
    params.get('page') === 'privacy'
  ) {
    return { route: { kind: 'privacy' }, theme };
  }

  const reportMatch = pathname.match(/\/laporan\/([a-zA-Z0-9_-]+)/);
  if (reportMatch) {
    return { route: { kind: 'report', shareId: reportMatch[1] }, theme };
  }

  const reportParam = params.get('laporan') || params.get('shareId');
  if (reportParam) {
    return { route: { kind: 'report', shareId: reportParam.trim() }, theme };
  }

  const portalParam = (params.get('portal') || '').toLowerCase();
  const demoParam = (params.get('demo') || '').toLowerCase();
  if (demoParam === 'treasurer') {
    return { route: { kind: 'portal', isDemo: true, initialPage: 'dashboard' }, theme };
  }
  if (portalParam === 'transaksi') {
    return { route: { kind: 'portal', isDemo: false, initialPage: 'transaksi' }, theme };
  }

  const isDemo = demoParam === '1';
  const kode = normalizeClassCode(params.get('kode') || params.get('code') || '');
  if (isDemo || kode.length >= 4) {
    return {
      route: { kind: 'monitor', classCode: kode || 'XIIPA2', isDemo },
      theme,
    };
  }

  return { route: { kind: 'landing' }, theme };
}

export function App() {
  const initial = parseInitialRoute();
  const [route, setRoute] = useState<ActiveRoute>(initial.route);
  const [themeId, setThemeId] = useState<ThemeId>(initial.theme);
  const [user, setUser] = useState<User | null>(null);
  const [signingIn, setSigningIn] = useState(false);
  const [authError, setAuthError] = useState<string | null>(null);
  const [toast, setToast] = useState<{ message: string; isError: boolean } | null>(null);
  const toastTimerRef = useRef<number | null>(null);
  const [installPrompt, setInstallPrompt] = useState<BeforeInstallPromptEvent | null>(null);
  const [showInstallModal, setShowInstallModal] = useState(false);
  const [availableUpdateVersion, setAvailableUpdateVersion] = useState<string | null>(null);
  const [updatingApp, setUpdatingApp] = useState(false);

  useEffect(() => {
    let cancelled = false;
    let unsubAuth: (() => void) | null = null;
    subscribeAuthState((nextUser) => {
      if (cancelled) return;
      setUser(nextUser);
      if (nextUser) {
        setAuthError(null);
        syncUserProfileAndEmailLookup(nextUser);
        setRoute((prev) =>
          prev.kind === 'landing' ? { kind: 'portal', isDemo: false } : prev
        );
      }
    }).then((fn) => {
      if (cancelled) {
        fn();
      } else {
        unsubAuth = fn;
      }
    });

    const handlePopState = () => {
      const next = parseInitialRoute();
      setRoute(next.route);
      setThemeId(next.theme);
    };
    const handleBeforeInstall = (e: Event) => {
      e.preventDefault();
      setInstallPrompt(e as BeforeInstallPromptEvent);
    };

    window.addEventListener('popstate', handlePopState);
    window.addEventListener('beforeinstallprompt', handleBeforeInstall);
    const unsubscribeUpdates = subscribeToAppUpdates((remoteVersion) => {
      setAvailableUpdateVersion(remoteVersion);
    });
    return () => {
      cancelled = true;
      window.removeEventListener('popstate', handlePopState);
      window.removeEventListener('beforeinstallprompt', handleBeforeInstall);
      unsubscribeUpdates();
      unsubAuth?.();
    };
  }, []);

  useEffect(() => {
    if (route.kind === 'download') {
      document.title = 'Unduh Aplikasi • KasKU';
    } else if (route.kind === 'privacy') {
      document.title = 'Kebijakan Privasi • KasKU';
    } else if (route.kind === 'report') {
      document.title = 'Laporan Kas Publik • KasKU';
    } else {
      document.title = 'KasKU • Portal Kas Kelas & Komunitas Lintas OS';
    }
  }, [route.kind]);

  const showToast = (message: string, isError = false) => {
    if (toastTimerRef.current !== null) {
      window.clearTimeout(toastTimerRef.current);
    }
    setToast({ message, isError });
    toastTimerRef.current = window.setTimeout(() => {
      setToast(null);
      toastTimerRef.current = null;
    }, isError ? 6500 : 3600);
  };

  const handleGoogleSignIn = async () => {
    setSigningIn(true);
    setAuthError(null);
    try {
      const signedUser = await signInWithGoogleWeb();
      if (signedUser) {
        setAuthError(null);
        setRoute({ kind: 'portal', isDemo: false });
        showToast(`Selamat datang, ${signedUser.displayName || 'Bendahara'}!`);
      }
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Gagal masuk dengan Google.';
      setAuthError(msg);
      showToast(msg, true);
    } finally {
      setSigningIn(false);
    }
  };

  const handleSignOut = async () => {
    await signOutWeb();
    setRoute({ kind: 'landing' });
    showToast('Berhasil keluar dari akun Google.');
  };

  const handleTriggerNativeInstall = async () => {
    if (!installPrompt) return;
    await installPrompt.prompt();
    await installPrompt.userChoice;
    setInstallPrompt(null);
  };

  const handleForceRefreshApp = async () => {
    if (updatingApp) return;
    setUpdatingApp(true);
    await forceRefreshApp();
  };

  const navigateToReport = (shareId: string) => {
    window.history.pushState({}, '', `/laporan/${shareId}?tema=${themeId}`);
    setRoute({ kind: 'report', shareId });
  };

  const navigateToMonitor = (classCode: string, isDemo: boolean) => {
    const query = isDemo ? `?demo=1&kode=${classCode}&tema=${themeId}` : `?kode=${classCode}&tema=${themeId}`;
    window.history.pushState({}, '', `/${query}`);
    setRoute({ kind: 'monitor', classCode, isDemo });
  };

  const navigateToPrivacy = (path: '/privasi' | '/privacy-policy' = '/privasi') => {
    window.history.pushState({}, '', `${path}?tema=${themeId}`);
    setRoute({ kind: 'privacy' });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const navigateToDownload = () => {
    window.history.pushState({}, '', `/download?tema=${themeId}`);
    setRoute({ kind: 'download' });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const navigateHome = () => {
    window.history.pushState({}, '', '/');
    setRoute({ kind: 'landing' });
  };

  const activePalette = THEME_PALETTES[themeId];

  return (
    <div
      className={`relative min-h-screen overflow-x-clip bg-gradient-to-br ${activePalette.ambientGradient} text-slate-900`}
    >
      {/* Ambient soft pastel gradient orbs behind glass surfaces */}
      <div aria-hidden="true" className="no-print pointer-events-none fixed inset-0 overflow-hidden">
        <div
          className={`absolute -top-24 -left-24 h-80 w-80 rounded-full blur-3xl transition-colors duration-500 sm:h-[28rem] sm:w-[28rem] ${activePalette.orbPrimary}`}
        />
        <div
          className={`absolute top-1/3 -right-24 h-72 w-72 rounded-full blur-3xl transition-colors duration-500 sm:h-[26rem] sm:w-[26rem] ${activePalette.orbSecondary}`}
        />
        <div
          className={`absolute -bottom-24 left-1/4 h-72 w-72 rounded-full opacity-75 blur-3xl transition-colors duration-500 ${activePalette.orbPrimary}`}
        />
      </div>

      <div className="relative z-10">
        <TopBar
          themeId={themeId}
          onSelectTheme={setThemeId}
          showHomeButton={route.kind !== 'landing'}
          onGoHome={navigateHome}
          userDisplayName={user?.displayName || user?.email || null}
          onGoogleSignIn={handleGoogleSignIn}
          onSignOut={handleSignOut}
          onOpenInstallGuide={() => setShowInstallModal(true)}
          subtitle={
            route.kind === 'download'
              ? 'Unduh Aplikasi KasKU (Android APK & PWA Lintas OS)'
              : route.kind === 'privacy'
              ? 'Kebijakan Privasi & Keamanan Data KasKU'
              : route.kind === 'report'
              ? 'Laporan Keuangan Publik & Pembayaran QRIS'
              : route.kind === 'portal'
              ? 'Portal Bendahara KasKU Lintas Perangkat'
              : 'Kas kelas & komunitas lintas OS (iOS, Android, Windows, Mac)'
          }
        />

        <main className="pb-12">
          {route.kind !== 'landing' && authError && (
            <div className="no-print mx-auto max-w-2xl px-4 pt-4 sm:px-6">
              <div
                role="alert"
                className="flex items-start justify-between gap-3 rounded-2xl border border-rose-300 bg-rose-50/95 px-4 py-3 text-xs text-rose-900 shadow-sm"
              >
                <p className="leading-relaxed break-words">
                  <strong className="font-extrabold">Login Google gagal: </strong>
                  {authError}
                </p>
                <button
                  type="button"
                  onClick={() => setAuthError(null)}
                  aria-label="Tutup pesan error login"
                  className="inline-flex h-7 w-7 shrink-0 items-center justify-center rounded-lg text-rose-600 hover:bg-rose-200/60"
                >
                  <X className="h-4 w-4" />
                </button>
              </div>
            </div>
          )}

          {route.kind === 'landing' && (
            <LandingPage
              themeId={themeId}
              signingIn={signingIn}
              authError={authError}
              onDismissAuthError={() => setAuthError(null)}
              onGoogleSignIn={handleGoogleSignIn}
              onOpenTreasurerDemo={() => setRoute({ kind: 'portal', isDemo: true })}
              onOpenClassCode={(code) => navigateToMonitor(code, false)}
              onOpenReportId={(shareId) => navigateToReport(shareId)}
              onOpenDemoReport={() => navigateToReport('demo')}
              onOpenDemoMonitor={() => navigateToMonitor('XIIPA2', true)}
              onOpenDownload={navigateToDownload}
              onOpenInstallGuide={() => setShowInstallModal(true)}
              onOpenPrivacy={() => navigateToPrivacy('/privasi')}
            />
          )}

          {route.kind === 'portal' && (
            <TreasurerPortal
              user={user}
              isDemo={route.isDemo || !user}
              themeId={themeId}
              initialPage={route.initialPage}
              onGoogleSignIn={handleGoogleSignIn}
              onSignOut={handleSignOut}
              onOpenPublicReport={(sid) => navigateToReport(sid)}
              onExitDemo={navigateHome}
              onToast={showToast}
            />
          )}

          {route.kind === 'report' && (
            <PublicReportPage
              shareId={route.shareId}
              themeId={themeId}
              onGoHome={navigateHome}
              onToast={showToast}
            />
          )}

          {route.kind === 'monitor' && (
            <LiveMonitorPage
              classCode={route.classCode}
              isDemo={route.isDemo}
              themeId={themeId}
              onGoHome={navigateHome}
              onToast={showToast}
            />
          )}

          {route.kind === 'privacy' && (
            <PrivacyPolicyPage
              themeId={themeId}
              onGoHome={navigateHome}
              onToast={showToast}
            />
          )}

          {route.kind === 'download' && (
            <DownloadPage
              themeId={themeId}
              canNativeInstall={Boolean(installPrompt)}
              onTriggerNativeInstall={() => {
                void handleTriggerNativeInstall();
              }}
              onOpenInstallGuide={() => setShowInstallModal(true)}
              onGoHome={navigateHome}
              onToast={showToast}
            />
          )}
        </main>

        <footer className="no-print space-y-1.5 pb-8 text-center text-xs font-medium text-slate-500">
          <p>
            KasKU • Aplikasi Kas Kelas &amp; Komunitas Lintas OS (Android, iOS, Windows, macOS)
          </p>
          <p className="flex flex-wrap items-center justify-center gap-3 text-[11px]">
            <a
              href="/download"
              onClick={(e) => {
                e.preventDefault();
                navigateToDownload();
              }}
              className="font-semibold text-emerald-800 underline-offset-2 hover:underline"
            >
              Download Aplikasi
            </a>
            <span aria-hidden="true">•</span>
            <a
              href="/privasi"
              onClick={(e) => {
                e.preventDefault();
                navigateToPrivacy('/privasi');
              }}
              className="font-semibold text-emerald-800 underline-offset-2 hover:underline"
            >
              Kebijakan Privasi
            </a>
            <span aria-hidden="true">•</span>
            <a
              href="/privacy-policy"
              onClick={(e) => {
                e.preventDefault();
                navigateToPrivacy('/privacy-policy');
              }}
              className="font-semibold text-slate-600 underline-offset-2 hover:text-slate-900 hover:underline"
            >
              Privacy Policy
            </a>
          </p>
        </footer>
      </div>

      <InstallPwaModal
        open={showInstallModal}
        onClose={() => setShowInstallModal(false)}
        canNativeInstall={Boolean(installPrompt)}
        onTriggerNativeInstall={handleTriggerNativeInstall}
        currentVersion={APP_BUILD_VERSION}
        onForceRefresh={() => {
          void handleForceRefreshApp();
        }}
      />

      {availableUpdateVersion && (
        <div
          role="region"
          aria-label="Pembaruan aplikasi tersedia"
          className="no-print fixed bottom-20 left-1/2 z-50 w-[calc(100%-2rem)] max-w-md -translate-x-1/2 sm:bottom-6"
        >
          <div className="glass-card flex items-center justify-between gap-3 rounded-2xl border border-emerald-300/70 px-4 py-3 shadow-xl">
            <div className="flex min-w-0 items-center gap-2.5">
              <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-emerald-700 text-white shadow-sm">
                <RefreshCw className={`h-4 w-4 ${updatingApp ? 'animate-spin' : ''}`} />
              </span>
              <div className="min-w-0">
                <p className="truncate text-xs font-extrabold text-slate-900">
                  Pembaruan KasKU tersedia
                </p>
                <p className="truncate text-[11px] text-slate-600">
                  Versi {availableUpdateVersion} siap dimuat
                </p>
              </div>
            </div>
            <div className="flex shrink-0 items-center gap-1.5">
              <button
                type="button"
                disabled={updatingApp}
                onClick={() => {
                  void handleForceRefreshApp();
                }}
                className="inline-flex min-h-10 items-center justify-center rounded-xl bg-emerald-700 px-3.5 text-xs font-bold text-white shadow-sm transition hover:bg-emerald-800 disabled:opacity-60"
              >
                {updatingApp ? 'Memuat...' : 'Muat Ulang'}
              </button>
              <button
                type="button"
                onClick={() => setAvailableUpdateVersion(null)}
                aria-label="Tutup pemberitahuan pembaruan"
                className="inline-flex h-10 w-10 items-center justify-center rounded-xl text-slate-500 transition hover:bg-white/60 hover:text-slate-800"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
          </div>
        </div>
      )}

      {toast && (
        <div
          role="status"
          className={`no-print fixed bottom-20 left-1/2 z-50 w-fit max-w-[calc(100%-2rem)] -translate-x-1/2 rounded-2xl border px-4 py-2.5 text-center text-xs font-bold text-white shadow-xl backdrop-blur-xl sm:bottom-6 sm:max-w-md ${
            toast.isError
              ? 'border-rose-400/40 bg-rose-700/95'
              : 'border-white/20 bg-slate-900/85'
          }`}
        >
          {toast.message}
        </div>
      )}
    </div>
  );
}

export default App;
