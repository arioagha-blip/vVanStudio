import { useEffect, useMemo, useState } from 'react';
import {
  Check,
  Copy,
  Download,
  ExternalLink,
  MessageSquareText,
  Palette,
  RefreshCw,
  Share2,
} from 'lucide-react';
import { buildWhatsAppReportMessage } from '../lib/exporters';
import { downloadQrPng, qrToSvgDataUrl } from '../lib/qrGenerator';
import {
  REPORT_BACKGROUND_PRESETS,
  type LiveClassRoom,
  type SharedReportDocument,
  type ThemeId,
} from '../types/kasku';

interface ShareReportPageProps {
  classRoom: LiveClassRoom;
  isDemo: boolean;
  isTreasurer: boolean;
  themeId: ThemeId;
  activePeriodTitle: string;
  totalIncome: number;
  totalExpense: number;
  netBalance: number;
  latestShareId: string;
  reportIsActive: boolean;
  busy: boolean;
  onGenerateOrRefreshReport: (whatsappMessage: string) => Promise<SharedReportDocument | null>;
  onSelectReportBackground: (bgId: string) => void;
  onToggleReportActive: (shareId: string, active: boolean) => void;
  onOpenPublicPreview: (shareId: string) => void;
  onToast: (msg: string, isError?: boolean) => void;
}

export function ShareReportPage({
  classRoom,
  isDemo,
  isTreasurer,
  themeId,
  activePeriodTitle,
  totalIncome,
  totalExpense,
  netBalance,
  latestShareId,
  reportIsActive,
  busy,
  onGenerateOrRefreshReport,
  onSelectReportBackground,
  onToggleReportActive,
  onOpenPublicPreview,
  onToast,
}: ShareReportPageProps) {
  const effectiveShareId = isDemo ? 'demo' : latestShareId;
  const shareUrl = useMemo(() => {
    const origin = typeof window !== 'undefined' ? window.location.origin : 'https://gen-lang-client-0505445186.web.app';
    if (effectiveShareId) {
      return `${origin}/laporan/${effectiveShareId}?tema=${themeId}`;
    }
    return `${origin}/?kode=${classRoom.classCode}&tema=${themeId}`;
  }, [effectiveShareId, classRoom.classCode, themeId]);

  const qrSvgUrl = useMemo(() => {
    try {
      return qrToSvgDataUrl(shareUrl);
    } catch {
      return '';
    }
  }, [shareUrl]);

  const defaultWaText = useMemo(
    () =>
      buildWhatsAppReportMessage({
        className: classRoom.name,
        periodTitle: activePeriodTitle,
        netBalance,
        totalIncome,
        totalExpense,
        shareUrl,
      }),
    [classRoom.name, activePeriodTitle, netBalance, totalIncome, totalExpense, shareUrl]
  );

  const [waMessage, setWaMessage] = useState(defaultWaText);
  const [copiedLink, setCopiedLink] = useState(false);

  useEffect(() => {
    setWaMessage(defaultWaText);
  }, [defaultWaText]);

  const currentBg = classRoom.reportBackground || 'DEFAULT_MINT';

  const copyText = async (text: string, label: string) => {
    try {
      await navigator.clipboard.writeText(text);
      onToast(`${label} berhasil disalin.`);
    } catch {
      onToast(`Gagal menyalin ${label}.`, true);
    }
  };

  return (
    <div className="space-y-5">
      <div className="glass-card rounded-3xl p-5 sm:p-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h1 className="text-xl font-extrabold text-slate-900">Bagikan Laporan Kas</h1>
            <p className="mt-0.5 text-xs text-slate-600">
              Pindai kode QR atau salin tautan &amp; format pesan WhatsApp untuk siswa dan orang tua.
            </p>
          </div>
          {effectiveShareId && !isDemo && isTreasurer && (
            <button
              type="button"
              onClick={() => onToggleReportActive(effectiveShareId, !reportIsActive)}
              className={`rounded-full px-3.5 py-1.5 text-xs font-bold transition ${
                reportIsActive
                  ? 'bg-emerald-100 text-emerald-800'
                  : 'bg-slate-200 text-slate-700'
              }`}
            >
              Link {reportIsActive ? 'Aktif' : 'Nonaktif'}
            </button>
          )}
        </div>

        {/* Scannable QR Code Card */}
        <div className="glass-card-subtle mt-5 flex flex-col items-center rounded-3xl p-5 text-center">
          {qrSvgUrl ? (
            <div className="rounded-2xl border border-white bg-white p-3 shadow-sm">
              <img
                src={qrSvgUrl}
                alt={`QR Code Laporan ${classRoom.name}`}
                className="h-44 w-44 object-contain sm:h-48 sm:w-48"
              />
            </div>
          ) : (
            <p className="py-10 text-xs text-slate-500">QR tidak tersedia</p>
          )}

          <p className="mt-3 text-xs font-semibold text-slate-700">
            Scan untuk membuka laporan kas <span className="font-bold">{classRoom.name}</span>
          </p>

          <div className="mt-3 flex flex-wrap justify-center gap-2">
            <button
              type="button"
              onClick={() => downloadQrPng(shareUrl, `qr_laporan_${classRoom.classCode}.png`)}
              className="glass-pill inline-flex h-9 items-center gap-1.5 rounded-xl px-3.5 text-xs font-bold text-slate-800"
            >
              <Download className="h-3.5 w-3.5" />
              Unduh QR PNG
            </button>
            <button
              type="button"
              onClick={() => onOpenPublicPreview(effectiveShareId || 'demo')}
              className="glass-pill inline-flex h-9 items-center gap-1.5 rounded-xl px-3.5 text-xs font-bold text-emerald-800"
            >
              <ExternalLink className="h-3.5 w-3.5" />
              Lihat Halaman Publik
            </button>
          </div>
        </div>

        {/* Copyable Link Box */}
        <div className="mt-4">
          <div className="flex items-center justify-between gap-2">
            <label className="block text-xs font-bold text-slate-700">Tautan Laporan Kas</label>
            {!effectiveShareId && !isDemo && (
              <span className="rounded-full bg-amber-100 px-2.5 py-0.5 text-[10px] font-bold text-amber-800">
                Klik tombol di bawah untuk membuat link /laporan
              </span>
            )}
          </div>
          <div className="mt-1.5 flex items-center gap-2">
            <input
              type="text"
              readOnly
              value={shareUrl}
              className="glass-input min-w-0 flex-1 rounded-xl px-3.5 py-2.5 font-mono text-xs text-slate-700"
            />
            <button
              type="button"
              onClick={() => {
                copyText(shareUrl, 'Tautan laporan');
                setCopiedLink(true);
                window.setTimeout(() => setCopiedLink(false), 1800);
              }}
              className="inline-flex h-10 shrink-0 items-center gap-1.5 rounded-xl bg-slate-900 px-3.5 text-xs font-bold text-white hover:bg-slate-800"
            >
              {copiedLink ? <Check className="h-3.5 w-3.5" /> : <Copy className="h-3.5 w-3.5" />}
              {copiedLink ? 'Disalin' : 'Salin'}
            </button>
          </div>

          {isTreasurer && !isDemo && (
            <button
              type="button"
              disabled={busy}
              onClick={() => onGenerateOrRefreshReport(waMessage)}
              className="mt-2.5 inline-flex h-10 w-full items-center justify-center gap-2 rounded-xl border border-emerald-600/30 bg-emerald-50/90 text-xs font-bold text-emerald-800 hover:bg-emerald-100 disabled:opacity-50"
            >
              <RefreshCw className={`h-3.5 w-3.5 ${busy ? 'animate-spin' : ''}`} />
              {latestShareId ? 'Perbarui Snapshot Laporan Publik' : 'Buat Link Laporan Publik (/laporan)'}
            </button>
          )}
        </div>
      </div>

      {/* Background Laporan Picker */}
      <div className="glass-card rounded-3xl p-5">
        <div className="flex items-center gap-2">
          <Palette className="h-4 w-4 text-emerald-700" />
          <h2 className="text-sm font-extrabold text-slate-900">Background Laporan</h2>
        </div>
        <div className="mt-3 grid grid-cols-3 gap-2.5 sm:grid-cols-6">
          {REPORT_BACKGROUND_PRESETS.map((preset) => {
            const selected = currentBg === preset.id;
            return (
              <button
                key={preset.id}
                type="button"
                disabled={!isTreasurer}
                onClick={() => onSelectReportBackground(preset.id)}
                className={`flex flex-col items-center gap-1.5 rounded-2xl border p-2.5 text-center transition ${
                  selected
                    ? 'border-emerald-600 bg-emerald-50/85 ring-2 ring-emerald-500/25'
                    : 'border-white/75 bg-white/60 hover:bg-white'
                }`}
              >
                <span
                  className={`h-8 w-full rounded-xl bg-gradient-to-br ${preset.gradient} shadow-inner`}
                />
                <span className="truncate text-[11px] font-bold text-slate-800">{preset.label}</span>
              </button>
            );
          })}
        </div>
      </div>

      {/* Format Pesan WhatsApp */}
      <div className="glass-card rounded-3xl p-5 space-y-3">
        <div className="flex items-center gap-2">
          <MessageSquareText className="h-4 w-4 text-emerald-700" />
          <h2 className="text-sm font-extrabold text-slate-900">Format Pesan WhatsApp</h2>
        </div>

        <textarea
          rows={6}
          value={waMessage}
          onChange={(e) => setWaMessage(e.target.value)}
          className="glass-input w-full rounded-2xl p-3.5 text-xs leading-relaxed text-slate-800"
        />

        <div className="grid gap-2.5 sm:grid-cols-2">
          <button
            type="button"
            onClick={() => copyText(waMessage, 'Pesan Format WhatsApp')}
            className="inline-flex h-12 items-center justify-center gap-2 rounded-xl bg-emerald-700 px-4 text-xs font-bold text-white shadow-md hover:bg-emerald-800"
          >
            <Copy className="h-4 w-4" />
            Salin Pesan Format WhatsApp
          </button>
          <a
            href={`https://wa.me/?text=${encodeURIComponent(waMessage)}`}
            target="_blank"
            rel="noreferrer"
            className="glass-card-subtle inline-flex h-12 items-center justify-center gap-2 rounded-xl px-4 text-xs font-bold text-emerald-800 hover:bg-white"
          >
            <Share2 className="h-4 w-4" />
            Kirim Langsung ke WhatsApp
          </a>
        </div>
      </div>
    </div>
  );
}
