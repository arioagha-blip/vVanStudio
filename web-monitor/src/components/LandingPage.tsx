import { useState, type FormEvent } from 'react';
import {
  Download,
  FileText,
  Laptop,
  QrCode,
  ShieldCheck,
  Smartphone,
  Sparkles,
} from 'lucide-react';
import { normalizeClassCode } from '../lib/formatters';
import { THEME_PALETTES, type ThemeId } from '../types/kasku';

interface LandingPageProps {
  themeId: ThemeId;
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
      {/* Main Glass Hero — Download App & Privacy Focus */}
      <section
        className={`glass-hero relative overflow-hidden rounded-3xl bg-gradient-to-br ${palette.heroGradient} p-6 text-white backdrop-blur-xl sm:p-8`}
      >
        <div
          aria-hidden="true"
          className="pointer-events-none absolute -top-12 -right-12 h-44 w-44 rounded-full bg-white/15 blur-2xl"
        />
        <span className="glass-hero-tile relative inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-xs font-semibold">
          <ShieldCheck className="h-3.5 w-3.5" />
          Android APK • Laporan Publik • Tanpa Login
        </span>
        <h1 className="relative mt-4 text-2xl font-extrabold tracking-tight sm:text-3xl">
          Unduh Aplikasi KasKU &amp; Pantau Laporan Kas Kelas Secara Transparan
        </h1>
        <p className="relative mt-2.5 text-sm leading-relaxed text-white/90">
          Kelola kas kelas, atur tema dashboard pro di aplikasi Android KasKU, atau periksa laporan publik serta kode kelas langsung di website tanpa perlu login Google.
        </p>

        <div className="relative mt-5 flex flex-col gap-2.5 sm:flex-row">
          <button
            type="button"
            onClick={onOpenDownload}
            className="inline-flex h-12 flex-1 items-center justify-center gap-2 rounded-2xl bg-white px-5 text-sm font-extrabold text-emerald-900 shadow-lg transition hover:bg-emerald-50"
          >
            <Download className="h-4 w-4" />
            Unduh Aplikasi KasKU
          </button>

          <button
            type="button"
            onClick={onOpenPrivacy}
            className="glass-hero-tile inline-flex h-12 items-center justify-center gap-2 rounded-2xl px-4 text-xs font-bold text-white transition hover:bg-white/25"
          >
            <ShieldCheck className="h-4 w-4" />
            Kebijakan Privasi
          </button>
        </div>
      </section>

      {/* Public Report & Class Code Lookup (No Login) */}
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
              Pasang KasKU di Android, iPhone, Mac &amp; Windows
            </p>
            <p className="mt-0.5 text-xs text-slate-600">
              Tersedia file APK Android rilis resmi &amp; mode aplikasi web layar penuh.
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
            Halaman Unduh
          </button>
          <button
            type="button"
            onClick={onOpenInstallGuide}
            className="glass-pill inline-flex h-10 shrink-0 items-center justify-center gap-1.5 rounded-xl px-4 text-xs font-bold text-emerald-800"
          >
            <Laptop className="h-4 w-4" />
            Panduan PWA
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
