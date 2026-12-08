import { useEffect, useState, type FormEvent, type ReactNode } from 'react';
import {
  Bell,
  Check,
  Copy,
  Download,
  Laptop,
  Mail,
  Plus,
  RefreshCw,
  Send,
  ShieldCheck,
  Smartphone,
  UserPlus,
  Users,
  X,
} from 'lucide-react';
import { formatRupiah } from '../lib/formatters';
import { PERIOD_SCHEME_LABELS, type LiveClassRoom, type LiveMember, type PeriodScheme } from '../types/kasku';

function GlassSheetModal({
  open,
  onClose,
  title,
  subtitle,
  children,
}: {
  open: boolean;
  onClose: () => void;
  title: string;
  subtitle?: string;
  children: ReactNode;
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
            <h2 className="text-lg font-extrabold text-slate-900">{title}</h2>
            {subtitle && <p className="mt-0.5 text-xs text-slate-600">{subtitle}</p>}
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
        <div className="mt-4 max-h-[75vh] overflow-y-auto pr-0.5">{children}</div>
      </div>
    </div>
  );
}

export function ClassSelectorSheet({
  open,
  onClose,
  classes,
  activeClassId,
  currentUid,
  isDemo,
  onSelectClass,
  onOpenCreateClass,
  onOpenJoinClass,
  onSwitchToDemo,
}: {
  open: boolean;
  onClose: () => void;
  classes: LiveClassRoom[];
  activeClassId: string;
  currentUid: string;
  isDemo: boolean;
  onSelectClass: (id: string) => void;
  onOpenCreateClass: () => void;
  onOpenJoinClass: () => void;
  onSwitchToDemo?: () => void;
}) {
  return (
    <GlassSheetModal
      open={open}
      onClose={onClose}
      title="Pilih Kelas / Komunitas"
      subtitle={
        isDemo
          ? 'Sedang dalam Mode Demo Lokal. Anda bisa masuk Google atau mencoba fitur bendahara penuh.'
          : 'Beralih antar ruang kas kelas atau komunitas yang Anda kelola.'
      }
    >
      <div className="space-y-2.5">
        {classes.map((cls) => {
          const active = cls.id === activeClassId;
          const isOwner = cls.treasurerUid === currentUid;
          const isCo = (cls.coTreasurerUids || []).includes(currentUid);
          const role = isDemo
            ? 'Bendahara • Demo'
            : isOwner
            ? 'Bendahara Utama'
            : isCo
            ? 'Tim Bendahara'
            : 'Anggota';
          return (
            <button
              key={cls.id}
              type="button"
              onClick={() => {
                onSelectClass(cls.id);
                onClose();
              }}
              className={`flex w-full items-center justify-between gap-3 rounded-2xl border p-3.5 text-left transition ${
                active
                  ? 'border-emerald-500/70 bg-emerald-50/85 shadow-sm'
                  : 'border-white/75 bg-white/65 hover:bg-white/90'
              }`}
            >
              <div className="min-w-0">
                <p className="truncate text-sm font-bold text-slate-900">{cls.name}</p>
                <p className="mt-0.5 text-xs text-slate-600">
                  {role} • Kode: <span className="font-mono font-semibold">{cls.classCode}</span>
                </p>
              </div>
              {active && (
                <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-emerald-600 text-white">
                  <Check className="h-4 w-4" />
                </span>
              )}
            </button>
          );
        })}

        <div className="grid grid-cols-2 gap-2.5 pt-2">
          <button
            type="button"
            onClick={() => {
              onClose();
              onOpenCreateClass();
            }}
            className="inline-flex h-11 items-center justify-center gap-1.5 rounded-xl bg-emerald-700 px-3 text-xs font-bold text-white shadow-sm hover:bg-emerald-800"
          >
            <Plus className="h-4 w-4" />
            Buat Kelas Baru
          </button>
          <button
            type="button"
            onClick={() => {
              onClose();
              onOpenJoinClass();
            }}
            className="glass-card-subtle inline-flex h-11 items-center justify-center gap-1.5 rounded-xl px-3 text-xs font-bold text-slate-800 hover:bg-white"
          >
            <Users className="h-4 w-4" />
            Gabung Kode
          </button>
        </div>

        {onSwitchToDemo && !isDemo && (
          <button
            type="button"
            onClick={() => {
              onClose();
              onSwitchToDemo();
            }}
            className="mt-1 w-full rounded-xl border border-slate-200/80 bg-white/50 py-2.5 text-xs font-semibold text-slate-600 hover:bg-white/80"
          >
            Buka Mode Demo Sandbox Offline
          </button>
        )}
      </div>
    </GlassSheetModal>
  );
}

const MONTH_OPTIONS = ['Jan', 'Feb', 'Mar', 'Apr', 'Mei', 'Jun', 'Jul', 'Agu', 'Sep', 'Okt', 'Nov', 'Des'];

export function NewBillSheet({
  open,
  onClose,
  defaultFee,
  busy,
  onSubmit,
}: {
  open: boolean;
  onClose: () => void;
  defaultFee: number;
  busy: boolean;
  onSubmit: (data: {
    title: string;
    scheme: PeriodScheme;
    targetAmount: number;
    dueDateLabel: string;
    startMonth?: number;
    startYear?: number;
    endMonth?: number;
    endYear?: number;
  }) => void;
}) {
  const now = new Date();
  const curM = now.getMonth() + 1;
  const curY = now.getFullYear();

  const [title, setTitle] = useState('');
  const [fee, setFee] = useState(String(defaultFee || 10000));
  const [scheme, setScheme] = useState<PeriodScheme>('BULANAN');
  const [dueDateLabel, setDueDateLabel] = useState('Tiap tanggal 10');
  const [startMonth, setStartMonth] = useState(curM);
  const [startYear, setStartYear] = useState(curY);
  const [endMonth, setEndMonth] = useState(((curM + 2 - 1) % 12) + 1);
  const [endYear, setEndYear] = useState(curM + 2 > 12 ? curY + 1 : curY);

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();
    const numericFee = Number(fee.replace(/\D/g, '')) || 0;
    if (title.trim().length < 2 || numericFee <= 0) return;
    onSubmit({
      title: title.trim(),
      scheme,
      targetAmount: numericFee,
      dueDateLabel,
      startMonth: scheme === 'BULANAN' ? startMonth : undefined,
      startYear: scheme === 'BULANAN' ? startYear : undefined,
      endMonth: scheme === 'BULANAN' ? endMonth : undefined,
      endYear: scheme === 'BULANAN' ? endYear : undefined,
    });
    setTitle('');
  };

  return (
    <GlassSheetModal
      open={open}
      onClose={onClose}
      title="Buat Tagihan Kas Baru"
      subtitle="Atur nominal dan skema periode untuk memantau chip status Lunas / Belum per siswa."
    >
      <form onSubmit={handleSubmit} className="space-y-4">
        <div>
          <label className="block text-xs font-bold text-slate-700">Nama Tagihan</label>
          <input
            type="text"
            required
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="Misal: Kas Semester Genap atau Iuran Baksos"
            className="glass-input mt-1 w-full rounded-xl px-3.5 py-2.5 text-sm font-medium"
          />
        </div>

        <div>
          <label className="block text-xs font-bold text-slate-700">Nominal per Periode (Rp)</label>
          <input
            type="number"
            min={500}
            required
            value={fee}
            onChange={(e) => setFee(e.target.value)}
            className="glass-input font-money mt-1 w-full rounded-xl px-3.5 py-2.5 text-sm font-bold"
          />
        </div>

        <div>
          <label className="block text-xs font-bold text-slate-700">Skema Periode</label>
          <div className="mt-1.5 grid grid-cols-2 gap-2">
            {(['MINGGUAN', 'BULANAN', 'SEKALI_BAYAR', 'TABUNGAN'] as PeriodScheme[]).map((s) => (
              <button
                key={s}
                type="button"
                onClick={() => setScheme(s)}
                className={`h-10 rounded-xl border text-xs font-bold transition ${
                  scheme === s
                    ? 'border-emerald-600 bg-emerald-600 text-white shadow-sm'
                    : 'border-white/75 bg-white/70 text-slate-700 hover:bg-white'
                }`}
              >
                {PERIOD_SCHEME_LABELS[s]}
              </button>
            ))}
          </div>
        </div>

        {scheme === 'BULANAN' && (
          <div className="glass-card-subtle space-y-3 rounded-2xl p-3.5">
            <p className="text-xs font-bold text-slate-800">Rentang Bulan &amp; Tahun</p>
            <div className="grid grid-cols-2 gap-2.5">
              <div>
                <span className="text-[11px] font-semibold text-slate-500">Mulai Bulan</span>
                <div className="mt-1 flex gap-1.5">
                  <select
                    value={startMonth}
                    onChange={(e) => setStartMonth(Number(e.target.value))}
                    className="glass-input flex-1 rounded-lg px-2 py-1.5 text-xs font-semibold"
                  >
                    {MONTH_OPTIONS.map((m, idx) => (
                      <option key={m} value={idx + 1}>{m}</option>
                    ))}
                  </select>
                  <input
                    type="number"
                    value={startYear}
                    onChange={(e) => setStartYear(Number(e.target.value) || curY)}
                    className="glass-input w-20 rounded-lg px-2 py-1.5 text-xs font-semibold"
                  />
                </div>
              </div>
              <div>
                <span className="text-[11px] font-semibold text-slate-500">Sampai Bulan</span>
                <div className="mt-1 flex gap-1.5">
                  <select
                    value={endMonth}
                    onChange={(e) => setEndMonth(Number(e.target.value))}
                    className="glass-input flex-1 rounded-lg px-2 py-1.5 text-xs font-semibold"
                  >
                    {MONTH_OPTIONS.map((m, idx) => (
                      <option key={m} value={idx + 1}>{m}</option>
                    ))}
                  </select>
                  <input
                    type="number"
                    value={endYear}
                    onChange={(e) => setEndYear(Number(e.target.value) || curY)}
                    className="glass-input w-20 rounded-lg px-2 py-1.5 text-xs font-semibold"
                  />
                </div>
              </div>
            </div>
          </div>
        )}

        <div>
          <label className="block text-xs font-bold text-slate-700">Batas Waktu / Keterangan</label>
          <input
            type="text"
            value={dueDateLabel}
            onChange={(e) => setDueDateLabel(e.target.value)}
            className="glass-input mt-1 w-full rounded-xl px-3.5 py-2.5 text-sm font-medium"
          />
        </div>

        <button
          type="submit"
          disabled={busy}
          className="inline-flex h-12 w-full items-center justify-center rounded-xl bg-emerald-700 text-sm font-bold text-white shadow-md hover:bg-emerald-800 disabled:opacity-50"
        >
          {busy ? 'Menyimpan Tagihan...' : 'Simpan Tagihan Baru'}
        </button>
      </form>
    </GlassSheetModal>
  );
}

export function AddTreasurerSheet({
  open,
  onClose,
  busy,
  onSubmit,
}: {
  open: boolean;
  onClose: () => void;
  busy: boolean;
  onSubmit: (emailOrUid: string) => void;
}) {
  const [emailOrUid, setEmailOrUid] = useState('');

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();
    if (emailOrUid.trim().length < 4) return;
    onSubmit(emailOrUid.trim());
    setEmailOrUid('');
  };

  return (
    <GlassSheetModal
      open={open}
      onClose={onClose}
      title="Tambah Bendahara"
      subtitle="Masukkan Email Google (yang sudah login KasKU) atau salin User ID rekan Anda."
    >
      <form onSubmit={handleSubmit} className="space-y-4">
        <div>
          <label className="block text-xs font-bold text-slate-700">Email Google atau User ID</label>
          <input
            type="text"
            required
            value={emailOrUid}
            onChange={(e) => setEmailOrUid(e.target.value)}
            placeholder="wakil.bendahara@gmail.com atau UID..."
            className="glass-input mt-1.5 w-full rounded-xl px-3.5 py-3 text-sm font-medium"
          />
        </div>
        <button
          type="submit"
          disabled={busy || emailOrUid.trim().length < 4}
          className="inline-flex h-12 w-full items-center justify-center gap-2 rounded-xl bg-emerald-700 text-sm font-bold text-white shadow-md hover:bg-emerald-800 disabled:opacity-50"
        >
          <UserPlus className="h-4 w-4" />
          {busy ? 'Menambahkan...' : 'Tambahkan Bendahara'}
        </button>
      </form>
    </GlassSheetModal>
  );
}

export function CreateJoinClassSheet({
  mode,
  open,
  onClose,
  defaultTreasurerName,
  busy,
  onCreateClass,
  onJoinClass,
}: {
  mode: 'create' | 'join';
  open: boolean;
  onClose: () => void;
  defaultTreasurerName: string;
  busy: boolean;
  onCreateClass: (data: {
    className: string;
    treasurerName: string;
    merchantName: string;
    defaultFee: number;
    rawMemberNames: string;
  }) => void;
  onJoinClass: (code: string) => void;
}) {
  const [className, setClassName] = useState('');
  const [treasurerName, setTreasurerName] = useState(defaultTreasurerName || 'Bendahara');
  const [merchantName, setMerchantName] = useState('');
  const [fee, setFee] = useState('15000');
  const [rawMembers, setRawMembers] = useState('');
  const [joinCode, setJoinCode] = useState('');

  if (mode === 'join') {
    return (
      <GlassSheetModal
        open={open}
        onClose={onClose}
        title="Gabung Kelas via Kode"
        subtitle="Masukkan kode kelas 4–16 karakter dari Bendahara."
      >
        <form
          onSubmit={(e) => {
            e.preventDefault();
            if (joinCode.trim().length < 4) return;
            onJoinClass(joinCode.trim());
          }}
          className="space-y-4"
        >
          <input
            type="text"
            required
            value={joinCode}
            onChange={(e) => setJoinCode(e.target.value.toUpperCase())}
            placeholder="Contoh: XIIPA2"
            className="glass-input w-full rounded-xl px-4 py-3 font-mono text-base font-bold uppercase tracking-wider"
          />
          <button
            type="submit"
            disabled={busy || joinCode.trim().length < 4}
            className="inline-flex h-12 w-full items-center justify-center rounded-xl bg-emerald-700 text-sm font-bold text-white hover:bg-emerald-800 disabled:opacity-50"
          >
            {busy ? 'Menghubungkan...' : 'Gabung Sekarang'}
          </button>
        </form>
      </GlassSheetModal>
    );
  }

  return (
    <GlassSheetModal
      open={open}
      onClose={onClose}
      title="Buat Ruang Kas Kelas Baru"
      subtitle="Ruang kelas langsung tersinkronisasi real-time ke Android, iOS, Windows, dan Mac."
    >
      <form
        onSubmit={(e) => {
          e.preventDefault();
          const numFee = Number(fee.replace(/\D/g, '')) || 10000;
          onCreateClass({
            className,
            treasurerName,
            merchantName: merchantName || `QRIS ${className}`,
            defaultFee: numFee,
            rawMemberNames: rawMembers,
          });
        }}
        className="space-y-3.5"
      >
        <div>
          <label className="block text-xs font-bold text-slate-700">Nama Kelas / Komunitas</label>
          <input
            type="text"
            required
            value={className}
            onChange={(e) => setClassName(e.target.value)}
            placeholder="Misal: XI MIPA 1 atau Paguyuban RT 04"
            className="glass-input mt-1 w-full rounded-xl px-3.5 py-2.5 text-sm font-medium"
          />
        </div>
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block text-xs font-bold text-slate-700">Nama Bendahara</label>
            <input
              type="text"
              required
              value={treasurerName}
              onChange={(e) => setTreasurerName(e.target.value)}
              className="glass-input mt-1 w-full rounded-xl px-3.5 py-2.5 text-sm font-medium"
            />
          </div>
          <div>
            <label className="block text-xs font-bold text-slate-700">Iuran Default (Rp)</label>
            <input
              type="number"
              required
              value={fee}
              onChange={(e) => setFee(e.target.value)}
              className="glass-input font-money mt-1 w-full rounded-xl px-3.5 py-2.5 text-sm font-bold"
            />
          </div>
        </div>
        <div>
          <label className="block text-xs font-bold text-slate-700">Nama Merchant QRIS (Opsional)</label>
          <input
            type="text"
            value={merchantName}
            onChange={(e) => setMerchantName(e.target.value)}
            placeholder="QRIS Kas Kelas"
            className="glass-input mt-1 w-full rounded-xl px-3.5 py-2.5 text-sm font-medium"
          />
        </div>
        <div>
          <label className="block text-xs font-bold text-slate-700">Daftar Siswa Awal (pisahkan baris/koma)</label>
          <textarea
            rows={3}
            value={rawMembers}
            onChange={(e) => setRawMembers(e.target.value)}
            placeholder="Ahmad Fauzan&#10;Alya Kartika&#10;Bagas Pratama"
            className="glass-input mt-1 w-full rounded-xl p-3 text-sm"
          />
        </div>
        <button
          type="submit"
          disabled={busy || className.trim().length < 2}
          className="inline-flex h-12 w-full items-center justify-center rounded-xl bg-emerald-700 text-sm font-bold text-white shadow-md hover:bg-emerald-800 disabled:opacity-50"
        >
          {busy ? 'Membuat Kelas...' : 'Buat Ruang Kas Kelas'}
        </button>
      </form>
    </GlassSheetModal>
  );
}

export function StudentEditorModal({
  open,
  existingMember,
  onClose,
  busy,
  onSave,
}: {
  open: boolean;
  existingMember: LiveMember | null;
  onClose: () => void;
  busy: boolean;
  onSave: (data: { name: string; studentNumber: string; gender: string; email: string }) => void;
}) {
  const [name, setName] = useState(existingMember?.name || '');
  const [studentNumber, setStudentNumber] = useState(existingMember?.studentNumber || '');
  const [gender, setGender] = useState(existingMember?.gender || '');
  const [email, setEmail] = useState(existingMember?.email || '');

  useEffect(() => {
    setName(existingMember?.name || '');
    setStudentNumber(existingMember?.studentNumber || '');
    setGender(existingMember?.gender || '');
    setEmail(existingMember?.email || '');
  }, [existingMember, open]);

  return (
    <GlassSheetModal
      open={open}
      onClose={onClose}
      title={existingMember ? 'Edit Data Siswa' : 'Tambah Siswa / Anggota'}
      subtitle="Data siswa langsung membuat slot pencatatan iuran pada seluruh tagihan aktif."
    >
      <form
        onSubmit={(e) => {
          e.preventDefault();
          if (name.trim().length < 2) return;
          onSave({
            name: name.trim(),
            studentNumber: studentNumber.trim(),
            gender,
            email: email.trim().toLowerCase(),
          });
        }}
        className="space-y-4"
      >
        <div>
          <label className="block text-xs font-bold text-slate-700">Nama Lengkap Siswa</label>
          <input
            type="text"
            required
            value={name}
            onChange={(e) => setName(e.target.value)}
            placeholder="Nama siswa..."
            className="glass-input mt-1 w-full rounded-xl px-3.5 py-2.5 text-sm font-medium"
          />
        </div>
        <div>
          <label className="block text-xs font-bold text-slate-700">No. Absen / NIM (Opsional)</label>
          <input
            type="text"
            value={studentNumber}
            onChange={(e) => setStudentNumber(e.target.value)}
            placeholder="Contoh: 01"
            className="glass-input mt-1 w-full rounded-xl px-3.5 py-2.5 text-sm font-medium"
          />
        </div>
        <div>
          <label className="block text-xs font-bold text-slate-700">Email Siswa (Opsional, untuk pengingat)</label>
          <input
            type="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="siswa@gmail.com"
            className="glass-input mt-1 w-full rounded-xl px-3.5 py-2.5 text-sm font-medium"
          />
        </div>
        <div>
          <label className="block text-xs font-bold text-slate-700">Jenis Kelamin</label>
          <div className="mt-1.5 grid grid-cols-2 gap-2.5">
            {[
              { code: 'L', label: 'Laki-laki' },
              { code: 'P', label: 'Perempuan' },
            ].map((item) => (
              <button
                key={item.code}
                type="button"
                onClick={() => setGender((prev) => (prev === item.code ? '' : item.code))}
                className={`h-10 rounded-xl border text-xs font-bold transition ${
                  gender === item.code
                    ? 'border-emerald-600 bg-emerald-600 text-white'
                    : 'border-white/75 bg-white/70 text-slate-700 hover:bg-white'
                }`}
              >
                {item.label}
              </button>
            ))}
          </div>
        </div>
        <button
          type="submit"
          disabled={busy || name.trim().length < 2}
          className="inline-flex h-12 w-full items-center justify-center rounded-xl bg-emerald-700 text-sm font-bold text-white shadow-md hover:bg-emerald-800 disabled:opacity-50"
        >
          {busy ? 'Menyimpan...' : 'Simpan Data Siswa'}
        </button>
      </form>
    </GlassSheetModal>
  );
}

export function ReminderSheetModal({
  open,
  onClose,
  className,
  periodTitle,
  amountDue,
  unpaidMembers,
  initialSubject,
  initialMessage,
  busy,
  onSendAppAndWebNotification,
  onOpenEmailClient,
  onCopyEmailMessage,
}: {
  open: boolean;
  onClose: () => void;
  className: string;
  periodTitle: string;
  amountDue: number;
  unpaidMembers: LiveMember[];
  initialSubject: string;
  initialMessage: string;
  busy: boolean;
  onSendAppAndWebNotification: (title: string, message: string, alsoOpenEmail: boolean) => void;
  onOpenEmailClient: (subject: string, body: string, emails: string[]) => void;
  onCopyEmailMessage: (subject: string, body: string) => void;
}) {
  const [subject, setSubject] = useState(initialSubject);
  const [message, setMessage] = useState(initialMessage);

  useEffect(() => {
    if (open) {
      setSubject(initialSubject);
      setMessage(initialMessage);
    }
  }, [open, initialSubject, initialMessage]);

  const emails = unpaidMembers
    .map((m) => (m.email || '').trim().toLowerCase())
    .filter((e) => e.includes('@'));

  return (
    <GlassSheetModal
      open={open}
      onClose={onClose}
      title="Kirim Pengingat Iuran Kas"
      subtitle={`Kirim pengingat ke ${unpaidMembers.length} siswa yang belum lunas (${className} • ${periodTitle}).`}
    >
      <div className="space-y-4">
        <div className="glass-card-subtle rounded-2xl p-3.5 text-xs">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <p className="font-bold text-slate-900">
                {unpaidMembers.length} siswa belum lunas • {formatRupiah(amountDue)}
              </p>
              <p className="mt-0.5 text-[11px] text-slate-600">
                {emails.length > 0
                  ? `${emails.length} siswa memiliki email tersimpan siap terima email pengingat.`
                  : 'Belum ada email siswa tersimpan. Isi email di Daftar Siswa atau kirim via Notifikasi App & Web.'}
              </p>
            </div>
            <span className="rounded-full bg-amber-100 px-2.5 py-1 text-[11px] font-bold text-amber-800">
              {emails.length}/{unpaidMembers.length} Email
            </span>
          </div>

          {unpaidMembers.length > 0 && (
            <div className="mt-2.5 flex max-h-24 flex-wrap gap-1.5 overflow-y-auto">
              {unpaidMembers.map((m) => (
                <span
                  key={m.id}
                  className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-[11px] font-semibold ${
                    m.email
                      ? 'bg-emerald-100/90 text-emerald-900'
                      : 'bg-slate-200/80 text-slate-700'
                  }`}
                >
                  {m.name}
                  {m.email ? ' ✉' : ''}
                </span>
              ))}
            </div>
          )}
        </div>

        <div>
          <label className="block text-xs font-bold text-slate-700">Judul / Subjek Pengingat</label>
          <input
            type="text"
            value={subject}
            onChange={(e) => setSubject(e.target.value)}
            className="glass-input mt-1 w-full rounded-xl px-3.5 py-2.5 text-sm font-medium"
          />
        </div>

        <div>
          <label className="block text-xs font-bold text-slate-700">Isi Pesan Pengingat (Email, App &amp; Web)</label>
          <textarea
            rows={6}
            value={message}
            onChange={(e) => setMessage(e.target.value)}
            className="glass-input mt-1 w-full rounded-xl p-3 text-xs leading-relaxed"
          />
        </div>

        <div className="grid gap-2.5">
          <button
            type="button"
            disabled={busy || unpaidMembers.length === 0 || message.trim().length < 5}
            onClick={() => onSendAppAndWebNotification(subject.trim(), message.trim(), emails.length > 0)}
            className="inline-flex h-12 w-full items-center justify-center gap-2 rounded-xl bg-emerald-700 px-4 text-xs font-bold text-white shadow-md hover:bg-emerald-800 disabled:opacity-50"
          >
            <Bell className="h-4 w-4" />
            {busy ? 'Mengirim Pengingat...' : 'Kirim Notifikasi Aplikasi & Web'}
          </button>

          <div className="grid grid-cols-2 gap-2.5">
            <button
              type="button"
              disabled={emails.length === 0 || message.trim().length < 5}
              onClick={() => onOpenEmailClient(subject.trim(), message.trim(), emails)}
              className="glass-card-subtle inline-flex h-11 items-center justify-center gap-1.5 rounded-xl px-3 text-xs font-bold text-sky-800 hover:bg-white disabled:opacity-50"
            >
              <Mail className="h-4 w-4" />
              Kirim Email ({emails.length})
            </button>

            <button
              type="button"
              onClick={() => onCopyEmailMessage(subject.trim(), message.trim())}
              className="glass-card-subtle inline-flex h-11 items-center justify-center gap-1.5 rounded-xl px-3 text-xs font-bold text-slate-800 hover:bg-white"
            >
              <Copy className="h-4 w-4" />
              Salin Teks Pesan
            </button>
          </div>
          {emails.length > 0 && (
            <button
              type="button"
              disabled={busy || message.trim().length < 5}
              onClick={() => {
                onSendAppAndWebNotification(subject.trim(), message.trim(), true);
                onOpenEmailClient(subject.trim(), message.trim(), emails);
              }}
              className="inline-flex h-10 w-full items-center justify-center gap-1.5 rounded-xl border border-emerald-200 bg-emerald-50/90 text-xs font-bold text-emerald-900 hover:bg-emerald-100"
            >
              <Send className="h-3.5 w-3.5" />
              Kirim Keduanya (Notifikasi App/Web + Email)
            </button>
          )}
        </div>
      </div>
    </GlassSheetModal>
  );
}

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
  return (
    <GlassSheetModal
      open={open}
      onClose={onClose}
      title="Pasang KasKU di Semua Perangkat"
      subtitle="Berjalan mulus sebagai aplikasi mandiri (PWA) di iPhone, iPad, Mac, Windows, dan Android."
    >
      <div className="space-y-3 text-xs text-slate-700">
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
    </GlassSheetModal>
  );
}

export function PrivacyPolicyModal({
  open,
  onClose,
}: {
  open: boolean;
  onClose: () => void;
}) {
  return (
    <GlassSheetModal
      open={open}
      onClose={onClose}
      title="Kebijakan Privasi & Keamanan KasKU"
      subtitle="Data tersimpan aman dengan Firebase Authentication & Firestore Security Rules."
    >
      <div className="space-y-3 text-xs leading-relaxed text-slate-700">
        <div className="glass-card-subtle flex items-start gap-2.5 rounded-2xl p-3.5">
          <ShieldCheck className="mt-0.5 h-4 w-4 shrink-0 text-emerald-700" />
          <p>
            KasKU hanya menyimpan profil akun Google (nama, UID, dan email ter-hash untuk kolaborasi bendahara) serta catatan kas yang Anda buat sendiri.
          </p>
        </div>
        <p>
          Hanya <strong>Bendahara Utama</strong> dan <strong>Tim Bendahara</strong> yang diberi akses tulis atas nominal iuran, mutasi pemasukan/pengeluaran, dan penghapusan data.
        </p>
        <p>
          Untuk penghapusan akun atau data kelas, Anda dapat menghubungi pengembang melalui{' '}
          <a
            href="mailto:arioagha@gmail.com"
            className="font-bold text-emerald-700 underline underline-offset-2"
          >
            arioagha@gmail.com
          </a>{' '}
          atau membaca kebijakan lengkap di halaman{' '}
          <a href="/privasi" className="font-bold text-emerald-700 underline underline-offset-2">
            /privasi
          </a>
          .
        </p>
      </div>
    </GlassSheetModal>
  );
}
