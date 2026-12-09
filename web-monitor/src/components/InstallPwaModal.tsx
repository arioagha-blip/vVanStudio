import { Download, Laptop, RefreshCw, Smartphone, X } from 'lucide-react';

export function InstallPwaModal({
  open,
  onClose,
  canNativeInstall,
  onTriggerNativeInstall,
  currentVersion,
  onForceRefresh,
}: {
  open: boolean;
  onClose: () => void;
  canNativeInstall: boolean;
  onTriggerNativeInstall: () => void;
  currentVersion: string;
  onForceRefresh: () => void;
}) {
  if (!open) return null;

  return (
    <div
      className="no-print glass-modal-backdrop fixed inset-0 z-50 flex items-end justify-center p-0 sm:items-center sm:p-4"
      onClick={onClose}
    >
      <div
        className="glass-sheet w-full max-w-lg rounded-t-3xl px-5 pb-7 pt-3 shadow-2xl sm:rounded-3xl"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="mx-auto mb-3 h-1.5 w-11 rounded-full bg-slate-400/50" />
        <div className="flex items-start justify-between gap-3">
          <div>
            <h2 className="text-lg font-extrabold text-slate-900">Pasang KasKU di Semua Perangkat</h2>
            <p className="mt-0.5 text-xs text-slate-600">
              Berjalan mulus sebagai aplikasi mandiri (PWA) di iPhone, iPad, Mac, Windows, dan Android.
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Tutup"
            className="glass-pill flex h-9 w-9 items-center justify-center rounded-full text-slate-600"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="mt-4 max-h-[75vh] space-y-3 overflow-y-auto pr-0.5 text-xs text-slate-700">
          {canNativeInstall && (
            <button
              type="button"
              onClick={() => {
                onTriggerNativeInstall();
                onClose();
              }}
              className="inline-flex h-12 w-full items-center justify-center gap-2 rounded-xl bg-emerald-700 text-sm font-bold text-white shadow-md hover:bg-emerald-800"
            >
              <Download className="h-4 w-4" />
              Instal Aplikasi KasKU Sekarang
            </button>
          )}

          <div className="glass-card-subtle rounded-2xl p-3.5">
            <div className="flex items-center gap-2 font-bold text-slate-900">
              <Smartphone className="h-4 w-4 text-emerald-700" />
              iPhone &amp; iPad (Safari iOS / iPadOS)
            </div>
            <p className="mt-1 leading-relaxed text-slate-600">
              Buka KasKU di Safari → ketuk tombol <strong>Bagikan (ikon kotak panah atas)</strong> → pilih{' '}
              <strong>Tambahkan ke Layar Utama (Add to Home Screen)</strong>.
            </p>
          </div>

          <div className="glass-card-subtle rounded-2xl p-3.5">
            <div className="flex items-center gap-2 font-bold text-slate-900">
              <Laptop className="h-4 w-4 text-sky-700" />
              macOS (Safari / Chrome) &amp; Windows 11 (Edge / Microsoft Store)
            </div>
            <p className="mt-1 leading-relaxed text-slate-600">
              Di Mac Safari klik <strong>File → Add to Dock</strong>. Di Windows Edge/Chrome klik ikon{' '}
              <strong>Install App (+)</strong> di bilah alamat untuk memasang sebagai aplikasi desktop native.
            </p>
          </div>

          <div className="glass-card-subtle flex flex-col gap-2.5 rounded-2xl p-3.5 sm:flex-row sm:items-center sm:justify-between">
            <div>
              <p className="font-bold text-slate-900">Versi Aplikasi Web</p>
              <p className="mt-0.5 text-[11px] text-slate-600">
                Versi Aktif: <span className="font-mono font-semibold text-slate-800">{currentVersion}</span>
              </p>
            </div>
            <button
              type="button"
              onClick={() => {
                onClose();
                onForceRefresh();
              }}
              className="inline-flex min-h-11 items-center justify-center gap-2 rounded-xl border border-emerald-200 bg-white/80 px-3.5 py-2 text-xs font-bold text-emerald-800 shadow-sm transition hover:bg-emerald-50"
            >
              <RefreshCw className="h-3.5 w-3.5" />
              Cek &amp; Muat Ulang Versi Terbaru
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
