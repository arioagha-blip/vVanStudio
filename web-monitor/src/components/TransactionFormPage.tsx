import { useMemo, useState, type FormEvent } from 'react';
import { ArrowDownLeft, ArrowUpRight, Plus, Save } from 'lucide-react';
import { formatRupiah } from '../lib/formatters';
import type { KasLedgerItem, LivePeriod } from '../types/kasku';

interface TransactionFormPageProps {
  initialIsIncome: boolean;
  periods: LivePeriod[];
  activePeriodId: string;
  customCategories: string[];
  recentLedger: KasLedgerItem[];
  isTreasurer: boolean;
  busy: boolean;
  onSaveTransaction: (data: {
    isIncome: boolean;
    periodId: string;
    title: string;
    category: string;
    amount: number;
    dateLabel: string;
    note: string;
  }) => Promise<void>;
  onAddCategory: (category: string) => Promise<void>;
}

export function TransactionFormPage({
  initialIsIncome,
  periods,
  activePeriodId,
  customCategories,
  recentLedger,
  isTreasurer,
  busy,
  onSaveTransaction,
  onAddCategory,
}: TransactionFormPageProps) {
  const [isIncome, setIsIncome] = useState(initialIsIncome);
  const [amountText, setAmountText] = useState('');
  const [title, setTitle] = useState('');
  const [periodId, setPeriodId] = useState(activePeriodId || periods[0]?.id || 'kas_umum');

  const defaultCats = isIncome
    ? ['Iuran Tambahan', 'Donasi / Hibah', 'Dana Usaha Kelas', 'Sisa Kegiatan']
    : ['Perlengkapan Kelas', 'Acara & Transport', 'Akademik', 'Konsumsi', 'Lainnya'];

  const allCategories = useMemo(
    () => Array.from(new Set([...defaultCats, ...customCategories])),
    [defaultCats, customCategories]
  );

  const [category, setCategory] = useState(allCategories[0] || 'Lainnya');
  const [showAddCategory, setShowAddCategory] = useState(false);
  const [newCategoryName, setNewCategoryName] = useState('');
  const [dateLabel, setDateLabel] = useState(() =>
    new Intl.DateTimeFormat('id-ID', {
      day: '2-digit',
      month: 'short',
      year: 'numeric',
    }).format(new Date())
  );
  const [note, setNote] = useState('');

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    const numericAmount = Number(amountText.replace(/\D/g, '')) || 0;
    if (!title.trim() || numericAmount <= 0) return;
    await onSaveTransaction({
      isIncome,
      periodId: periodId || activePeriodId || 'kas_umum',
      title: title.trim(),
      category,
      amount: numericAmount,
      dateLabel,
      note: note.trim(),
    });
    setAmountText('');
    setTitle('');
    setNote('');
  };

  return (
    <div className="space-y-5">
      <div className="glass-card rounded-3xl p-5 sm:p-6">
        <h1 className="text-xl font-extrabold text-slate-900">Catat Pemasukan / Pengeluaran Kas</h1>
        <p className="mt-0.5 text-xs text-slate-600">
          Catat kas masuk selain iuran siswa atau pengeluaran kelas dengan kategori &amp; catatan lengkap.
        </p>

        {/* Segmented Control Pemasukan (+) | Pengeluaran (-) */}
        <div className="glass-card-subtle mt-4 grid grid-cols-2 gap-1.5 rounded-2xl p-1.5">
          <button
            type="button"
            onClick={() => setIsIncome(true)}
            className={`inline-flex h-11 items-center justify-center gap-1.5 rounded-xl text-xs font-extrabold transition ${
              isIncome
                ? 'bg-emerald-700 text-white shadow-sm'
                : 'text-slate-700 hover:bg-white/60'
            }`}
          >
            <ArrowDownLeft className="h-4 w-4" />
            Pemasukan (+)
          </button>
          <button
            type="button"
            onClick={() => setIsIncome(false)}
            className={`inline-flex h-11 items-center justify-center gap-1.5 rounded-xl text-xs font-extrabold transition ${
              !isIncome
                ? 'bg-rose-600 text-white shadow-sm'
                : 'text-slate-700 hover:bg-white/60'
            }`}
          >
            <ArrowUpRight className="h-4 w-4" />
            Pengeluaran (-)
          </button>
        </div>

        <form onSubmit={handleSubmit} className="mt-5 space-y-4">
          <div>
            <label className="block text-xs font-bold text-slate-700">Nominal Transaksi (Rp)</label>
            <input
              type="number"
              min={100}
              required
              disabled={!isTreasurer}
              value={amountText}
              onChange={(e) => setAmountText(e.target.value)}
              placeholder="Contoh: 50000"
              className="glass-input font-money mt-1.5 w-full rounded-2xl px-4 py-3 text-xl font-extrabold text-slate-900"
            />
          </div>

          <div>
            <label className="block text-xs font-bold text-slate-700">Judul / Keperluan</label>
            <input
              type="text"
              required
              disabled={!isTreasurer}
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder={
                isIncome
                  ? 'Misal: Laba bazar makanan kelas atau donasi'
                  : 'Misal: Beli spidol boardmarker & fotokopi modul'
              }
              className="glass-input mt-1.5 w-full rounded-xl px-3.5 py-2.5 text-sm font-medium"
            />
          </div>

          <div>
            <div className="flex items-center justify-between">
              <label className="text-xs font-bold text-slate-700">Kategori</label>
              {isTreasurer && (
                <button
                  type="button"
                  onClick={() => setShowAddCategory((v) => !v)}
                  className="inline-flex items-center gap-1 text-xs font-bold text-emerald-700 hover:underline"
                >
                  <Plus className="h-3.5 w-3.5" /> Tambah
                </button>
              )}
            </div>

            {showAddCategory && (
              <div className="mt-2 flex gap-2">
                <input
                  type="text"
                  value={newCategoryName}
                  onChange={(e) => setNewCategoryName(e.target.value)}
                  placeholder="Nama kategori baru..."
                  className="glass-input flex-1 rounded-xl px-3 py-2 text-xs font-medium"
                />
                <button
                  type="button"
                  onClick={async () => {
                    if (newCategoryName.trim().length < 2) return;
                    const clean = newCategoryName.trim();
                    await onAddCategory(clean);
                    setCategory(clean);
                    setNewCategoryName('');
                    setShowAddCategory(false);
                  }}
                  className="rounded-xl bg-emerald-700 px-3.5 text-xs font-bold text-white"
                >
                  Simpan
                </button>
              </div>
            )}

            <div className="mt-2 flex flex-wrap gap-1.5">
              {allCategories.map((cat) => (
                <button
                  key={cat}
                  type="button"
                  onClick={() => setCategory(cat)}
                  className={`rounded-full px-3 py-1.5 text-xs font-bold transition ${
                    category === cat
                      ? 'bg-slate-900 text-white shadow-xs'
                      : 'glass-pill text-slate-700'
                  }`}
                >
                  {cat}
                </button>
              ))}
            </div>
          </div>

          <div className="grid gap-3 sm:grid-cols-2">
            <div>
              <label className="block text-xs font-bold text-slate-700">Tanggal Transaksi</label>
              <input
                type="text"
                required
                disabled={!isTreasurer}
                value={dateLabel}
                onChange={(e) => setDateLabel(e.target.value)}
                className="glass-input mt-1 w-full rounded-xl px-3.5 py-2.5 text-sm font-medium"
              />
            </div>

            {periods.length > 0 && (
              <div>
                <label className="block text-xs font-bold text-slate-700">Tautkan ke Tagihan</label>
                <select
                  disabled={!isTreasurer}
                  value={periodId}
                  onChange={(e) => setPeriodId(e.target.value)}
                  className="glass-input mt-1 w-full rounded-xl px-3.5 py-2.5 text-sm font-medium"
                >
                  {periods.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.title}
                    </option>
                  ))}
                </select>
              </div>
            )}
          </div>

          <div>
            <label className="block text-xs font-bold text-slate-700">
              Catatan Tambahan (Opsional)
            </label>
            <textarea
              rows={2}
              disabled={!isTreasurer}
              value={note}
              onChange={(e) => setNote(e.target.value)}
              placeholder="Nomor kwitansi, nama toko, atau keterangan tambahan..."
              className="glass-input mt-1 w-full rounded-xl p-3 text-sm"
            />
          </div>

          {isTreasurer ? (
            <button
              type="submit"
              disabled={busy}
              className={`inline-flex h-12 w-full items-center justify-center gap-2 rounded-2xl text-sm font-bold text-white shadow-md transition disabled:opacity-50 ${
                isIncome
                  ? 'bg-emerald-700 hover:bg-emerald-800'
                  : 'bg-rose-600 hover:bg-rose-700'
              }`}
            >
              <Save className="h-4 w-4" />
              {busy
                ? 'Menyimpan...'
                : isIncome
                ? 'Simpan Pemasukan (+)'
                : 'Simpan Pengeluaran (-)'}
            </button>
          ) : (
            <p className="rounded-xl bg-amber-50/90 p-3 text-center text-xs font-semibold text-amber-900">
              Hanya Bendahara yang dapat mencatat atau mengubah transaksi kas.
            </p>
          )}
        </form>
      </div>

      {/* Rekap Mutasi */}
      <div className="glass-card divide-y divide-white/60 rounded-3xl">
        <div className="p-4">
          <h2 className="text-sm font-extrabold text-slate-900">
            Riwayat Mutasi Lengkap ({recentLedger.length})
          </h2>
        </div>
        {recentLedger.slice(0, 12).map((tx) => {
          const isExp = tx.type === 'EXPENSE';
          return (
            <div key={tx.id} className="flex items-center justify-between gap-3 px-4 py-3">
              <div className="min-w-0">
                <p className="truncate text-sm font-bold text-slate-900">{tx.title}</p>
                <p className="truncate text-xs text-slate-500">
                  {tx.dateLabel} • {tx.subtitle} • {tx.periodTitle}
                </p>
              </div>
              <span
                className={`font-money shrink-0 text-sm font-extrabold ${
                  isExp ? 'text-rose-600' : 'text-emerald-700'
                }`}
              >
                {isExp ? '-' : '+'}
                {formatRupiah(tx.amount)}
              </span>
            </div>
          );
        })}
      </div>
    </div>
  );
}
