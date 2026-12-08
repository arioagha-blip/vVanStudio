import { useEffect, useMemo, useRef, useState, type ChangeEvent, type FormEvent } from 'react';
import {
  BellRing,
  CheckCircle2,
  Clock,
  Download,
  Lock,
  Printer,
  QrCode,
  Search,
  Send,
  TrendingDown,
  TrendingUp,
  Upload,
  Users,
  Wallet,
  X,
} from 'lucide-react';
import {
  collection,
  doc,
  getDoc,
  onSnapshot,
  serverTimestamp,
  writeBatch,
} from 'firebase/firestore';
import { buildDemoMonitorWorkspace } from '../lib/demoData';
import { getKasFirestore } from '../lib/firebase';
import {
  compressImageFileToBase64,
  createFirestoreDocId,
  downloadBase64Image,
  formatRupiah,
  normalizeClassCode,
  safeImageDataUrl,
  timestampSeconds,
} from '../lib/formatters';
import {
  THEME_PALETTES,
  type LiveClassRoom,
  type LiveExpense,
  type LiveIncome,
  type LiveMember,
  type LivePayment,
  type LivePeriod,
  type LiveReminder,
  type ThemeId,
} from '../types/kasku';

interface LiveMonitorPageProps {
  classCode: string;
  isDemo: boolean;
  themeId: ThemeId;
  onGoHome: () => void;
  onToast: (msg: string, isError?: boolean) => void;
}

export function LiveMonitorPage({
  classCode,
  isDemo,
  themeId,
  onGoHome,
  onToast,
}: LiveMonitorPageProps) {
  const palette = THEME_PALETTES[themeId];
  const qrisSectionRef = useRef<HTMLDivElement | null>(null);
  const cleanCode = normalizeClassCode(classCode || 'XIIPA2');
  const pendingCacheKey = `kasku_pending_monitor_${cleanCode}`;

  const [loading, setLoading] = useState(true);
  const [pausedReason, setPausedReason] = useState<string | null>(null);
  const [classRoom, setClassRoom] = useState<LiveClassRoom | null>(null);
  const [periods, setPeriods] = useState<LivePeriod[]>([]);
  const [members, setMembers] = useState<LiveMember[]>([]);
  const [payments, setPayments] = useState<LivePayment[]>([]);
  const [incomes, setIncomes] = useState<LiveIncome[]>([]);
  const [expenses, setExpenses] = useState<LiveExpense[]>([]);
  const [reminders, setReminders] = useState<LiveReminder[]>([]);

  const [selectedPeriodId, setSelectedPeriodId] = useState<string>('');
  const [memberSearch, setMemberSearch] = useState('');
  const [memberFilter, setMemberFilter] = useState<'ALL' | 'PAID' | 'PENDING' | 'UNPAID'>('ALL');
  const [txFilter, setTxFilter] = useState<'ALL' | 'INCOME' | 'EXPENSE'>('ALL');
  const [localPendingKeys, setLocalPendingKeys] = useState<string[]>(() => {
    try {
      const raw = localStorage.getItem(pendingCacheKey);
      const parsed = raw ? JSON.parse(raw) : [];
      return Array.isArray(parsed) ? parsed : [];
    } catch {
      return [];
    }
  });

  // Inline QRIS confirmation form (aligned with PublicReportPage UI)
  const [payPeriodId, setPayPeriodId] = useState('');
  const [payMemberId, setPayMemberId] = useState('');
  const [payAmount, setPayAmount] = useState('10000');
  const [payNote, setPayNote] = useState('');
  const [proofBase64, setProofBase64] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [submittedConfirmation, setSubmittedConfirmation] = useState<{
    memberName: string;
    amount: number;
  } | null>(null);

  useEffect(() => {
    const unsubs: Array<() => void> = [];
    let cancelled = false;

    async function connect() {
      setLoading(true);
      setPausedReason(null);
      setSubmittedConfirmation(null);

      if (isDemo) {
        const demo = buildDemoMonitorWorkspace(cleanCode || 'XIIPA2');
        if (!cancelled) {
          setClassRoom(demo.classRoom);
          setPeriods(demo.periods);
          setMembers(demo.members);
          setPayments(demo.payments);
          setIncomes(demo.incomes);
          setExpenses(demo.expenses);
          const lastPid = demo.periods[demo.periods.length - 1]?.id || '';
          setSelectedPeriodId(lastPid);
          setPayPeriodId(lastPid);
          setPayMemberId(demo.members[0]?.id || '');
          setPayAmount(String(demo.classRoom.defaultFee || 10000));
          setLoading(false);
        }
        return;
      }

      try {
        const db = await getKasFirestore();
        if (!db) {
          if (!cancelled) {
            setPausedReason('Konfigurasi Firebase Web belum tersedia pada host ini.');
            setLoading(false);
          }
          return;
        }

        const codeSnap = await getDoc(doc(db, 'classCodes', cleanCode));
        if (!codeSnap.exists()) {
          if (!cancelled) {
            setPausedReason(`Kode kelas "${cleanCode}" tidak ditemukan.`);
            setLoading(false);
          }
          return;
        }

        const classId = String(codeSnap.data()?.classId || '');
        const classRef = doc(db, 'classes', classId);

        unsubs.push(
          onSnapshot(
            classRef,
            (snap) => {
              if (!snap.exists()) {
                setPausedReason('Kelas sudah dihapus.');
                setLoading(false);
                return;
              }
              const data = snap.data() as Omit<LiveClassRoom, 'id'>;
              if (data.monitorEnabled === false) {
                setPausedReason('Web Monitor sedang dinonaktifkan sementara oleh bendahara.');
                setLoading(false);
                return;
              }
              setPausedReason(null);
              setClassRoom({ id: snap.id, ...data });
              setPayAmount((prev) => (prev === '10000' && data.defaultFee ? String(data.defaultFee) : prev));
              setLoading(false);
            },
            () => {
              setPausedReason('Akses Web Monitor dijeda atau ditutup oleh bendahara.');
              setLoading(false);
            }
          )
        );

        unsubs.push(
          onSnapshot(collection(classRef, 'periods'), (snap) => {
            const list = snap.docs
              .map((d) => ({ id: d.id, ...(d.data() as Omit<LivePeriod, 'id'>) }))
              .sort((a, b) => timestampSeconds(a.createdAt) - timestampSeconds(b.createdAt));
            setPeriods(list);
            setSelectedPeriodId((prev) => prev || list[list.length - 1]?.id || '');
            setPayPeriodId((prev) => prev || list[list.length - 1]?.id || '');
          })
        );

        unsubs.push(
          onSnapshot(collection(classRef, 'members'), (snap) => {
            const list = snap.docs
              .map((d) => ({ id: d.id, ...(d.data() as Omit<LiveMember, 'id'>) }))
              .sort((a, b) => a.name.localeCompare(b.name, 'id'));
            setMembers(list);
            setPayMemberId((prev) => prev || list[0]?.id || '');
          })
        );

        unsubs.push(
          onSnapshot(collection(classRef, 'payments'), (snap) => {
            const list = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<LivePayment, 'id'>) }));
            setPayments(list);
          })
        );

        unsubs.push(
          onSnapshot(
            collection(classRef, 'incomes'),
            (snap) => {
              const list = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<LiveIncome, 'id'>) }));
              setIncomes(list);
            },
            () => setIncomes([])
          )
        );

        unsubs.push(
          onSnapshot(collection(classRef, 'expenses'), (snap) => {
            const list = snap.docs
              .map((d) => ({ id: d.id, ...(d.data() as Omit<LiveExpense, 'id'>) }))
              .sort((a, b) => timestampSeconds(b.createdAt) - timestampSeconds(a.createdAt));
            setExpenses(list);
          })
        );

        unsubs.push(
          onSnapshot(
            collection(classRef, 'reminders'),
            (snap) => {
              const list = snap.docs
                .map((d) => ({ id: d.id, ...(d.data() as Omit<LiveReminder, 'id'>) }))
                .sort((a, b) => timestampSeconds(b.createdAt) - timestampSeconds(a.createdAt));
              setReminders(list);
            },
            () => setReminders([])
          )
        );
      } catch {
        if (!cancelled) {
          setPausedReason('Gagal terhubung ke kelas.');
          setLoading(false);
        }
      }
    }

    connect();
    return () => {
      cancelled = true;
      unsubs.forEach((u) => u());
    };
  }, [cleanCode, isDemo]);

  const activePeriod = useMemo(
    () => periods.find((p) => p.id === selectedPeriodId) ?? periods[periods.length - 1],
    [periods, selectedPeriodId]
  );

  // Merge server payment state with any immediate local pending markers
  const effectivePayments = useMemo(() => {
    return payments.map((p) => {
      if (p.status === 'PAID') return p;
      const key = `${p.periodId}__${p.memberId}`;
      if (localPendingKeys.includes(key) && p.status !== 'PENDING_VERIFICATION') {
        return { ...p, status: 'PENDING_VERIFICATION' };
      }
      return p;
    });
  }, [payments, localPendingKeys]);

  // Aggregate per member for the selected period (handles monthly multi-slot periods cleanly)
  const memberRows = useMemo(() => {
    const pid = activePeriod?.id;
    return members.map((m) => {
      const mPays = effectivePayments.filter((p) => (!pid || p.periodId === pid) && p.memberId === m.id);
      const targetAmount = mPays.reduce((s, p) => s + (p.targetAmount || 0), 0) || activePeriod?.targetAmount || classRoom?.defaultFee || 10000;
      const paidAmount = mPays.reduce((s, p) => s + (p.paidAmount || 0), 0);
      const allPaid = mPays.length > 0 && mPays.every((p) => p.status === 'PAID');
      const anyPending = mPays.some((p) => p.status === 'PENDING_VERIFICATION') ||
        (pid ? localPendingKeys.includes(`${pid}__${m.id}`) : false);

      const status = allPaid
        ? 'PAID'
        : anyPending
        ? 'PENDING_VERIFICATION'
        : 'UNPAID';

      return {
        memberId: m.id,
        memberName: m.name,
        studentNumber: m.studentNumber,
        paidAmount,
        targetAmount,
        status,
      };
    });
  }, [members, effectivePayments, activePeriod, classRoom, localPendingKeys]);

  const filteredMemberRows = useMemo(() => {
    const q = memberSearch.trim().toLowerCase();
    return memberRows.filter((m) => {
      const matchesQuery =
        !q ||
        m.memberName.toLowerCase().includes(q) ||
        String(m.studentNumber || '').toLowerCase().includes(q);
      const matchesStatus =
        memberFilter === 'ALL' ||
        (memberFilter === 'PAID' && m.status === 'PAID') ||
        (memberFilter === 'PENDING' && m.status === 'PENDING_VERIFICATION') ||
        (memberFilter === 'UNPAID' && m.status === 'UNPAID');
      return matchesQuery && matchesStatus;
    });
  }, [memberRows, memberSearch, memberFilter]);

  const summary = useMemo(() => {
    const payIn = effectivePayments.reduce((s, p) => s + (p.paidAmount || 0), 0);
    const otherIn = incomes.reduce((s, i) => s + (i.amount || 0), 0);
    const totalIncome = payIn + otherIn;
    const totalExpense = expenses.reduce((s, e) => s + (e.amount || 0), 0);
    return {
      totalIncome,
      totalExpense,
      netBalance: totalIncome - totalExpense,
    };
  }, [effectivePayments, incomes, expenses]);

  const ledger = useMemo(() => {
    const periodMap = new Map(periods.map((p) => [p.id, p.title]));
    const payIncomes = effectivePayments
      .filter((p) => (p.paidAmount || 0) > 0 && p.method !== 'NONE')
      .map((p) => ({
        id: `pay_${p.id}`,
        title: `Iuran ${p.memberName}${p.monthLabel ? ` (${p.monthLabel})` : ''}`,
        subtitle: p.method === 'QRIS' ? 'QRIS' : 'Cash',
        periodTitle: periodMap.get(p.periodId) || 'Periode',
        amount: p.paidAmount,
        dateLabel: p.paidAtLabel || '-',
        type: p.method === 'CASH' ? 'INCOME_CASH' : 'INCOME_QRIS',
        sortSec: timestampSeconds(p.updatedAt || p.createdAt) || 2,
      }));
    const otherIns = incomes.map((inc) => ({
      id: `inc_${inc.id}`,
      title: inc.title,
      subtitle: inc.category || 'Kas Masuk',
      periodTitle: periodMap.get(inc.periodId) || 'Kas Umum',
      amount: inc.amount,
      dateLabel: inc.dateLabel,
      type: 'INCOME_OTHER',
      sortSec: timestampSeconds(inc.createdAt) || 3,
    }));
    const outs = expenses.map((e) => ({
      id: `exp_${e.id}`,
      title: e.title,
      subtitle: e.category || 'Pengeluaran',
      periodTitle: periodMap.get(e.periodId) || 'Kas Umum',
      amount: e.amount,
      dateLabel: e.dateLabel,
      type: 'EXPENSE',
      sortSec: timestampSeconds(e.createdAt) || 1,
    }));
    return [...payIncomes, ...otherIns, ...outs].sort((a, b) => b.sortSec - a.sortSec);
  }, [effectivePayments, incomes, expenses, periods]);

  const filteredTransactions = useMemo(() => {
    return ledger.filter((tx) => {
      if (txFilter === 'INCOME') return tx.type !== 'EXPENSE';
      if (txFilter === 'EXPENSE') return tx.type === 'EXPENSE';
      return true;
    });
  }, [ledger, txFilter]);

  const qrisDataUrl = safeImageDataUrl(classRoom?.qrisImageBase64);
  const proofPreviewUrl = safeImageDataUrl(proofBase64);
  const latestReminder = reminders[0] || null;

  const markLocalPending = (periodId: string, memberId: string) => {
    const key = `${periodId}__${memberId}`;
    setLocalPendingKeys((prev) => {
      const next = Array.from(new Set([...prev, key]));
      try {
        localStorage.setItem(pendingCacheKey, JSON.stringify(next));
      } catch {
        // Ignore storage error
      }
      return next;
    });
  };

  const handleSelectPayMember = (memberId: string) => {
    setPayMemberId(memberId);
    const row = memberRows.find((m) => m.memberId === memberId);
    if (row) {
      const due = Math.max(0, row.targetAmount - row.paidAmount);
      setPayAmount(String(due > 0 ? due : (activePeriod?.targetAmount || classRoom?.defaultFee || 10000)));
    }
  };

  const handleProofFile = async (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const b64 = await compressImageFileToBase64(file);
      setProofBase64(b64);
      onToast('Foto bukti transfer siap dikirim.');
    } catch (err) {
      onToast(err instanceof Error ? err.message : 'Gagal membaca foto bukti.', true);
    }
  };

  const handleSubmitProof = async (e: FormEvent) => {
    e.preventDefault();
    if (!classRoom) return;
    const member = members.find((m) => m.id === payMemberId);
    const amount = Math.round(Number(payAmount));
    if (!member || !payPeriodId || !amount || amount < 1) {
      onToast('Lengkapi data anggota, periode, dan nominal.', true);
      return;
    }
    if (proofBase64.length < 10) {
      onToast('Pilih screenshot bukti transfer QRIS terlebih dahulu.', true);
      return;
    }

    setSubmitting(true);
    try {
      if (isDemo) {
        markLocalPending(payPeriodId, member.id);
        setPayments((prev) =>
          prev.map((p) =>
            p.periodId === payPeriodId && p.memberId === payMemberId
              ? { ...p, status: 'PENDING_VERIFICATION' }
              : p
          )
        );
        setSubmittedConfirmation({ memberName: member.name, amount });
        setProofBase64('');
        setPayNote('');
        onToast('Simulasi demo: Status berubah menjadi Menunggu Verifikasi!');
        return;
      }

      const db = await getKasFirestore();
      if (!db) throw new Error('Firebase tidak tersedia');

      const subId = createFirestoreDocId('sub');
      // Locate actual payment doc (handles both single-slot `periodId__memberId` and monthly `periodId__memberId__YYYY-MM`)
      const targetPayment =
        payments.find(
          (p) => p.periodId === payPeriodId && p.memberId === member.id && p.status !== 'PAID'
        ) ?? payments.find((p) => p.periodId === payPeriodId && p.memberId === member.id);

      const batch = writeBatch(db);
      const subPayload: Record<string, unknown> = {
        periodId: payPeriodId,
        memberId: member.id,
        memberName: member.name,
        submittedByUid: 'web_guest',
        amount,
        proofImageBase64: proofBase64,
        status: 'PENDING',
        treasurerUid: classRoom.treasurerUid,
        memberUids: classRoom.memberUids,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      };
      if (Array.isArray(classRoom.coTreasurerUids) && classRoom.coTreasurerUids.length > 0) {
        subPayload.coTreasurerUids = classRoom.coTreasurerUids;
      }
      if (payNote.trim()) {
        subPayload.note = payNote.trim().slice(0, 200);
      }

      batch.set(doc(db, 'classes', classRoom.id, 'qrisSubmissions', subId), subPayload);

      if (
        targetPayment &&
        (targetPayment.status === 'UNPAID' || targetPayment.status === 'PAID') &&
        (targetPayment.paidAmount || 0) < targetPayment.targetAmount
      ) {
        batch.update(doc(db, 'classes', classRoom.id, 'payments', targetPayment.id), {
          status: 'PENDING_VERIFICATION',
          updatedAt: serverTimestamp(),
        });
      }

      await batch.commit();
      markLocalPending(payPeriodId, member.id);
      setSubmittedConfirmation({ memberName: member.name, amount });
      setProofBase64('');
      setPayNote('');
      onToast('Konfirmasi pembayaran terkirim! Menunggu verifikasi bendahara.');
    } catch (err) {
      console.error('Submit live monitor QRIS failed', err);
      onToast('Gagal mengirim bukti transfer QRIS. Pastikan Mode Monitor masih aktif.', true);
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) {
    return (
      <div className="mx-auto max-w-4xl space-y-4 px-4 py-6 sm:px-6">
        <div className="glass-card h-44 animate-pulse rounded-3xl" />
        <div className="grid gap-3 sm:grid-cols-3">
          <div className="glass-card h-24 animate-pulse rounded-2xl" />
          <div className="glass-card h-24 animate-pulse rounded-2xl" />
          <div className="glass-card h-24 animate-pulse rounded-2xl" />
        </div>
        <div className="glass-card h-64 animate-pulse rounded-3xl" />
      </div>
    );
  }

  if (!classRoom || pausedReason) {
    return (
      <div className="mx-auto max-w-lg px-4 py-12 sm:px-6">
        <div className="glass-card rounded-3xl p-7 text-center">
          <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl border border-amber-200/80 bg-amber-100/75 text-amber-700 backdrop-blur-md">
            <Lock className="h-7 w-7" />
          </div>
          <h1 className="mt-4 text-xl font-extrabold text-slate-900">Monitor Kelas Tidak Tersedia</h1>
          <p className="mt-2 text-sm leading-relaxed text-slate-600">{pausedReason}</p>
          <button
            type="button"
            onClick={onGoHome}
            className={`mt-6 inline-flex h-11 items-center justify-center rounded-xl border border-white/25 px-5 text-sm font-bold text-white shadow-sm transition ${palette.buttonBg}`}
          >
            Kembali ke Beranda Portal
          </button>
        </div>
      </div>
    );
  }

  const paidCount = memberRows.filter((m) => m.status === 'PAID').length;
  const pendingCount = memberRows.filter((m) => m.status === 'PENDING_VERIFICATION').length;
  const unpaidCount = memberRows.filter((m) => m.status === 'UNPAID').length;

  return (
    <div className="mx-auto max-w-4xl space-y-6 px-4 py-6 sm:px-6">
      {/* Header Banner (Unified with PublicReportPage UI) */}
      <section
        className={`print-card glass-hero relative overflow-hidden rounded-3xl bg-gradient-to-br ${palette.heroGradient} p-6 text-white backdrop-blur-xl sm:p-7`}
      >
        <div
          aria-hidden="true"
          className="no-print pointer-events-none absolute -top-14 -right-14 h-48 w-48 rounded-full bg-white/15 blur-2xl"
        />
        <div className="relative flex flex-wrap items-start justify-between gap-4">
          <div className="space-y-1.5">
            <div className="flex flex-wrap items-center gap-2">
              <span className="glass-hero-tile rounded-full px-3 py-0.5 text-xs font-semibold">
                {isDemo ? 'Pratinjau Demo Laporan Kas' : 'Laporan Keuangan Resmi • Live'}
              </span>
              <span className="glass-hero-tile rounded-full px-2.5 py-0.5 font-mono text-xs font-bold">
                {classRoom.classCode}
              </span>
            </div>
            <h1 className="text-2xl font-extrabold tracking-tight sm:text-3xl">{classRoom.name}</h1>
            <p className="text-sm text-white/90">
              Periode: <span className="font-semibold">{activePeriod?.title || 'Semua Periode'}</span> • Bendahara:{' '}
              <span className="font-semibold">{classRoom.treasurerName}</span>
            </p>
            <p className="text-xs text-white/80">
              {paidCount}/{memberRows.length} Lunas • Sinkronisasi Real-time
            </p>
          </div>

          <div className="no-print flex flex-wrap gap-2">
            <button
              type="button"
              onClick={() => qrisSectionRef.current?.scrollIntoView({ behavior: 'smooth' })}
              className="inline-flex h-11 items-center gap-2 rounded-xl border border-amber-200/60 bg-amber-400 px-4 text-xs font-extrabold text-slate-950 shadow-sm transition hover:bg-amber-300"
            >
              <QrCode className="h-4 w-4" />
              Bayar Kas via QRIS
            </button>
            <button
              type="button"
              onClick={() => window.print()}
              className="glass-hero-tile inline-flex h-11 items-center gap-2 rounded-xl px-4 text-xs font-bold text-white transition hover:bg-white/25"
            >
              <Printer className="h-4 w-4" />
              Cetak / Simpan PDF
            </button>
          </div>
        </div>
      </section>

      {/* Period Selector Pills */}
      {periods.length > 1 && (
        <div className="no-print flex flex-wrap gap-2">
          {periods.map((p) => (
            <button
              key={p.id}
              type="button"
              onClick={() => {
                setSelectedPeriodId(p.id);
                setPayPeriodId(p.id);
              }}
              className={`rounded-full px-3.5 py-1.5 text-xs font-bold transition ${
                activePeriod?.id === p.id
                  ? `${palette.buttonBg} border border-white/25 text-white shadow-sm`
                  : 'glass-pill text-slate-700'
              }`}
            >
              {p.title}
            </button>
          ))}
        </div>
      )}

      {/* Active Reminder Banner */}
      {latestReminder && (
        <section className="no-print glass-card flex flex-wrap items-start justify-between gap-3 rounded-3xl border border-amber-300/70 bg-amber-50/85 p-4 sm:p-5">
          <div className="flex items-start gap-3">
            <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-2xl bg-amber-200/80 text-amber-900">
              <BellRing className="h-5 w-5" />
            </span>
            <div className="space-y-1">
              <span className="inline-block rounded-full bg-amber-200/90 px-2.5 py-0.5 text-[11px] font-bold text-amber-950">
                Pengingat Bendahara • {latestReminder.periodTitle}
              </span>
              <h2 className="text-sm font-extrabold text-slate-900">{latestReminder.title}</h2>
              <p className="whitespace-pre-line text-xs leading-relaxed text-slate-700">
                {latestReminder.message}
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={() => qrisSectionRef.current?.scrollIntoView({ behavior: 'smooth' })}
            className="inline-flex h-9 shrink-0 items-center gap-1.5 rounded-xl bg-amber-500 px-3.5 text-xs font-extrabold text-slate-950 hover:bg-amber-400"
          >
            <QrCode className="h-3.5 w-3.5" />
            Bayar Sekarang
          </button>
        </section>
      )}

      {/* Balance Summary Report Cards */}
      <section className="grid gap-3.5 sm:grid-cols-3">
        <div className="print-card glass-card rounded-2xl p-5 transition duration-200 hover:-translate-y-0.5">
          <div className="flex items-center justify-between text-xs font-semibold text-slate-600">
            <span>Total Pemasukan</span>
            <span className="inline-flex h-8 w-8 items-center justify-center rounded-xl border border-emerald-200/80 bg-emerald-100/75 backdrop-blur-xs">
              <TrendingUp className="h-4 w-4 text-emerald-700" />
            </span>
          </div>
          <p className="font-money mt-2 text-2xl font-bold text-emerald-700">
            {formatRupiah(summary.totalIncome)}
          </p>
        </div>

        <div className="print-card glass-card rounded-2xl p-5 transition duration-200 hover:-translate-y-0.5">
          <div className="flex items-center justify-between text-xs font-semibold text-slate-600">
            <span>Total Pengeluaran</span>
            <span className="inline-flex h-8 w-8 items-center justify-center rounded-xl border border-rose-200/80 bg-rose-100/75 backdrop-blur-xs">
              <TrendingDown className="h-4 w-4 text-rose-600" />
            </span>
          </div>
          <p className="font-money mt-2 text-2xl font-bold text-rose-600">
            {formatRupiah(summary.totalExpense)}
          </p>
        </div>

        <div className="print-card glass-card rounded-2xl p-5 transition duration-200 hover:-translate-y-0.5">
          <div className="flex items-center justify-between text-xs font-semibold text-slate-600">
            <span>Saldo Akhir Kas</span>
            <span className={`inline-flex h-8 w-8 items-center justify-center rounded-xl border border-white/75 backdrop-blur-xs ${palette.accentBg}`}>
              <Wallet className={`h-4 w-4 ${palette.accentText}`} />
            </span>
          </div>
          <p className={`font-money mt-2 text-2xl font-bold ${palette.accentText}`}>
            {formatRupiah(summary.netBalance)}
          </p>
        </div>
      </section>

      {/* Prominent QRIS Payment & Self-Confirmation Section */}
      <section
        ref={qrisSectionRef}
        id="bayar-qris"
        className="no-print glass-card rounded-3xl p-5 sm:p-6"
      >
        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-200/60 pb-4">
          <div>
            <span
              className={`inline-flex items-center gap-1 rounded-full border border-white/75 px-2.5 py-0.5 text-xs font-bold backdrop-blur-xs ${palette.badgeBg} ${palette.badgeText}`}
            >
              <QrCode className="h-3.5 w-3.5" />
              Pembayaran Kas Mandiri
            </span>
            <h2 className="mt-1.5 text-lg font-extrabold text-slate-900">
              Bayar Kas via QRIS &amp; Konfirmasi
            </h2>
            <p className="text-xs text-slate-600">
              Nominal iuran default:{' '}
              <span className="font-money font-bold text-slate-900">
                {formatRupiah(activePeriod?.targetAmount || classRoom.defaultFee)}
              </span>
            </p>
          </div>
        </div>

        <div className="mt-5 grid gap-6 md:grid-cols-2">
          {/* QRIS Card */}
          <div className="glass-card-subtle flex flex-col items-center justify-center rounded-2xl p-5 text-center">
            <p className="text-xs font-semibold uppercase tracking-wider text-slate-600">
              Penerima / Merchant QRIS
            </p>
            <p className="mt-0.5 text-sm font-bold text-slate-900">{classRoom.merchantName}</p>

            {qrisDataUrl ? (
              <>
                <div className="mt-4 rounded-2xl border border-white/90 bg-white/90 p-3 shadow-sm backdrop-blur-md">
                  <img
                    src={qrisDataUrl}
                    alt={`QRIS ${classRoom.merchantName}`}
                    className="h-56 w-56 object-contain"
                  />
                </div>
                <button
                  type="button"
                  onClick={() => {
                    const ok = downloadBase64Image(
                      classRoom.qrisImageBase64 || '',
                      `QRIS-${classRoom.classCode || 'KasKU'}.jpg`
                    );
                    if (ok) {
                      onToast('Gambar QRIS diunduh! Scan dari galeri di aplikasi e-wallet/m-banking.');
                    }
                  }}
                  className="glass-pill mt-4 inline-flex h-11 items-center gap-2 rounded-xl px-4 text-xs font-bold text-slate-800"
                >
                  <Download className="h-4 w-4" />
                  Unduh Gambar QRIS
                </button>
              </>
            ) : (
              <div className="glass-card-subtle mt-4 rounded-2xl border-dashed px-5 py-8 text-xs text-slate-500">
                Bendahara belum mengunggah gambar kode QRIS untuk kelas ini.
              </div>
            )}
          </div>

          {/* Konfirmasi Sudah Bayar Form */}
          <div>
            {submittedConfirmation ? (
              <div className="flex h-full flex-col items-center justify-center rounded-2xl border border-emerald-200/80 bg-emerald-50/75 p-6 text-center backdrop-blur-lg">
                <CheckCircle2 className="h-12 w-12 text-emerald-600" />
                <h3 className="mt-3 text-lg font-extrabold text-emerald-950">
                  Konfirmasi Pembayaran Terkirim!
                </h3>
                <p className="mt-1.5 text-sm text-emerald-900">
                  Pembayaran atas nama <span className="font-bold">{submittedConfirmation.memberName}</span> sebesar{' '}
                  <span className="font-money font-bold">{formatRupiah(submittedConfirmation.amount)}</span> berstatus{' '}
                  <span className="font-bold text-amber-700">Menunggu Verifikasi</span> bendahara.
                </p>
                <button
                  type="button"
                  onClick={() => setSubmittedConfirmation(null)}
                  className="mt-5 inline-flex h-10 items-center rounded-xl border border-emerald-300/80 bg-white/85 px-4 text-xs font-bold text-emerald-900 backdrop-blur-xs transition hover:bg-white"
                >
                  Kirim Konfirmasi Lain
                </button>
              </div>
            ) : (
              <form onSubmit={handleSubmitProof} className="space-y-3.5">
                <h3 className="text-sm font-bold text-slate-900">Konfirmasi Sudah Bayar</h3>

                {periods.length > 1 && (
                  <div>
                    <label htmlFor="live-period-select" className="block text-xs font-semibold text-slate-700">
                      Periode Tagihan
                    </label>
                    <select
                      id="live-period-select"
                      value={payPeriodId}
                      onChange={(e) => setPayPeriodId(e.target.value)}
                      className="glass-input mt-1 w-full rounded-xl px-3 py-2.5 text-sm font-medium text-slate-900"
                    >
                      {periods.map((p) => (
                        <option key={p.id} value={p.id}>
                          {p.title} ({formatRupiah(p.targetAmount)})
                        </option>
                      ))}
                    </select>
                  </div>
                )}

                <div>
                  <label htmlFor="live-member-select" className="block text-xs font-semibold text-slate-700">
                    Nama Siswa
                  </label>
                  <select
                    id="live-member-select"
                    value={payMemberId}
                    onChange={(e) => handleSelectPayMember(e.target.value)}
                    className="glass-input mt-1 w-full rounded-xl px-3 py-2.5 text-sm font-medium text-slate-900"
                    required
                  >
                    {memberRows.map((m) => (
                      <option key={m.memberId} value={m.memberId}>
                        {m.memberName}{' '}
                        {m.status === 'PAID'
                          ? '(Lunas)'
                          : m.status === 'PENDING_VERIFICATION'
                          ? '(Menunggu Verifikasi)'
                          : '(Belum Lunas)'}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label htmlFor="live-amount" className="block text-xs font-semibold text-slate-700">
                    Nominal yang Dibayar (Rp)
                  </label>
                  <input
                    id="live-amount"
                    type="number"
                    min={1}
                    max={100000000}
                    value={payAmount}
                    onChange={(e) => setPayAmount(e.target.value)}
                    className="glass-input font-money mt-1 w-full rounded-xl px-3 py-2.5 text-sm font-bold text-slate-900"
                    required
                  />
                </div>

                <div>
                  <label htmlFor="live-note" className="block text-xs font-semibold text-slate-700">
                    Catatan (Opsional)
                  </label>
                  <input
                    id="live-note"
                    type="text"
                    maxLength={200}
                    value={payNote}
                    onChange={(e) => setPayNote(e.target.value)}
                    placeholder="Misal: Transfer QRIS via GoPay / BCA Mobile"
                    className="glass-input mt-1 w-full rounded-xl px-3 py-2.5 text-sm text-slate-900"
                  />
                </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-700">
                    Upload Bukti Transfer (Screenshot QRIS)
                  </label>
                  <label className="mt-1 flex cursor-pointer items-center justify-center gap-2 rounded-xl border border-dashed border-slate-300/90 bg-white/55 px-4 py-3 text-xs font-semibold text-slate-700 backdrop-blur-sm transition hover:bg-white/80">
                    <Upload className="h-4 w-4" />
                    <span>{proofPreviewUrl ? 'Ganti Gambar Bukti Transfer' : 'Pilih Screenshot Bukti Transfer'}</span>
                    <input
                      type="file"
                      accept="image/*"
                      onChange={handleProofFile}
                      className="hidden"
                    />
                  </label>
                  {proofPreviewUrl && (
                    <div className="relative mt-2 inline-block">
                      <img
                        src={proofPreviewUrl}
                        alt="Pratinjau bukti transfer"
                        className="h-28 rounded-xl border border-white/85 object-cover shadow-xs"
                      />
                      <button
                        type="button"
                        onClick={() => setProofBase64('')}
                        aria-label="Hapus bukti"
                        className="absolute -top-2 -right-2 rounded-full bg-slate-900 p-1 text-white shadow-sm"
                      >
                        <X className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  )}
                </div>

                <button
                  type="submit"
                  disabled={submitting}
                  className={`inline-flex h-12 w-full items-center justify-center gap-2 rounded-xl border border-white/25 px-5 text-sm font-bold text-white shadow-sm transition disabled:opacity-60 ${palette.buttonBg}`}
                >
                  <Send className="h-4 w-4" />
                  {submitting ? 'Mengirim Konfirmasi...' : 'Kirim Konfirmasi Sudah Bayar'}
                </button>
              </form>
            )}
          </div>
        </div>
      </section>

      {/* Member Payment Status Report Card */}
      <section className="print-card glass-card rounded-3xl p-5 sm:p-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="flex items-center gap-2 text-lg font-extrabold text-slate-900">
              <span className={`inline-flex h-8 w-8 items-center justify-center rounded-xl border border-white/75 backdrop-blur-xs ${palette.accentBg}`}>
                <Users className={`h-4 w-4 ${palette.accentText}`} />
              </span>
              Status Pembayaran Anggota ({memberRows.length})
            </h2>
            <p className="mt-1 text-xs text-slate-600">
              {paidCount} Lunas • {pendingCount} Menunggu Verifikasi • {unpaidCount} Belum Bayar
            </p>
          </div>
        </div>

        <div className="no-print mt-4 flex flex-wrap items-center gap-2.5">
          <div className="relative min-w-[200px] flex-1">
            <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              type="search"
              value={memberSearch}
              onChange={(e) => setMemberSearch(e.target.value)}
              placeholder="Cari nama siswa..."
              className="glass-input w-full rounded-xl py-2 pr-3 pl-9 text-sm text-slate-900"
            />
          </div>
          <div className="flex flex-wrap gap-1.5">
            {(
              [
                ['ALL', 'Semua'],
                ['PAID', 'Lunas'],
                ['PENDING', 'Menunggu'],
                ['UNPAID', 'Belum Bayar'],
              ] as const
            ).map(([key, label]) => (
              <button
                key={key}
                type="button"
                onClick={() => setMemberFilter(key)}
                className={`rounded-full px-3 py-1.5 text-xs font-bold transition ${
                  memberFilter === key
                    ? `${palette.buttonBg} border border-white/25 text-white shadow-sm`
                    : 'glass-pill text-slate-700'
                }`}
              >
                {label}
              </button>
            ))}
          </div>
        </div>

        <div className="mt-4 divide-y divide-slate-200/55">
          {filteredMemberRows.length === 0 ? (
            <p className="py-8 text-center text-sm text-slate-500">
              Tidak ada data anggota yang cocok dengan filter ini.
            </p>
          ) : (
            filteredMemberRows.map((member) => {
              const badge =
                member.status === 'PAID'
                  ? { label: 'Lunas', cls: 'border-emerald-200/80 bg-emerald-100/80 text-emerald-800', Icon: CheckCircle2 }
                  : member.status === 'PENDING_VERIFICATION'
                  ? { label: 'Menunggu Verifikasi', cls: 'border-amber-200/80 bg-amber-100/80 text-amber-800', Icon: Clock }
                  : { label: 'Belum Bayar', cls: 'border-rose-200/80 bg-rose-100/80 text-rose-800', Icon: Clock };
              const StatusIcon = badge.Icon;

              return (
                <div
                  key={member.memberId}
                  className="flex flex-wrap items-center justify-between gap-2 rounded-xl px-2 py-3 transition hover:bg-white/45"
                >
                  <div>
                    <p className="text-sm font-bold text-slate-900">
                      {member.studentNumber ? `${member.studentNumber}. ` : ''}
                      {member.memberName}
                    </p>
                    <p className="font-money text-xs text-slate-600">
                      Terbayar {formatRupiah(member.paidAmount)} / {formatRupiah(member.targetAmount)}
                    </p>
                  </div>
                  <span
                    className={`inline-flex items-center gap-1 rounded-full border px-2.5 py-1 text-xs font-bold backdrop-blur-xs ${badge.cls}`}
                  >
                    <StatusIcon className="h-3.5 w-3.5" />
                    {badge.label}
                  </span>
                </div>
              );
            })
          )}
        </div>
      </section>

      {/* Ledger Transaction History Report Card */}
      <section className="print-card glass-card rounded-3xl p-5 sm:p-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="text-lg font-extrabold text-slate-900">
              Riwayat Transaksi ({filteredTransactions.length})
            </h2>
            <p className="text-xs text-slate-600">Daftar pemasukan terverifikasi dan pengeluaran kas kelas.</p>
          </div>
          <div className="no-print flex gap-1.5">
            {(
              [
                ['ALL', 'Semua'],
                ['INCOME', 'Pemasukan'],
                ['EXPENSE', 'Pengeluaran'],
              ] as const
            ).map(([key, label]) => (
              <button
                key={key}
                type="button"
                onClick={() => setTxFilter(key)}
                className={`rounded-full px-3 py-1.5 text-xs font-bold transition ${
                  txFilter === key
                    ? `${palette.buttonBg} border border-white/25 text-white shadow-sm`
                    : 'glass-pill text-slate-700'
                }`}
              >
                {label}
              </button>
            ))}
          </div>
        </div>

        <div className="mt-4 divide-y divide-slate-200/55">
          {filteredTransactions.length === 0 ? (
            <p className="py-8 text-center text-sm text-slate-500">Belum ada transaksi pada filter ini.</p>
          ) : (
            filteredTransactions.map((tx) => {
              const isExpense = tx.type === 'EXPENSE';
              return (
                <div
                  key={tx.id}
                  className="flex items-center justify-between gap-3 rounded-xl px-2 py-3 transition hover:bg-white/45"
                >
                  <div className="min-w-0">
                    <p className="truncate text-sm font-bold text-slate-900">{tx.title}</p>
                    <p className="text-xs text-slate-600">
                      {tx.subtitle}
                      {tx.periodTitle ? ` • ${tx.periodTitle}` : ''} • {tx.dateLabel}
                    </p>
                  </div>
                  <span
                    className={`font-money shrink-0 text-sm font-bold ${
                      isExpense ? 'text-rose-600' : 'text-emerald-700'
                    }`}
                  >
                    {isExpense ? '-' : '+'}
                    {formatRupiah(tx.amount)}
                  </span>
                </div>
              );
            })
          )}
        </div>
      </section>
    </div>
  );
}
