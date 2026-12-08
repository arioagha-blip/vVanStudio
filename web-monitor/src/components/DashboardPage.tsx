import {
  ArrowDownLeft,
  ArrowUpRight,
  Bell,
  ChevronDown,
  ChevronRight,
  Copy,
  FileText,
  FolderSync,
  Mail,
  Plus,
  QrCode,
  Share2,
  ShieldCheck,
  TrendingDown,
  TrendingUp,
  UserCheck,
  Users,
  Wallet,
} from 'lucide-react';
import { formatRupiah, safeImageDataUrl } from '../lib/formatters';
import {
  THEME_PALETTES,
  type KasLedgerItem,
  type LiveClassRoom,
  type LivePaymentConfirmation,
  type LiveQrisSubmission,
  type LiveReminder,
  type PortalPageId,
  type ThemeId,
} from '../types/kasku';

interface DashboardPageProps {
  classRoom: LiveClassRoom;
  isDemo: boolean;
  isTreasurer: boolean;
  currentUid: string;
  userName: string;
  themeId: ThemeId;
  totalIncome: number;
  totalExpense: number;
  netBalance: number;
  ledger: KasLedgerItem[];
  pendingSubmissions: LiveQrisSubmission[];
  pendingConfirmations: LivePaymentConfirmation[];
  reminders?: LiveReminder[];
  unpaidCount?: number;
  onOpenClassSelector: () => void;
  onNavigatePage: (page: PortalPageId) => void;
  onOpenCashIn: () => void;
  onOpenCashOut: () => void;
  onOpenReminder: () => void;
  onApproveQris: (sub: LiveQrisSubmission) => void;
  onVerifyConfirmation: (conf: LivePaymentConfirmation, approve: boolean) => void;
  onCopyCode: () => void;
  onToast: (msg: string, isError?: boolean) => void;
}

export function DashboardPage({
  classRoom,
  isDemo,
  isTreasurer,
  currentUid,
  userName,
  themeId,
  totalIncome,
  totalExpense,
  netBalance,
  ledger,
  pendingSubmissions,
  pendingConfirmations,
  reminders = [],
  unpaidCount = 0,
  onOpenClassSelector,
  onNavigatePage,
  onOpenCashIn,
  onOpenCashOut,
  onOpenReminder,
  onApproveQris,
  onVerifyConfirmation,
  onCopyCode,
}: DashboardPageProps) {
  const palette = THEME_PALETTES[themeId];
  const isOwner = classRoom.treasurerUid === currentUid;
  const roleLabel = isDemo
    ? 'Bendahara • Demo'
    : isOwner
    ? 'Bendahara Utama'
    : isTreasurer
    ? 'Tim Bendahara'
    : 'Anggota Kelas';

  const pendingTotal = pendingSubmissions.length + pendingConfirmations.length;

  return (
    <div className="space-y-5">
      {/* Top Header: Class Selector Dropdown + Avatar */}
      <div className="flex items-center justify-between gap-3">
        <button
          type="button"
          onClick={onOpenClassSelector}
          className="glass-card flex min-w-0 flex-1 items-center gap-3 rounded-2xl px-3.5 py-2.5 text-left transition hover:bg-white/85"
        >
          <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-emerald-100/90 text-sm font-extrabold text-emerald-800">
            {classRoom.name.slice(0, 2).toUpperCase()}
          </span>
          <div className="min-w-0 flex-1">
            <div className="flex items-center gap-1.5">
              <span className="truncate text-sm font-extrabold text-slate-900 sm:text-base">
                {classRoom.name}
              </span>
              <ChevronDown className="h-4 w-4 shrink-0 text-slate-500" />
            </div>
            <p className="truncate text-xs font-medium text-slate-600">
              {roleLabel} • {classRoom.treasurerName}
            </p>
          </div>
        </button>

        <button
          type="button"
          onClick={onCopyCode}
          className="glass-card flex shrink-0 items-center gap-1.5 rounded-2xl px-3 py-3 text-xs font-bold text-emerald-800 transition hover:bg-white/90"
          title="Salin Kode Kelas"
        >
          <span className="font-mono">{classRoom.classCode}</span>
          <Copy className="h-3.5 w-3.5" />
        </button>

        <button
          type="button"
          onClick={() => onNavigatePage('tim')}
          title={userName}
          className="glass-card hidden h-11 w-11 shrink-0 items-center justify-center rounded-full text-sm font-extrabold text-emerald-800 sm:flex"
        >
          {(userName || 'K').slice(0, 1).toUpperCase()}
        </button>
      </div>

      {/* Hero Emerald Balance Card */}
      <section
        className={`glass-hero relative overflow-hidden rounded-3xl bg-gradient-to-br ${palette.heroGradient} p-6 text-white`}
      >
        <div
          aria-hidden="true"
          className="pointer-events-none absolute -right-10 -top-12 h-44 w-44 rounded-full bg-white/15 blur-2xl"
        />
        <div className="relative flex items-center justify-between gap-3">
          <div className="flex items-center gap-2 text-xs font-semibold text-white/90">
            <Wallet className="h-4 w-4" />
            <span>Saldo Kas Saat Ini</span>
          </div>
          <span className="inline-flex items-center gap-1.5 rounded-full border border-white/30 bg-white/15 px-3 py-1 text-[11px] font-bold backdrop-blur-md">
            <span className="h-2 w-2 rounded-full bg-emerald-300" />
            {isDemo ? 'Demo Sandbox' : 'Online'}
          </span>
        </div>

        <p className="font-money relative mt-3 text-3xl font-extrabold tracking-tight sm:text-4xl">
          {formatRupiah(netBalance)}
        </p>

        <div className="relative mt-5 grid grid-cols-2 gap-3">
          <button
            type="button"
            onClick={onOpenCashIn}
            className="glass-hero-tile rounded-2xl p-3.5 text-left transition hover:bg-white/25"
          >
            <div className="flex items-center justify-between text-xs font-medium text-emerald-100">
              <span>Pemasukan</span>
              <TrendingUp className="h-4 w-4 text-emerald-200" />
            </div>
            <p className="font-money mt-1.5 text-base font-extrabold text-white sm:text-lg">
              {formatRupiah(totalIncome)}
            </p>
          </button>

          <button
            type="button"
            onClick={onOpenCashOut}
            className="glass-hero-tile rounded-2xl p-3.5 text-left transition hover:bg-white/25"
          >
            <div className="flex items-center justify-between text-xs font-medium text-rose-100">
              <span>Pengeluaran</span>
              <TrendingDown className="h-4 w-4 text-rose-200" />
            </div>
            <p className="font-money mt-1.5 text-base font-extrabold text-white sm:text-lg">
              {formatRupiah(totalExpense)}
            </p>
          </button>
        </div>
      </section>

      {/* 3 Quick Action Buttons */}
      <section className="grid grid-cols-3 gap-3">
        <button
          type="button"
          onClick={() => onNavigatePage('iuran')}
          className="glass-card flex flex-col items-center justify-center gap-2 rounded-2xl p-3.5 text-center transition hover:-translate-y-0.5 hover:bg-white/90"
        >
          <span className="flex h-11 w-11 items-center justify-center rounded-full bg-sky-100 text-sky-700">
            <QrCode className="h-5 w-5" />
          </span>
          <span className="text-xs font-bold text-slate-800">Bayar Iuran</span>
        </button>

        <button
          type="button"
          onClick={onOpenCashIn}
          className="glass-card flex flex-col items-center justify-center gap-2 rounded-2xl p-3.5 text-center transition hover:-translate-y-0.5 hover:bg-white/90"
        >
          <span className="flex h-11 w-11 items-center justify-center rounded-full bg-emerald-100 text-emerald-700">
            <Plus className="h-5 w-5" />
          </span>
          <span className="text-xs font-bold text-slate-800">Kas Masuk</span>
        </button>

        <button
          type="button"
          onClick={onOpenCashOut}
          className="glass-card flex flex-col items-center justify-center gap-2 rounded-2xl p-3.5 text-center transition hover:-translate-y-0.5 hover:bg-white/90"
        >
          <span className="flex h-11 w-11 items-center justify-center rounded-full bg-rose-100 text-rose-700">
            <TrendingDown className="h-5 w-5" />
          </span>
          <span className="text-xs font-bold text-slate-800">Kas Keluar</span>
        </button>
      </section>

      {/* Pending QRIS / Confirmations Inbox (when treasurer has pending items) */}
      {isTreasurer && pendingTotal > 0 && (
        <section className="glass-card rounded-3xl border border-amber-300/60 bg-amber-50/70 p-4">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2">
              <UserCheck className="h-4 w-4 text-amber-700" />
              <h2 className="text-sm font-extrabold text-amber-950">
                Verifikasi Pembayaran Masuk ({pendingTotal})
              </h2>
            </div>
            <span className="rounded-full bg-amber-200/80 px-2.5 py-0.5 text-[11px] font-bold text-amber-900">
              Menunggu
            </span>
          </div>

          <div className="mt-3 space-y-2">
            {pendingSubmissions.slice(0, 3).map((sub) => (
              <div
                key={sub.id}
                className="flex items-center justify-between gap-3 rounded-2xl bg-white/80 p-3 shadow-xs"
              >
                <div className="flex min-w-0 items-center gap-2.5">
                  {safeImageDataUrl(sub.proofImageBase64) && (
                    <img
                      src={safeImageDataUrl(sub.proofImageBase64)}
                      alt={`Bukti ${sub.memberName}`}
                      className="h-10 w-10 shrink-0 rounded-xl border border-slate-200 object-cover"
                    />
                  )}
                  <div className="min-w-0">
                    <p className="truncate text-xs font-bold text-slate-900">{sub.memberName}</p>
                    <p className="font-money text-xs font-bold text-emerald-700">
                      {formatRupiah(sub.amount)} • QRIS
                    </p>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => onApproveQris(sub)}
                  className="shrink-0 rounded-xl bg-emerald-700 px-3 py-1.5 text-xs font-bold text-white hover:bg-emerald-800"
                >
                  Setujui
                </button>
              </div>
            ))}

            {pendingConfirmations.slice(0, 5).map((conf) => (
              <div
                key={conf.id}
                className="flex flex-wrap items-center justify-between gap-2 rounded-2xl bg-white/80 p-3 shadow-xs"
              >
                <div className="min-w-0">
                  <p className="truncate text-xs font-bold text-slate-900">{conf.memberName}</p>
                  <p className="font-money text-xs font-bold text-sky-700">
                    {formatRupiah(conf.amount)} • Konfirmasi Web
                  </p>
                </div>
                <div className="flex shrink-0 items-center gap-1.5">
                  <button
                    type="button"
                    onClick={() => onVerifyConfirmation(conf, false)}
                    className="rounded-xl bg-rose-100 px-2.5 py-1.5 text-xs font-bold text-rose-700 hover:bg-rose-200"
                  >
                    Tolak
                  </button>
                  <button
                    type="button"
                    onClick={() => onVerifyConfirmation(conf, true)}
                    className="rounded-xl bg-emerald-700 px-3 py-1.5 text-xs font-bold text-white hover:bg-emerald-800"
                  >
                    Verifikasi
                  </button>
                </div>
              </div>
            ))}
          </div>
        </section>
      )}

      {/* Reminder Shortcut for Treasurer + Latest Reminder Banner */}
      {isTreasurer ? (
        <button
          type="button"
          onClick={onOpenReminder}
          className="glass-card flex w-full items-center justify-between gap-3 rounded-2xl border border-amber-200/80 bg-amber-50/55 p-3.5 text-left transition hover:bg-amber-50/90"
        >
          <div className="flex min-w-0 items-center gap-3">
            <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-amber-100 text-amber-800">
              <Mail className="h-5 w-5" />
            </span>
            <div className="min-w-0">
              <p className="text-sm font-bold text-slate-900">
                Kirim Pengingat Email &amp; Notifikasi ({unpaidCount} belum lunas)
              </p>
              <p className="truncate text-xs text-slate-600">
                Ingatkan siswa lewat Email, notifikasi aplikasi KasKU, atau banner laporan web.
              </p>
            </div>
          </div>
          <ChevronRight className="h-4 w-4 shrink-0 text-amber-700" />
        </button>
      ) : (
        reminders.length > 0 && (
          <section className="glass-card rounded-2xl border border-amber-200/80 bg-amber-50/75 p-3.5">
            <div className="flex items-start gap-2.5">
              <Bell className="mt-0.5 h-4 w-4 shrink-0 text-amber-700" />
              <div className="min-w-0 flex-1">
                <p className="text-xs font-extrabold text-amber-950">{reminders[0].title}</p>
                <p className="mt-0.5 whitespace-pre-line text-xs text-amber-900/90">
                  {reminders[0].message}
                </p>
              </div>
            </div>
          </section>
        )
      )}

      {/* Menu Pengelolaan */}
      <section className="space-y-2.5">
        <h2 className="px-1 text-sm font-extrabold text-slate-900">Menu Pengelolaan</h2>
        <div className="grid gap-2.5 sm:grid-cols-2">
          {[
            {
              page: 'iuran' as PortalPageId,
              title: 'Daftar Siswa',
              desc: 'Kelola siswa & status iuran per bulan',
              icon: Users,
              iconClass: 'bg-sky-100 text-sky-700',
            },
            {
              page: 'transaksi' as PortalPageId,
              title: 'Laporan',
              desc: 'Catat kas masuk, keluar & rekap saldo',
              icon: FileText,
              iconClass: 'bg-emerald-100 text-emerald-700',
            },
            {
              page: 'tim' as PortalPageId,
              title: 'Tim Bendahara',
              desc: 'User ID & kolaborasi pengelola kelas',
              icon: ShieldCheck,
              iconClass: 'bg-violet-100 text-violet-700',
            },
            {
              page: 'bagikan' as PortalPageId,
              title: 'Bagikan Link / QR',
              desc: 'QR kode laporan & format pesan WhatsApp',
              icon: Share2,
              iconClass: 'bg-teal-100 text-teal-700',
            },
            {
              page: 'backup' as PortalPageId,
              title: 'Backup & Ekspor',
              desc: 'Unduh PDF, Excel (.xlsx), dan .kasbackup',
              icon: FolderSync,
              iconClass: 'bg-amber-100 text-amber-700',
            },
          ].map((item) => {
            const Icon = item.icon;
            return (
              <button
                key={item.page}
                type="button"
                onClick={() => onNavigatePage(item.page)}
                className="glass-card flex items-center gap-3 rounded-2xl p-3.5 text-left transition hover:bg-white/90"
              >
                <span className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-xl ${item.iconClass}`}>
                  <Icon className="h-5 w-5" />
                </span>
                <div className="min-w-0 flex-1">
                  <p className="text-sm font-bold text-slate-900">{item.title}</p>
                  <p className="truncate text-xs text-slate-600">{item.desc}</p>
                </div>
                <ChevronRight className="h-4 w-4 shrink-0 text-slate-400" />
              </button>
            );
          })}
        </div>
      </section>

      {/* Transaksi Terbaru */}
      <section className="space-y-2.5">
        <div className="flex items-center justify-between px-1">
          <h2 className="text-sm font-extrabold text-slate-900">Transaksi Terbaru</h2>
          <button
            type="button"
            onClick={() => onNavigatePage('transaksi')}
            className="text-xs font-bold text-emerald-700 hover:underline"
          >
            Catat Baru
          </button>
        </div>

        <div className="glass-card divide-y divide-white/60 rounded-3xl">
          {ledger.length === 0 ? (
            <p className="p-5 text-center text-xs text-slate-500">
              Belum ada mutasi kas tercatat untuk kelas ini.
            </p>
          ) : (
            ledger.slice(0, 8).map((tx) => {
              const isExp = tx.type === 'EXPENSE';
              return (
                <div key={tx.id} className="flex items-center gap-3 p-3.5">
                  <span
                    className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-xl ${
                      isExp
                        ? 'bg-rose-100/90 text-rose-700'
                        : 'bg-emerald-100/90 text-emerald-700'
                    }`}
                  >
                    {isExp ? (
                      <ArrowUpRight className="h-5 w-5" />
                    ) : (
                      <ArrowDownLeft className="h-5 w-5" />
                    )}
                  </span>
                  <div className="min-w-0 flex-1">
                    <p className="truncate text-sm font-bold text-slate-900">{tx.title}</p>
                    <p className="truncate text-xs text-slate-500">
                      {tx.dateLabel} • {tx.subtitle}
                    </p>
                  </div>
                  <p
                    className={`font-money shrink-0 text-sm font-extrabold ${
                      isExp ? 'text-rose-600' : 'text-emerald-700'
                    }`}
                  >
                    {isExp ? '-' : '+'}
                    {formatRupiah(tx.amount)}
                  </p>
                </div>
              );
            })
          )}
        </div>
      </section>
    </div>
  );
}
