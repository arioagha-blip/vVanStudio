import { useState, type FormEvent } from 'react';
import {
  AlertTriangle,
  Download,
  ExternalLink,
  FileText,
  Laptop,
  LogIn,
  QrCode,
  ShieldCheck,
  Smartphone,
  Sparkles,
  X,
} from 'lucide-react';
import { normalizeClassCode } from '../lib/formatters';
import { THEME_PALETTES, type ThemeId } from '../types/kasku';

interface LandingPageProps {
  themeId: ThemeId;
  signingIn: boolean;
  authError?: string | null;
  onDismissAuthError?: () => void;
  onGoogleSignIn: () => void;
  onOpenTreasurerDemo: () => void;
  onOpenClassCode: (code: string) => void;
  onOpenReportId: (shareId: string) => void;
  onOpenDemoReport: () => void;
  onOpenDemoMonitor: () => void;
  onOpenDownload: () => void;
  onOpenInstallGuide: () => void;
  onOpenPrivacy: () => void;
}

export function LandingPage({
  themeId,
  signingIn,
  authError,
  onDismissAuthError,
  onGoogleSignIn,
  onOpenTreasurerDemo,
  onOpenClassCode,
  onOpenReportId,
  onOpenDemoReport,
  onOpenDemoMonitor,
  onOpenDownload,
  onOpenInstallGuide,
  onOpenPrivacy,
}: LandingPageProps) {
  const palette = THEME_PALETTES[themeId];
  const [inputVal, setInputVal] = useState('');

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

        {authError && (
          <div
            role="alert"
            className="relative mt-4 rounded-2xl border border-rose-200/90 bg-rose-50/95 p-4 text-left text-rose-950 shadow-lg backdrop-blur-md"
          >
            <div className="flex items-start gap-2.5">
              <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-rose-600" />
              <div className="min-w-0 flex-1 space-y-2">
                <p className="text-xs font-extrabold text-rose-900">
                  Login Google belum berhasil
                </p>
                <p className="text-xs leading-relaxed break-words text-rose-800">
                  {authError}
                </p>
                <div className="flex flex-wrap gap-2 pt-0.5">
                  <a
                    href="https://console.cloud.google.com/apis/credentials?project=gen-lang-client-0505445186"
                    target="_blank"
                    rel="noreferrer"
                    className="inline-flex items-center gap-1 rounded-lg bg-rose-700 px-2.5 py-1.5 text-[11px] font-bold text-white transition hover:bg-rose-800"
                  >
                    Cek API Key (Google Cloud)
                    <ExternalLink className="h-3 w-3" />
                  </a>
                  <a
                    href="https://console.firebase.google.com/project/gen-lang-client-0505445186/authentication/settings"
                    target="_blank"
                    rel="noreferrer"
                    className="inline-flex items-center gap-1 rounded-lg border border-rose-300 bg-white px-2.5 py-1.5 text-[11px] font-bold text-rose-800 transition hover:bg-rose-100"
                  >
                    Authorized Domains
                    <ExternalLink className="h-3 w-3" />
                  </a>
                </div>
              </div>
              {onDismissAuthError && (
                <button
                  type="button"
                  onClick={onDismissAuthError}
                  aria-label="Tutup pesan error login"
                  className="inline-flex h-7 w-7 shrink-0 items-center justify-center rounded-lg text-rose-600 transition hover:bg-rose-200/70"
                >
                  <X className="h-4 w-4" />
                </button>
              )}
            </div>
          </div>
        )}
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
