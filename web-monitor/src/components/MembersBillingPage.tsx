import { useMemo, useState } from 'react';
import {
  Bell,
  Check,
  Clock,
  Mail,
  Pencil,
  Plus,
  Search,
  Trash2,
  UserPlus,
  Users,
  X,
} from 'lucide-react';
import { formatRupiah } from '../lib/formatters';
import {
  PERIOD_SCHEME_LABELS,
  type LiveMember,
  type LivePayment,
  type LivePeriod,
  type PeriodScheme,
} from '../types/kasku';

interface MembersBillingPageProps {
  periods: LivePeriod[];
  activePeriod: LivePeriod | null;
  members: LiveMember[];
  payments: LivePayment[];
  isTreasurer: boolean;
  onSelectPeriod: (periodId: string) => void;
  onOpenNewBillSheet: () => void;
  onToggleSlotPayment: (payment: LivePayment, markPaid: boolean) => void;
  onOpenAddStudent: () => void;
  onOpenEditStudent: (member: LiveMember) => void;
  onDeleteStudent: (member: LiveMember) => void;
  onOpenReminder: () => void;
}

export function MembersBillingPage({
  periods,
  activePeriod,
  members,
  payments,
  isTreasurer,
  onSelectPeriod,
  onOpenNewBillSheet,
  onToggleSlotPayment,
  onOpenAddStudent,
  onOpenEditStudent,
  onDeleteStudent,
  onOpenReminder,
}: MembersBillingPageProps) {
  const [subTab, setSubTab] = useState<'iuran' | 'siswa'>('iuran');
  const [genderFilter, setGenderFilter] = useState<'ALL' | 'L' | 'P'>('ALL');
  const [searchOpen, setSearchOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');

  const periodPayments = useMemo(() => {
    if (!activePeriod) return [];
    return payments.filter((p) => p.periodId === activePeriod.id);
  }, [activePeriod, payments]);

  const countMale = useMemo(
    () => members.filter((m) => (m.gender || '').toUpperCase().startsWith('L')).length,
    [members]
  );
  const countFemale = useMemo(
    () => members.filter((m) => (m.gender || '').toUpperCase().startsWith('P')).length,
    [members]
  );

  const filteredMembers = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return members.filter((m) => {
      const g = (m.gender || '').toUpperCase();
      if (subTab === 'siswa') {
        if (genderFilter === 'L' && !g.startsWith('L')) return false;
        if (genderFilter === 'P' && !g.startsWith('P')) return false;
      }
      if (!q) return true;
      return (
        m.name.toLowerCase().includes(q) ||
        (m.studentNumber || '').toLowerCase().includes(q)
      );
    });
  }, [members, subTab, genderFilter, searchQuery]);

  const monthChips = useMemo(() => {
    if (!activePeriod) return [];
    if (Array.isArray(activePeriod.monthKeys) && activePeriod.monthKeys.length > 0) {
      return activePeriod.monthKeys.map((mk, idx) => ({
        key: mk,
        label: activePeriod.monthLabels?.[idx] || mk,
      }));
    }
    return [];
  }, [activePeriod]);

  const schemeLabel =
    activePeriod?.scheme && activePeriod.scheme in PERIOD_SCHEME_LABELS
      ? PERIOD_SCHEME_LABELS[activePeriod.scheme as PeriodScheme]
      : activePeriod?.type === 'EVENT'
      ? 'Sekali Bayar'
      : 'Bulanan';

  return (
    <div className="relative space-y-4 pb-16">
      {/* Sub-mode switcher: Pencatatan Iuran | Daftar Siswa */}
      <div className="glass-card flex gap-1.5 rounded-2xl p-1.5">
        <button
          type="button"
          onClick={() => setSubTab('iuran')}
          className={`flex-1 rounded-xl py-2.5 text-xs font-extrabold transition ${
            subTab === 'iuran'
              ? 'bg-emerald-700 text-white shadow-sm'
              : 'text-slate-600 hover:bg-white/60'
          }`}
        >
          Pencatatan Iuran
        </button>
        <button
          type="button"
          onClick={() => setSubTab('siswa')}
          className={`flex-1 rounded-xl py-2.5 text-xs font-extrabold transition ${
            subTab === 'siswa'
              ? 'bg-emerald-700 text-white shadow-sm'
              : 'text-slate-600 hover:bg-white/60'
          }`}
        >
          Daftar Siswa ({members.length})
        </button>
      </div>

      {/* Expandable Search Input */}
      {searchOpen && (
        <div className="glass-card flex items-center gap-2 rounded-2xl px-3.5 py-2">
          <Search className="h-4 w-4 text-slate-400" />
          <input
            type="text"
            autoFocus
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Cari nama siswa atau nomor absen..."
            className="w-full bg-transparent py-1 text-sm text-slate-800 placeholder:text-slate-400 focus:outline-none"
          />
          <button
            type="button"
            onClick={() => {
              setSearchQuery('');
              setSearchOpen(false);
            }}
            className="text-slate-400 hover:text-slate-700"
          >
            <X className="h-4 w-4" />
          </button>
        </div>
      )}

      {subTab === 'iuran' ? (
        <>
          {/* Bill Selector Pills + Summary Card */}
          {periods.length > 0 && (
            <div className="flex items-center gap-2 overflow-x-auto pb-1">
              {periods.map((p) => {
                const selected = p.id === activePeriod?.id;
                return (
                  <button
                    key={p.id}
                    type="button"
                    onClick={() => onSelectPeriod(p.id)}
                    className={`shrink-0 rounded-full px-3.5 py-1.5 text-xs font-bold transition ${
                      selected
                        ? 'bg-slate-900 text-white shadow-sm'
                        : 'glass-pill text-slate-700'
                    }`}
                  >
                    {p.title}
                  </button>
                );
              })}
              {isTreasurer && (
                <button
                  type="button"
                  onClick={onOpenNewBillSheet}
                  className="inline-flex shrink-0 items-center gap-1 rounded-full bg-emerald-100 px-3.5 py-1.5 text-xs font-bold text-emerald-800 hover:bg-emerald-200"
                >
                  <Plus className="h-3.5 w-3.5" />
                  Tagihan Baru
                </button>
              )}
            </div>
          )}

          {activePeriod ? (
            <div className="glass-card rounded-3xl p-4 sm:p-5">
              <div className="flex items-start justify-between gap-3">
                <div>
                  <span className="inline-block rounded-full bg-emerald-100/90 px-2.5 py-0.5 text-[11px] font-bold text-emerald-800">
                    {schemeLabel}
                  </span>
                  <h2 className="mt-1.5 text-base font-extrabold text-slate-900 sm:text-lg">
                    {activePeriod.title}
                  </h2>
                  <p className="mt-0.5 text-xs text-slate-600">
                    Jatuh tempo: {activePeriod.dueDateLabel || '-'}
                  </p>
                </div>
                <div className="text-right">
                  <p className="text-[11px] font-semibold text-slate-500">Nominal / Periode</p>
                  <p className="font-money text-base font-extrabold text-emerald-700 sm:text-lg">
                    {formatRupiah(activePeriod.targetAmount)}
                  </p>
                </div>
              </div>
              {isTreasurer && (
                <div className="mt-3 flex flex-wrap items-center justify-between gap-2 rounded-xl bg-white/60 px-3 py-2 text-[11px] font-medium text-slate-600">
                  <span>
                    Ketuk chip bulan / tombol status di bawah untuk menandai <strong>Lunas</strong> atau{' '}
                    <strong>Belum</strong> secara langsung.
                  </span>
                  <button
                    type="button"
                    onClick={onOpenReminder}
                    className="inline-flex items-center gap-1.5 rounded-lg bg-amber-100 px-2.5 py-1.5 text-[11px] font-bold text-amber-900 hover:bg-amber-200"
                  >
                    <Bell className="h-3.5 w-3.5" />
                    Kirim Pengingat Email / App
                  </button>
                </div>
              )}
            </div>
          ) : (
            <div className="glass-card rounded-3xl p-6 text-center">
              <p className="text-sm font-bold text-slate-800">Belum ada tagihan kas dibuat</p>
              {isTreasurer && (
                <button
                  type="button"
                  onClick={onOpenNewBillSheet}
                  className="mt-3 inline-flex items-center gap-1.5 rounded-xl bg-emerald-700 px-4 py-2.5 text-xs font-bold text-white"
                >
                  <Plus className="h-4 w-4" />
                  Buat Tagihan Kas Baru
                </button>
              )}
            </div>
          )}

          {/* Student Month Chips List */}
          <div className="space-y-2.5">
            {filteredMembers.map((member) => {
              const memberPays = periodPayments.filter((p) => p.memberId === member.id);
              const singlePay = memberPays[0];

              return (
                <div key={member.id} className="glass-card rounded-2xl p-3.5 sm:p-4">
                  <div className="flex items-center justify-between gap-2">
                    <div className="flex min-w-0 items-center gap-2.5">
                      <span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-emerald-100/80 text-xs font-extrabold text-emerald-800">
                        {member.studentNumber || member.name.slice(0, 1).toUpperCase()}
                      </span>
                      <div className="min-w-0">
                        <p className="truncate text-sm font-bold text-slate-900">{member.name}</p>
                        <p className="text-[11px] text-slate-500">
                          {memberPays.filter((p) => p.status === 'PAID').length}/{Math.max(1, memberPays.length)} lunas
                        </p>
                      </div>
                    </div>

                    {monthChips.length === 0 && singlePay && (
                      <button
                        type="button"
                        disabled={!isTreasurer}
                        onClick={() => onToggleSlotPayment(singlePay, singlePay.status !== 'PAID')}
                        className={`inline-flex h-8 shrink-0 items-center gap-1 rounded-full px-3 text-xs font-bold transition ${
                          singlePay.status === 'PAID'
                            ? 'bg-emerald-600 text-white'
                            : singlePay.status === 'PENDING_VERIFICATION'
                            ? 'bg-amber-100 text-amber-800'
                            : 'bg-slate-200/80 text-slate-700 hover:bg-emerald-100'
                        }`}
                      >
                        {singlePay.status === 'PAID' ? (
                          <>
                            <Check className="h-3.5 w-3.5" /> Lunas
                          </>
                        ) : singlePay.status === 'PENDING_VERIFICATION' ? (
                          <>
                            <Clock className="h-3.5 w-3.5" /> Pending
                          </>
                        ) : (
                          'Belum'
                        )}
                      </button>
                    )}
                  </div>

                  {monthChips.length > 0 && (
                    <div className="mt-2.5 flex flex-wrap gap-1.5">
                      {monthChips.map((chip) => {
                        const slot = memberPays.find((p) => p.monthKey === chip.key);
                        const isPaid = slot?.status === 'PAID';
                        const isPending = slot?.status === 'PENDING_VERIFICATION';
                        return (
                          <button
                            key={chip.key}
                            type="button"
                            disabled={!isTreasurer || !slot}
                            onClick={() => slot && onToggleSlotPayment(slot, !isPaid)}
                            className={`inline-flex h-8 items-center gap-1 rounded-xl border px-2.5 text-xs font-bold transition ${
                              isPaid
                                ? 'border-emerald-600 bg-emerald-600 text-white shadow-xs'
                                : isPending
                                ? 'border-amber-300 bg-amber-100 text-amber-900'
                                : 'border-slate-200/80 bg-white/75 text-slate-700 hover:border-emerald-400 hover:bg-emerald-50'
                            }`}
                          >
                            {isPaid && <Check className="h-3 w-3" />}
                            {isPending && <Clock className="h-3 w-3" />}
                            <span>{chip.label}</span>
                          </button>
                        );
                      })}
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        </>
      ) : (
        <>
          {/* Daftar Siswa Submode */}
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex flex-wrap gap-1.5">
              {[
                { key: 'ALL' as const, label: `Total (${members.length})` },
                { key: 'L' as const, label: `Laki-laki (${countMale})` },
                { key: 'P' as const, label: `Perempuan (${countFemale})` },
              ].map((pill) => (
                <button
                  key={pill.key}
                  type="button"
                  onClick={() => setGenderFilter(pill.key)}
                  className={`rounded-full px-3.5 py-2 text-xs font-bold transition ${
                    genderFilter === pill.key
                      ? 'bg-emerald-700 text-white shadow-sm'
                      : 'glass-pill text-slate-700'
                  }`}
                >
                  {pill.label}
                </button>
              ))}
            </div>

            {isTreasurer && (
              <button
                type="button"
                onClick={onOpenAddStudent}
                className="inline-flex h-9 items-center gap-1.5 rounded-xl bg-emerald-700 px-3.5 text-xs font-bold text-white shadow-sm hover:bg-emerald-800"
              >
                <UserPlus className="h-3.5 w-3.5" />
                Tambah Siswa
              </button>
            )}
          </div>

          <div className="glass-card divide-y divide-white/60 rounded-3xl">
            {filteredMembers.length === 0 ? (
              <div className="p-8 text-center text-xs text-slate-500">
                <Users className="mx-auto mb-2 h-7 w-7 text-slate-400" />
                Tidak ada siswa yang sesuai filter.
              </div>
            ) : (
              filteredMembers.map((member) => (
                <div key={member.id} className="flex items-center justify-between gap-3 p-3.5">
                  <div className="flex min-w-0 items-center gap-3">
                    <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-sky-100 text-xs font-extrabold text-sky-800">
                      {member.studentNumber || member.name.slice(0, 1).toUpperCase()}
                    </span>
                    <div className="min-w-0">
                      <p className="truncate text-sm font-bold text-slate-900">{member.name}</p>
                      <p className="text-xs text-slate-500">
                        {member.gender === 'L'
                          ? 'Laki-laki'
                          : member.gender === 'P'
                          ? 'Perempuan'
                          : 'Belum diatur'}{' '}
                        {member.studentNumber ? `• Absen ${member.studentNumber}` : ''}
                      </p>
                      {member.email && (
                        <p className="mt-0.5 flex items-center gap-1 truncate text-[11px] font-medium text-sky-700">
                          <Mail className="h-3 w-3 shrink-0" />
                          <span className="truncate">{member.email}</span>
                        </p>
                      )}
                    </div>
                  </div>
                  {isTreasurer && (
                    <div className="flex shrink-0 items-center gap-1">
                      <button
                        type="button"
                        onClick={() => onOpenEditStudent(member)}
                        aria-label={`Edit ${member.name}`}
                        className="glass-pill flex h-8 w-8 items-center justify-center rounded-lg text-slate-700"
                      >
                        <Pencil className="h-3.5 w-3.5" />
                      </button>
                      <button
                        type="button"
                        onClick={() => onDeleteStudent(member)}
                        aria-label={`Hapus ${member.name}`}
                        className="glass-pill flex h-8 w-8 items-center justify-center rounded-lg text-rose-600"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  )}
                </div>
              ))
            )}
          </div>
        </>
      )}

      {/* Floating Search + New Bill Action */}
      <div className="no-print fixed bottom-20 right-4 z-30 flex items-center gap-2 sm:bottom-6 sm:right-6">
        <button
          type="button"
          onClick={() => setSearchOpen((v) => !v)}
          aria-label="Cari siswa"
          className="glass-card flex h-12 w-12 items-center justify-center rounded-2xl text-slate-800 shadow-lg hover:bg-white"
        >
          <Search className="h-5 w-5" />
        </button>
        {isTreasurer && subTab === 'iuran' && (
          <button
            type="button"
            onClick={onOpenNewBillSheet}
            aria-label="Buat tagihan kas baru"
            className="flex h-12 items-center gap-1.5 rounded-2xl bg-emerald-700 px-4 text-xs font-bold text-white shadow-lg hover:bg-emerald-800"
          >
            <Plus className="h-5 w-5" />
            <span className="hidden sm:inline">Tagihan Baru</span>
          </button>
        )}
      </div>
    </div>
  );
}
