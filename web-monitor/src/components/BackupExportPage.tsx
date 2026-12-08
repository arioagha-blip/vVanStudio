import { useState, type ChangeEvent } from 'react';
import {
  CheckCircle2,
  DatabaseBackup,
  FileSpreadsheet,
  FileText,
  Printer,
  Upload,
} from 'lucide-react';
import {
  buildKasBackupSnapshot,
  downloadKasBackupFile,
  exportRealPdfReport,
  exportRealXlsxReport,
  parseKasBackupJson,
} from '../lib/exporters';
import { compressImageFileToBase64, safeImageDataUrl } from '../lib/formatters';
import type {
  KasBackupSnapshot,
  KasLedgerItem,
  LiveClassRoom,
  LiveExpense,
  LiveIncome,
  LiveMember,
  LivePayment,
  LivePeriod,
} from '../types/kasku';

interface BackupExportPageProps {
  classRoom: LiveClassRoom;
  periods: LivePeriod[];
  members: LiveMember[];
  payments: LivePayment[];
  incomes: LiveIncome[];
  expenses: LiveExpense[];
  ledger: KasLedgerItem[];
  totalIncome: number;
  totalExpense: number;
  netBalance: number;
  isTreasurer: boolean;
  busy: boolean;
  onRestoreBackup: (snapshot: KasBackupSnapshot) => Promise<void>;
  onUpdateQrisImage: (base64: string) => Promise<void>;
  onToast: (msg: string, isError?: boolean) => void;
}

export function BackupExportPage({
  classRoom,
  periods,
  members,
  payments,
  incomes,
  expenses,
  ledger,
  totalIncome,
  totalExpense,
  netBalance,
  isTreasurer,
  busy,
  onRestoreBackup,
  onUpdateQrisImage,
  onToast,
}: BackupExportPageProps) {
  const [restorePreview, setRestorePreview] = useState<KasBackupSnapshot | null>(null);

  const handleSelectBackupFile = async (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const text = await file.text();
      const parsed = parseKasBackupJson(text);
      setRestorePreview(parsed);
      onToast(`File backup "${parsed.className}" terbaca. Konfirmasi untuk memulihkan.`);
    } catch (err) {
      onToast(err instanceof Error ? err.message : 'Gagal membaca file backup.', true);
    } finally {
      e.target.value = '';
    }
  };

  const handleUploadQris = async (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const base64 = await compressImageFileToBase64(file, 330000);
      await onUpdateQrisImage(base64);
      onToast('Gambar QRIS resmi berhasil diperbarui.');
    } catch (err) {
      onToast(err instanceof Error ? err.message : 'Gagal memproses gambar QRIS.', true);
    } finally {
      e.target.value = '';
    }
  };

  return (
    <div className="space-y-5">
      <div className="glass-card rounded-3xl p-5 sm:p-6">
        <h1 className="text-xl font-extrabold text-slate-900">Backup &amp; Export</h1>
        <p className="mt-0.5 text-xs text-slate-600">
          Hasilkan file laporan resmi (.pdf, .xlsx) dan cadangan penuh kelas (.kasbackup) langsung dari perangkat Anda.
        </p>

        <div className="mt-5 grid gap-3 sm:grid-cols-2">
          {/* Export PDF */}
          <button
            type="button"
            onClick={() => {
              exportRealPdfReport({
                classRoom,
                totalIncome,
                totalExpense,
                netBalance,
                ledger,
                members,
                payments,
              });
              onToast('File Laporan PDF (.pdf) berhasil diunduh.');
            }}
            className="glass-card-subtle flex items-center gap-3.5 rounded-2xl p-4 text-left transition hover:bg-white/90"
          >
            <span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-rose-100 text-rose-700">
              <FileText className="h-5 w-5" />
            </span>
            <div>
              <p className="text-sm font-bold text-slate-900">Export Laporan PDF (.pdf)</p>
              <p className="text-xs text-slate-600">Dokumen siap cetak &amp; bagikan</p>
            </div>
          </button>

          {/* Export Excel (.xlsx) */}
          <button
            type="button"
            onClick={() => {
              exportRealXlsxReport({
                classRoom,
                totalIncome,
                totalExpense,
                netBalance,
                ledger,
                members,
                payments,
              });
              onToast('File Excel (.xlsx) 2 sheet berhasil diunduh.');
            }}
            className="glass-card-subtle flex items-center gap-3.5 rounded-2xl p-4 text-left transition hover:bg-white/90"
          >
            <span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-emerald-100 text-emerald-700">
              <FileSpreadsheet className="h-5 w-5" />
            </span>
            <div>
              <p className="text-sm font-bold text-slate-900">Export Laporan Excel (.xlsx)</p>
              <p className="text-xs text-slate-600">Workbook multi-sheet transaksi &amp; siswa</p>
            </div>
          </button>

          {/* Buat File Backup (.kasbackup) */}
          <button
            type="button"
            onClick={() => {
              const snap = buildKasBackupSnapshot({
                classRoom,
                periods,
                members,
                payments,
                incomes,
                expenses,
              });
              downloadKasBackupFile(snap);
              onToast('File cadangan .kasbackup berhasil diunduh.');
            }}
            className="glass-card-subtle flex items-center gap-3.5 rounded-2xl p-4 text-left transition hover:bg-white/90"
          >
            <span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-sky-100 text-sky-700">
              <DatabaseBackup className="h-5 w-5" />
            </span>
            <div>
              <p className="text-sm font-bold text-slate-900">Buat File Backup (.kasbackup)</p>
              <p className="text-xs text-slate-600">Simpan seluruh data tagihan &amp; siswa</p>
            </div>
          </button>

          {/* Import & Restore Data */}
          <label
            className={`glass-card-subtle flex items-center gap-3.5 rounded-2xl p-4 text-left transition ${
              isTreasurer ? 'cursor-pointer hover:bg-white/90' : 'opacity-60'
            }`}
          >
            <span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-violet-100 text-violet-700">
              <Upload className="h-5 w-5" />
            </span>
            <div>
              <p className="text-sm font-bold text-slate-900">Import &amp; Restore Data</p>
              <p className="text-xs text-slate-600">Pulihkan dari file .kasbackup</p>
            </div>
            <input
              type="file"
              accept=".kasbackup,.json,application/json"
              disabled={!isTreasurer}
              onChange={handleSelectBackupFile}
              className="hidden"
            />
          </label>
        </div>

        {/* Print button */}
        <button
          type="button"
          onClick={() => window.print()}
          className="glass-pill mt-4 inline-flex h-11 w-full items-center justify-center gap-2 rounded-xl text-xs font-bold text-slate-800"
        >
          <Printer className="h-4 w-4" />
          Cetak Ringkasan Halaman (Ctrl / Cmd + P)
        </button>
      </div>

      {/* Restore Preview Box */}
      {restorePreview && (
        <div className="glass-card rounded-3xl border border-emerald-400/60 bg-emerald-50/75 p-5">
          <div className="flex items-start gap-2.5">
            <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0 text-emerald-700" />
            <div className="min-w-0 flex-1">
              <h2 className="text-sm font-extrabold text-slate-900">
                Pratinjau Backup: {restorePreview.className}
              </h2>
              <p className="mt-1 text-xs text-slate-700">
                Berisi {restorePreview.members.length} siswa, {restorePreview.periods.length} tagihan,{' '}
                {restorePreview.incomes.length + restorePreview.expenses.length} mutasi kas.
              </p>
              <div className="mt-3 flex gap-2">
                <button
                  type="button"
                  disabled={busy}
                  onClick={async () => {
                    await onRestoreBackup(restorePreview);
                    setRestorePreview(null);
                  }}
                  className="rounded-xl bg-emerald-700 px-4 py-2 text-xs font-bold text-white hover:bg-emerald-800 disabled:opacity-50"
                >
                  {busy ? 'Memulihkan...' : 'Konfirmasi Restore ke Kelas Ini'}
                </button>
                <button
                  type="button"
                  onClick={() => setRestorePreview(null)}
                  className="glass-pill rounded-xl px-4 py-2 text-xs font-bold text-slate-700"
                >
                  Batal
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Pengaturan Gambar QRIS Kelas */}
      {isTreasurer && (
        <div className="glass-card rounded-3xl p-5">
          <h2 className="text-sm font-extrabold text-slate-900">QRIS Resmi Pembayaran Kas</h2>
          <p className="mt-0.5 text-xs text-slate-600">
            Gambar QRIS ini tampil di Link Laporan Publik &amp; Portal Web Monitor anggota.
          </p>
          <div className="mt-4 flex flex-wrap items-center gap-4">
            {safeImageDataUrl(classRoom.qrisImageBase64) ? (
              <img
                src={safeImageDataUrl(classRoom.qrisImageBase64)}
                alt="QRIS Kelas"
                className="h-24 w-24 rounded-2xl border border-white bg-white p-1.5 object-contain shadow-xs"
              />
            ) : (
              <div className="flex h-24 w-24 items-center justify-center rounded-2xl bg-slate-100 text-[11px] font-semibold text-slate-500">
                Belum ada QRIS
              </div>
            )}
            <label className="glass-pill inline-flex h-11 cursor-pointer items-center gap-2 rounded-xl px-4 text-xs font-bold text-emerald-800">
              <Upload className="h-4 w-4" />
              Ganti Gambar QRIS Kelas
              <input
                type="file"
                accept="image/*"
                onChange={handleUploadQris}
                className="hidden"
              />
            </label>
          </div>
        </div>
      )}
    </div>
  );
}
