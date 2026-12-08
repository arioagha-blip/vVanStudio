import { useState, type FormEvent } from 'react';
import {
  Check,
  Copy,
  Download,
  FileText,
  Laptop,
  LogIn,
  QrCode,
  Settings,
  ShieldCheck,
  Smartphone,
  Sparkles,
} from 'lucide-react';
import {
  clearLocalFirebaseConfig,
  isValidFirebaseConfig,
  saveLocalFirebaseConfig,
} from '../lib/firebase';
import { normalizeClassCode } from '../lib/formatters';
import { THEME_PALETTES, type ThemeId } from '../types/kasku';

interface LandingPageProps {
  themeId: ThemeId;
  hasFirebaseConfig: boolean;
  signingIn: boolean;
  onGoogleSignIn: () => void;
  onOpenTreasurerDemo: () => void;
  onOpenClassCode: (code: string) => void;
  onOpenReportId: (shareId: string) => void;
  onOpenDemoReport: () => void;
  onOpenDemoMonitor: () => void;
  onOpenDownload: () => void;
  onOpenInstallGuide: () => void;
  onOpenPrivacy: () => void;
  onConfigUpdated: () => void;
}

export function LandingPage({
  themeId,
  hasFirebaseConfig,
  signingIn,
  onGoogleSignIn,
  onOpenTreasurerDemo,
  onOpenClassCode,
  onOpenReportId,
  onOpenDemoReport,
  onOpenDemoMonitor,
  onOpenDownload,
  onOpenInstallGuide,
  onOpenPrivacy,
  onConfigUpdated,
}: LandingPageProps) {
  const palette = THEME_PALETTES[themeId];
  const [inputVal, setInputVal] = useState('');
  const [showConfigBox, setShowConfigBox] = useState(false);
  const [configText, setConfigText] = useState('');
  const [configError, setConfigError] = useState<string | null>(null);
  const [copiedHost, setCopiedHost] = useState(false);

  const activeHost =
    typeof window !== 'undefined' && window.location.hostname ? window.location.hostname : '';

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();
    const trimmed = inputVal.trim();
    if (!trimmed) return;

    const laporanMatch = trimmed.match(/\/laporan\/([a-zA-Z0-9_-]{4,64})/);
    if (laporanMatch) {
      onOpenReportId(laporanMatch[1]);
      return;
    }

    if (trimmed.length >= 16 && /^[a-zA-Z0-9_-]+$/.test(trimmed)) {
      onOpenReportId(trimmed);
      return;
    }

    const code = normalizeClassCode(trimmed);
    if (code.length >= 4) {
      onOpenClassCode(code);
    }
  };

  const handleSaveConfig = (e: FormEvent) => {
    e.preventDefault();
    try {
      const parsed: unknown = JSON.parse(configText);
      if (!isValidFirebaseConfig(parsed)) {
        setConfigError('JSON harus memiliki minimal apiKey, projectId, dan appId.');
        return;
      }
      saveLocalFirebaseConfig(parsed);
      setConfigError(null);
      setShowConfigBox(false);
      onConfigUpdated();
    } catch {
      setConfigError('Format JSON tidak valid. Tempel objek firebaseConfig yang benar.');
    }
  };

  return (
    <div className="mx-auto max-w-2xl space-y-6 px-4 py-6 sm:px-6">
      {/* Main Glass Hero */}
      <section
        className={`glass-hero relative overflow-hidden rounded-3xl bg-gradient-to-br ${palette.heroGradient} p-6 text-white backdrop-blur-xl sm:p-8`}
      >
        <div
          aria-hidden="true"
          className="pointer-events-none absolute -top-12 -right-12 h-44 w-44 rounded-full bg-white/15 blur-2xl"
        />
        <span className="glass-hero-tile relative inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-xs font-semibold">
          <ShieldCheck className="h-3.5 w-3.5" />
          iOS • Android • Windows • Mac
        </span>
        <h1 className="relative mt-4 text-2xl font-extrabold tracking-tight sm:text-3xl">
          Kelola Kas Kelas &amp; Bayar QRIS Real-Time di Semua Perangkat
        </h1>
        <p className="relative mt-2.5 text-sm leading-relaxed text-white/90">
          Bendahara dapat masuk dengan Google untuk mengelola siswa, tagihan bulanan, catat pemasukan/pengeluaran, dan ekspor PDF/Excel — atau buka tautan laporan publik tanpa login.
        </p>

        <div className="relative mt-5 flex flex-col gap-2.5 sm:flex-row">
          <button
            type="button"
            disabled={signingIn}
            onClick={onGoogleSignIn}
            className="inline-flex h-12 flex-1 items-center justify-center gap-2 rounded-2xl bg-white px-5 text-sm font-extrabold text-emerald-900 shadow-lg transition hover:bg-emerald-50 disabled:opacity-60"
          >
            <LogIn className="h-4 w-4" />
            {signingIn ? 'Menghubungkan Google...' : 'Masuk Bendahara (Google)'}
          </button>

          <button
            type="button"
            onClick={onOpenTreasurerDemo}
            className="glass-hero-tile inline-flex h-12 items-center justify-center gap-2 rounded-2xl px-4 text-xs font-bold text-white transition hover:bg-white/25"
          >
            <Sparkles className="h-4 w-4" />
            Demo Bendahara (6 Halaman)
          </button>
        </div>
      </section>

      {/* Public Report & Class Code Lookup */}
      <section className="glass-card rounded-3xl p-5 sm:p-6">
        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label htmlFor="portal-input" className="block text-sm font-bold text-slate-800">
              Cek Laporan Publik atau Kode Kelas (Tanpa Login)
            </label>
            <input
              id="portal-input"
              type="text"
              value={inputVal}
              onChange={(e) => setInputVal(e.target.value)}
              placeholder="Contoh: XIIPA2 atau tempel link /laporan/..."
              className="glass-input mt-1.5 w-full rounded-xl px-4 py-3 text-sm font-medium text-slate-900 placeholder:text-slate-400"
              required
            />
          </div>

          <button
            type="submit"
            className={`inline-flex h-12 w-full items-center justify-center gap-2 rounded-xl border border-white/25 px-5 text-sm font-bold text-white shadow-md transition duration-200 ${palette.buttonBg}`}
          >
            <QrCode className="h-4 w-4" />
            Buka Laporan / Monitor Kelas
          </button>
        </form>

        <div className="mt-4 grid gap-2.5 border-t border-slate-200/60 pt-4 sm:grid-cols-2">
          <button
            type="button"
            onClick={onOpenDemoReport}
            className="glass-card-subtle inline-flex h-11 items-center justify-center gap-2 rounded-xl px-4 text-xs font-bold text-slate-700 transition hover:bg-white/85"
          >
            <FileText className="h-4 w-4" />
            Demo Laporan Publik
          </button>
          <button
            type="button"
            onClick={onOpenDemoMonitor}
            className="glass-card-subtle inline-flex h-11 items-center justify-center gap-2 rounded-xl px-4 text-xs font-bold text-slate-700 transition hover:bg-white/85"
          >
            <Sparkles className="h-4 w-4" />
            Demo Live Monitor
          </button>
        </div>
      </section>

      {/* Cross-OS Install Card */}
      <section className="glass-card flex flex-col justify-between gap-3 rounded-3xl p-5 sm:flex-row sm:items-center">
        <div className="flex items-start gap-3">
          <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-2xl bg-emerald-100 text-emerald-700">
            <Smartphone className="h-5 w-5" />
          </span>
          <div>
            <p className="text-sm font-extrabold text-slate-900">
              Pasang KasKU di iPhone, Mac, Windows &amp; Android
            </p>
            <p className="mt-0.5 text-xs text-slate-600">
              Mendukung mode layar penuh (PWA) dengan sinkronisasi cloud otomatis.
            </p>
          </div>
        </div>
        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={onOpenDownload}
            className={`inline-flex h-10 shrink-0 items-center justify-center gap-1.5 rounded-xl border border-white/25 px-4 text-xs font-bold text-white shadow-sm ${palette.buttonBg}`}
          >
            <Download className="h-4 w-4" />
            Unduh Aplikasi
          </button>
          <button
            type="button"
            onClick={onOpenInstallGuide}
            className="glass-pill inline-flex h-10 shrink-0 items-center justify-center gap-1.5 rounded-xl px-4 text-xs font-bold text-emerald-800"
          >
            <Laptop className="h-4 w-4" />
            Cara Pasang
          </button>
        </div>
      </section>

      {!hasFirebaseConfig && (
        <section className="rounded-2xl border border-amber-200/80 bg-amber-50/75 p-4 text-xs text-amber-950 shadow-sm backdrop-blur-lg">
          <div className="flex items-start justify-between gap-3">
            <div>
              <p className="font-bold">Host Eksternal Aktif: Hubungkan Firebase Web 1x</p>
              <p className="mt-1 text-amber-900/90">
                Halaman <strong>/download</strong>, <strong>/privasi</strong>, dan <strong>Demo</strong> sudah langsung aktif.
                Untuk mengaktifkan Login Google &amp; data kelas asli di host ini, tempel JSON Firebase Web Config lalu daftarkan domain ini di <em>Firebase Auth → Authorized domains</em>.
              </p>
              {activeHost && (
                <div className="mt-2 flex flex-wrap items-center gap-2">
                  <span className="font-money rounded-lg border border-amber-300/80 bg-white/80 px-2.5 py-1 text-[11px] font-semibold text-amber-950">
                    {activeHost}
                  </span>
                  <button
                    type="button"
                    onClick={() => {
                      navigator.clipboard?.writeText(activeHost).then(() => {
                        setCopiedHost(true);
                        window.setTimeout(() => setCopiedHost(false), 2000);
                      });
                    }}
                    className="inline-flex items-center gap-1 rounded-lg border border-amber-300/80 bg-white px-2.5 py-1 text-[11px] font-bold text-amber-900 hover:bg-amber-100/60"
                  >
                    {copiedHost ? <Check className="h-3 w-3" /> : <Copy className="h-3 w-3" />}
                    {copiedHost ? 'Domain Tersalin' : 'Salin Domain'}
                  </button>
                </div>
              )}
            </div>
            <button
              type="button"
              onClick={() => setShowConfigBox((prev) => !prev)}
              className="inline-flex shrink-0 items-center gap-1 rounded-lg border border-amber-300/80 bg-white/80 px-2.5 py-1.5 font-semibold text-amber-900"
            >
              <Settings className="h-3.5 w-3.5" />
              Atur
            </button>
          </div>

          {showConfigBox && (
            <form onSubmit={handleSaveConfig} className="mt-3 space-y-2 border-t border-amber-200/80 pt-3">
              <textarea
                rows={4}
                value={configText}
                onChange={(e) => setConfigText(e.target.value)}
                placeholder='{"apiKey":"...","authDomain":"gen-lang-client-0505445186.firebaseapp.com","projectId":"gen-lang-client-0505445186","appId":"..."}'
                className="glass-input w-full rounded-xl p-2.5 font-mono text-xs text-slate-800"
              />
              {configError && <p className="font-semibold text-rose-700">{configError}</p>}
              <div className="flex flex-wrap gap-2">
                <button
                  type="submit"
                  className="rounded-lg bg-amber-800 px-3 py-1.5 font-bold text-white"
                >
                  Simpan &amp; Hubungkan
                </button>
                <button
                  type="button"
                  onClick={() => {
                    clearLocalFirebaseConfig();
                    setConfigText('');
                    onConfigUpdated();
                  }}
                  className="rounded-lg border border-amber-300/80 bg-white/80 px-3 py-1.5 font-semibold text-amber-900"
                >
                  Hapus Config
                </button>
              </div>
            </form>
          )}
        </section>
      )}

      <div className="text-center">
        <button
          type="button"
          onClick={onOpenPrivacy}
          className="text-xs font-semibold text-slate-500 underline-offset-2 hover:text-slate-800 hover:underline"
        >
          Kebijakan Privasi &amp; Keamanan Data KasKU
        </button>
      </div>
    </div>
  );
}
