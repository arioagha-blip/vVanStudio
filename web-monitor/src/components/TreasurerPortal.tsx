import { useEffect, useMemo, useState } from 'react';
import {
  ArrowLeftRight,
  FolderSync,
  Home,
  Plus,
  Share2,
  ShieldCheck,
  Users,
} from 'lucide-react';
import type { User } from 'firebase/auth';
import { collection, getDocs, query, where } from 'firebase/firestore';
import { buildDemoMonitorWorkspace } from '../lib/demoData';
import {
  getKasFirestore,
  subscribeClassWorkspace,
  subscribeMyClasses,
} from '../lib/firebase';
import { createFirestoreDocId, timestampSeconds } from '../lib/formatters';
import {
  addCoTreasurerWeb,
  addCustomCategoryWeb,
  addOrUpdateStudentWeb,
  approveOrRejectQrisWeb,
  buildMonthRange,
  buildReminderEmailText,
  createBillPeriodWeb,
  createClassRoomWeb,
  createSharedReportWeb,
  deleteStudentWeb,
  joinClassByCodeWeb,
  recordCashflowWeb,
  removeCoTreasurerWeb,
  restoreBackupWeb,
  sendBillReminderWeb,
  toggleSharedReportActiveWeb,
  toggleSlotPaymentWeb,
  updateClassConfigWeb,
  verifyPublicConfirmationWeb,
} from '../lib/treasurerService';
import type {
  KasBackupSnapshot,
  KasLedgerItem,
  LiveClassRoom,
  LiveExpense,
  LiveIncome,
  LiveMember,
  LivePayment,
  LivePaymentConfirmation,
  LivePeriod,
  LiveQrisSubmission,
  LiveReminder,
  PeriodScheme,
  PortalPageId,
  SharedReportDocument,
  ThemeId,
} from '../types/kasku';
import { BackupExportPage } from './BackupExportPage';
import { DashboardPage } from './DashboardPage';
import { MembersBillingPage } from './MembersBillingPage';
import { ShareReportPage } from './ShareReportPage';
import { TeamTreasurerPage } from './TeamTreasurerPage';
import { TransactionFormPage } from './TransactionFormPage';
import {
  AddTreasurerSheet,
  ClassSelectorSheet,
  CreateJoinClassSheet,
  NewBillSheet,
  ReminderSheetModal,
  StudentEditorModal,
} from './TreasurerSheets';

interface TreasurerPortalProps {
  user: User | null;
  isDemo: boolean;
  themeId: ThemeId;
  initialPage?: PortalPageId;
  onGoogleSignIn: () => void;
  onSignOut: () => void;
  onOpenPublicReport: (shareId: string) => void;
  onExitDemo: () => void;
  onToast: (msg: string, isError?: boolean) => void;
}

export function TreasurerPortal({
  user,
  isDemo,
  themeId,
  initialPage = 'dashboard',
  onGoogleSignIn,
  onSignOut,
  onOpenPublicReport,
  onExitDemo,
  onToast,
}: TreasurerPortalProps) {
  const [activePage, setActivePage] = useState<PortalPageId>(initialPage);
  const [txInitialIncome, setTxInitialIncome] = useState(true);
  const [busy, setBusy] = useState(false);

  // Live Firestore classes list
  const [classes, setClasses] = useState<LiveClassRoom[]>([]);
  const [selectedClassId, setSelectedClassId] = useState('');
  const [loadingClasses, setLoadingClasses] = useState(!isDemo);

  // Active workspace data
  const demoSeed = useMemo(() => buildDemoMonitorWorkspace('XIIPA2'), []);
  const [classRoom, setClassRoom] = useState<LiveClassRoom | null>(isDemo ? demoSeed.classRoom : null);
  const [periods, setPeriods] = useState<LivePeriod[]>(isDemo ? demoSeed.periods : []);
  const [members, setMembers] = useState<LiveMember[]>(isDemo ? demoSeed.members : []);
  const [payments, setPayments] = useState<LivePayment[]>(isDemo ? demoSeed.payments : []);
  const [incomes, setIncomes] = useState<LiveIncome[]>(isDemo ? demoSeed.incomes : []);
  const [expenses, setExpenses] = useState<LiveExpense[]>(isDemo ? demoSeed.expenses : []);
  const [submissions, setSubmissions] = useState<LiveQrisSubmission[]>(isDemo ? demoSeed.submissions : []);
  const [confirmations, setConfirmations] = useState<LivePaymentConfirmation[]>(isDemo ? demoSeed.confirmations : []);
  const [reminders, setReminders] = useState<LiveReminder[]>([]);

  const [selectedPeriodId, setSelectedPeriodId] = useState<string>(isDemo ? demoSeed.periods[0]?.id || '' : '');
  const [latestShareId, setLatestShareId] = useState<string>(isDemo ? 'DemoPublicReport2026' : '');
  const [reportIsActive, setReportIsActive] = useState(true);

  // Bottom Sheets & Modals
  const [showClassSelector, setShowClassSelector] = useState(false);
  const [showNewBillSheet, setShowNewBillSheet] = useState(false);
  const [showAddTreasurerSheet, setShowAddTreasurerSheet] = useState(false);
  const [showReminderSheet, setShowReminderSheet] = useState(false);
  const [createJoinMode, setCreateJoinMode] = useState<'create' | 'join' | null>(null);
  const [studentEditor, setStudentEditor] = useState<{ open: boolean; member: LiveMember | null }>({
    open: false,
    member: null,
  });

  // Subscribe to classes list in live Firebase mode
  useEffect(() => {
    if (isDemo) {
      setClasses([demoSeed.classRoom]);
      setSelectedClassId(demoSeed.classRoom.id);
      setClassRoom(demoSeed.classRoom);
      setPeriods(demoSeed.periods);
      setMembers(demoSeed.members);
      setPayments(demoSeed.payments);
      setIncomes(demoSeed.incomes);
      setExpenses(demoSeed.expenses);
      setSubmissions(demoSeed.submissions);
      setConfirmations(demoSeed.confirmations);
      setSelectedPeriodId(demoSeed.periods[0]?.id || '');
      setLoadingClasses(false);
      return;
    }

    if (!user?.uid) {
      setLoadingClasses(false);
      return;
    }

    let unsub: (() => void) | null = null;
    let cancelled = false;
    setLoadingClasses(true);

    getKasFirestore().then((db) => {
      if (!db || cancelled) {
        setLoadingClasses(false);
        return;
      }
      unsub = subscribeMyClasses(
        db,
        user.uid,
        (rows) => {
          setClasses(rows);
          setSelectedClassId((prev) => (rows.some((r) => r.id === prev) ? prev : rows[0]?.id || ''));
          setLoadingClasses(false);
        },
        (err) => {
          onToast(err.message || 'Gagal memuat daftar kelas.', true);
          setLoadingClasses(false);
        }
      );
    });

    return () => {
      cancelled = true;
      unsub?.();
    };
  }, [isDemo, user?.uid, demoSeed]);

  // Subscribe to selected class workspace in live mode
  useEffect(() => {
    if (isDemo || !user?.uid || !selectedClassId) return;
    const roomMeta = classes.find((c) => c.id === selectedClassId);
    const hasAccess = Boolean(
      roomMeta &&
        (roomMeta.treasurerUid === user.uid ||
          (roomMeta.coTreasurerUids || []).includes(user.uid))
    );

    let unsub: (() => void) | null = null;
    let cancelled = false;
    getKasFirestore().then((db) => {
      if (!db || cancelled) return;
      unsub = subscribeClassWorkspace(db, selectedClassId, user.uid, hasAccess, {
        onClassRoom: setClassRoom,
        onPeriods: (ps) => {
          setPeriods(ps);
          setSelectedPeriodId((prev) => (ps.some((p) => p.id === prev) ? prev : ps[0]?.id || ''));
        },
        onMembers: setMembers,
        onPayments: setPayments,
        onIncomes: setIncomes,
        onExpenses: setExpenses,
        onSubmissions: setSubmissions,
        onConfirmations: setConfirmations,
        onReminders: setReminders,
      });

      // Resolve latest existing shared report link for this class
      if (roomMeta?.treasurerUid) {
        getDocs(
          query(
            collection(db, 'shared_reports'),
            where('classId', '==', selectedClassId),
            where('treasurerUid', '==', roomMeta.treasurerUid)
          )
        )
          .then((snap) => {
            if (cancelled) return;
            if (snap.empty) {
              setLatestShareId('');
              return;
            }
            const sorted = [...snap.docs].sort((a, b) => {
              const sa = timestampSeconds(a.data()?.updatedAt || a.data()?.createdAt);
              const sb = timestampSeconds(b.data()?.updatedAt || b.data()?.createdAt);
              return sb - sa;
            });
            const latest = sorted[0];
            setLatestShareId(latest.id);
            setReportIsActive(latest.data()?.isActive !== false);
          })
          .catch(() => undefined);
      }
    });

    return () => {
      cancelled = true;
      unsub?.();
    };
  }, [isDemo, user?.uid, selectedClassId, classes]);

  const currentUid = isDemo ? 'demo_treasurer' : user?.uid || '';
  const isOwner = Boolean(classRoom && (isDemo || classRoom.treasurerUid === currentUid));
  const isTreasurer = Boolean(
    classRoom &&
      (isDemo ||
        classRoom.treasurerUid === currentUid ||
        (classRoom.coTreasurerUids || []).includes(currentUid))
  );

  const activePeriod = useMemo(
    () => periods.find((p) => p.id === selectedPeriodId) || periods[0] || null,
    [periods, selectedPeriodId]
  );

  const totals = useMemo(() => {
    const payIncome = payments.reduce((s, p) => s + (p.paidAmount || 0), 0);
    const otherIncome = incomes.reduce((s, i) => s + (i.amount || 0), 0);
    const totalIncome = payIncome + otherIncome;
    const totalExpense = expenses.reduce((s, e) => s + (e.amount || 0), 0);
    return {
      totalIncome,
      totalExpense,
      netBalance: totalIncome - totalExpense,
    };
  }, [payments, incomes, expenses]);

  const ledger: KasLedgerItem[] = useMemo(() => {
    const periodMap = new Map(periods.map((p) => [p.id, p.title]));
    const items: KasLedgerItem[] = [];

    payments
      .filter((p) => (p.paidAmount || 0) > 0 && (p.status === 'PAID' || p.status === 'UNPAID'))
      .forEach((p) => {
        if ((p.paidAmount || 0) <= 0) return;
        items.push({
          id: `pay_${p.id}`,
          title: `Iuran ${p.memberName}${p.monthLabel ? ` (${p.monthLabel})` : ''}`,
          subtitle: p.method === 'CASH' ? 'Tunai' : 'QRIS',
          periodId: p.periodId,
          periodTitle: periodMap.get(p.periodId) || 'Tagihan',
          amount: p.paidAmount,
          dateLabel: p.paidAtLabel || '-',
          type: p.method === 'CASH' ? 'INCOME_CASH' : 'INCOME_QRIS',
          sortSec: timestampSeconds(p.updatedAt || p.createdAt) || 2,
        });
      });

    incomes.forEach((inc) => {
      items.push({
        id: `inc_${inc.id}`,
        title: inc.title,
        subtitle: inc.category || 'Kas Masuk',
        periodId: inc.periodId,
        periodTitle: periodMap.get(inc.periodId) || 'Kas Umum',
        amount: inc.amount,
        dateLabel: inc.dateLabel,
        type: 'INCOME_OTHER',
        note: inc.note,
        sortSec: timestampSeconds(inc.createdAt) || 3,
      });
    });

    expenses.forEach((exp) => {
      items.push({
        id: `exp_${exp.id}`,
        title: exp.title,
        subtitle: exp.category || 'Pengeluaran',
        periodId: exp.periodId,
        periodTitle: periodMap.get(exp.periodId) || 'Kas Umum',
        amount: exp.amount,
        dateLabel: exp.dateLabel,
        type: 'EXPENSE',
        note: exp.note,
        sortSec: timestampSeconds(exp.createdAt) || 1,
      });
    });

    return items.sort((a, b) => b.sortSec - a.sortSec);
  }, [periods, payments, incomes, expenses]);

  const pendingSubmissions = useMemo(
    () => submissions.filter((s) => s.status.toUpperCase() === 'PENDING'),
    [submissions]
  );
  const pendingConfirmations = useMemo(
    () => confirmations.filter((c) => c.status.toLowerCase() === 'pending'),
    [confirmations]
  );

  const unpaidMembersForActivePeriod = useMemo(() => {
    if (!activePeriod) return members;
    const periodPays = payments.filter((p) => p.periodId === activePeriod.id);
    if (periodPays.length === 0) return members;
    return members.filter((m) => {
      const mPays = periodPays.filter((p) => p.memberId === m.id);
      if (mPays.length === 0) return true;
      return mPays.some((p) => p.status !== 'PAID');
    });
  }, [members, payments, activePeriod]);

  const reminderReportUrl = useMemo(() => {
    const origin = typeof window !== 'undefined' ? window.location.origin : 'https://kasku.web.app';
    if (latestShareId) return `${origin}/laporan/${latestShareId}`;
    if (classRoom?.classCode) return `${origin}/?kode=${encodeURIComponent(classRoom.classCode)}`;
    return origin;
  }, [latestShareId, classRoom?.classCode]);

  const reminderDownloadUrl = useMemo(() => {
    const origin = typeof window !== 'undefined' ? window.location.origin : 'https://kasku.web.app';
    return `${origin}/download`;
  }, []);

  const reminderDraft = useMemo(
    () =>
      buildReminderEmailText({
        className: classRoom?.name || 'Kelas',
        periodTitle: activePeriod?.title || 'Iuran Kas',
        amountDue: activePeriod?.targetAmount || classRoom?.defaultFee || 0,
        reportUrl: reminderReportUrl,
        downloadUrl: reminderDownloadUrl,
        unpaidNames: unpaidMembersForActivePeriod.map((m) => m.name),
      }),
    [classRoom?.name, classRoom?.defaultFee, activePeriod?.title, activePeriod?.targetAmount, reminderReportUrl, reminderDownloadUrl, unpaidMembersForActivePeriod]
  );

  // Action handlers working across both Demo Sandbox & Live Firestore
  const handleToggleSlotPayment = async (payment: LivePayment, markPaid: boolean) => {
    if (!classRoom || !isTreasurer) return;
    if (isDemo) {
      const dateLabel = new Intl.DateTimeFormat('id-ID', { day: '2-digit', month: 'short' }).format(new Date());
      setPayments((prev) =>
        prev.map((p) =>
          p.id === payment.id
            ? {
                ...p,
                paidAmount: markPaid ? p.targetAmount : 0,
                status: markPaid ? 'PAID' : 'UNPAID',
                method: markPaid ? 'CASH' : 'NONE',
                paidAtLabel: markPaid ? dateLabel : '-',
              }
            : p
        )
      );
      onToast(`${payment.memberName} ditandai ${markPaid ? 'Lunas' : 'Belum Bayar'}.`);
      return;
    }

    try {
      const db = await getKasFirestore();
      if (!db) return;
      await toggleSlotPaymentWeb(db, classRoom, payment, markPaid, 'CASH');
      onToast(`${payment.memberName} ditandai ${markPaid ? 'Lunas' : 'Belum Bayar'}.`);
    } catch (err) {
      onToast(err instanceof Error ? err.message : 'Gagal memperbarui status.', true);
    }
  };

  const handleCreateBill = async (data: {
    title: string;
    scheme: PeriodScheme;
    targetAmount: number;
    dueDateLabel: string;
    startMonth?: number;
    startYear?: number;
    endMonth?: number;
    endYear?: number;
  }) => {
    if (!classRoom) return;
    setBusy(true);
    try {
      if (isDemo) {
        const pid = createFirestoreDocId('per');
        const { monthKeys, monthLabels } = buildMonthRange(
          data.scheme,
          data.startMonth,
          data.startYear,
          data.endMonth,
          data.endYear
        );
        const newPeriod: LivePeriod = {
          id: pid,
          title: data.title,
          type: data.scheme === 'SEKALI_BAYAR' || data.scheme === 'TABUNGAN' ? 'EVENT' : 'ROUTINE',
          scheme: data.scheme,
          startMonth: data.startMonth,
          startYear: data.startYear,
          endMonth: data.endMonth,
          endYear: data.endYear,
          monthKeys,
          monthLabels,
          targetAmount: data.targetAmount,
          dueDateLabel: data.dueDateLabel,
          status: 'ACTIVE',
        };
        const newPayments: LivePayment[] = [];
        members.forEach((m) => {
          if (monthKeys.length > 0) {
            monthKeys.forEach((mk, idx) => {
              newPayments.push({
                id: `${pid}__${m.id}__${mk}`,
                periodId: pid,
                memberId: m.id,
                memberName: m.name,
                monthKey: mk,
                monthLabel: monthLabels[idx] || mk,
                targetAmount: data.targetAmount,
                paidAmount: 0,
                status: 'UNPAID',
                method: 'NONE',
                paidAtLabel: '-',
              });
            });
          } else {
            newPayments.push({
              id: `${pid}__${m.id}`,
              periodId: pid,
              memberId: m.id,
              memberName: m.name,
              targetAmount: data.targetAmount,
              paidAmount: 0,
              status: 'UNPAID',
              method: 'NONE',
              paidAtLabel: '-',
            });
          }
        });
        setPeriods((prev) => [...prev, newPeriod]);
        setPayments((prev) => [...prev, ...newPayments]);
        setSelectedPeriodId(pid);
        setShowNewBillSheet(false);
        onToast(`Tagihan "${data.title}" berhasil dibuat.`);
        return;
      }

      const db = await getKasFirestore();
      if (!db) return;
      const pid = await createBillPeriodWeb(db, classRoom, members, data);
      setSelectedPeriodId(pid);
      setShowNewBillSheet(false);
      onToast(`Tagihan "${data.title}" berhasil dibuat & disinkronkan.`);
    } catch (err) {
      onToast(err instanceof Error ? err.message : 'Gagal membuat tagihan.', true);
    } finally {
      setBusy(false);
    }
  };

  const handleSaveStudent = async (data: { name: string; studentNumber: string; gender: string; email: string }) => {
    if (!classRoom) return;
    setBusy(true);
    try {
      if (isDemo) {
        if (!studentEditor.member) {
          const mid = createFirestoreDocId('mem');
          const newMem: LiveMember = { id: mid, ...data };
          const addedPays: LivePayment[] = [];
          periods.forEach((p) => {
            const mKeys = p.monthKeys || [];
            if (mKeys.length > 0) {
              mKeys.forEach((mk, idx) =>
                addedPays.push({
                  id: `${p.id}__${mid}__${mk}`,
                  periodId: p.id,
                  memberId: mid,
                  memberName: data.name,
                  monthKey: mk,
                  monthLabel: p.monthLabels?.[idx] || mk,
                  targetAmount: p.targetAmount,
                  paidAmount: 0,
                  status: 'UNPAID',
                  method: 'NONE',
                  paidAtLabel: '-',
                })
              );
            } else {
              addedPays.push({
                id: `${p.id}__${mid}`,
                periodId: p.id,
                memberId: mid,
                memberName: data.name,
                targetAmount: p.targetAmount,
                paidAmount: 0,
                status: 'UNPAID',
                method: 'NONE',
                paidAtLabel: '-',
              });
            }
          });
          setMembers((prev) => [...prev, newMem]);
          setPayments((prev) => [...prev, ...addedPays]);
        } else {
          const targetId = studentEditor.member.id;
          setMembers((prev) => prev.map((m) => (m.id === targetId ? { ...m, ...data } : m)));
          setPayments((prev) =>
            prev.map((p) => (p.memberId === targetId ? { ...p, memberName: data.name } : p))
          );
        }
        setStudentEditor({ open: false, member: null });
        onToast(`Data siswa "${data.name}" disimpan.`);
        return;
      }

      const db = await getKasFirestore();
      if (!db) return;
      await addOrUpdateStudentWeb(db, classRoom, periods, payments, {
        existingMember: studentEditor.member,
        ...data,
      });
      setStudentEditor({ open: false, member: null });
      onToast(`Data siswa "${data.name}" disimpan.`);
    } catch (err) {
      onToast(err instanceof Error ? err.message : 'Gagal menyimpan siswa.', true);
    } finally {
      setBusy(false);
    }
  };

  const handleDeleteStudent = async (member: LiveMember) => {
    if (!classRoom) return;
    if (isDemo) {
      setMembers((prev) => prev.filter((m) => m.id !== member.id));
      setPayments((prev) => prev.filter((p) => p.memberId !== member.id));
      onToast(`Siswa "${member.name}" dihapus.`);
      return;
    }
    try {
      const db = await getKasFirestore();
      if (!db) return;
      await deleteStudentWeb(db, classRoom, member.id, payments);
      onToast(`Siswa "${member.name}" dihapus.`);
    } catch (err) {
      onToast(err instanceof Error ? err.message : 'Gagal menghapus siswa.', true);
    }
  };

  const handleSaveCashflow = async (data: {
    isIncome: boolean;
    periodId: string;
    title: string;
    category: string;
    amount: number;
    dateLabel: string;
    note: string;
  }) => {
    if (!classRoom) return;
    setBusy(true);
    try {
      if (isDemo) {
        const id = createFirestoreDocId(data.isIncome ? 'inc' : 'exp');
        if (data.isIncome) {
          setIncomes((prev) => [{ id, ...data }, ...prev]);
        } else {
          setExpenses((prev) => [{ id, ...data }, ...prev]);
        }
        onToast(`${data.isIncome ? 'Pemasukan' : 'Pengeluaran'} "${data.title}" berhasil dicatat.`);
        setActivePage('dashboard');
        return;
      }

      const db = await getKasFirestore();
      if (!db) return;
      await recordCashflowWeb(db, classRoom, currentUid, data);
      onToast(`${data.isIncome ? 'Pemasukan' : 'Pengeluaran'} "${data.title}" disimpan.`);
      setActivePage('dashboard');
    } catch (err) {
      onToast(err instanceof Error ? err.message : 'Gagal menyimpan transaksi.', true);
    } finally {
      setBusy(false);
    }
  };

  const handleGenerateSharedReport = async (whatsappMessage: string): Promise<SharedReportDocument | null> => {
    if (!classRoom) return null;
    if (isDemo) {
      onToast('Demo Laporan Publik siap dibagikan.');
      return null;
    }
    setBusy(true);
    try {
      const db = await getKasFirestore();
      if (!db) return null;
      const shareId = latestShareId || createFirestoreDocId('rpt').replace('_', '');
      const report: SharedReportDocument = {
        shareId,
        classId: classRoom.id,
        className: classRoom.name,
        classCode: classRoom.classCode,
        treasurerUid: classRoom.treasurerUid,
        treasurerName: classRoom.treasurerName,
        merchantName: classRoom.merchantName,
        qrisImageBase64: classRoom.qrisImageBase64 || null,
        reportBackground: classRoom.reportBackground || 'DEFAULT_MINT',
        whatsappMessage,
        periodTitle: activePeriod?.title || 'Laporan Kas Kelas',
        defaultFee: classRoom.defaultFee,
        totalIncome: totals.totalIncome,
        totalExpense: totals.totalExpense,
        netBalance: totals.netBalance,
        isActive: true,
        membersSummary: members.map((m) => {
          const mp = payments.filter((p) => p.memberId === m.id);
          const paid = mp.reduce((s, p) => s + (p.paidAmount || 0), 0);
          const target = mp.reduce((s, p) => s + (p.targetAmount || 0), 0);
          return {
            memberId: m.id,
            memberName: m.name,
            studentNumber: m.studentNumber,
            gender: m.gender || '',
            status: paid >= target && target > 0 ? 'PAID' : 'UNPAID',
            paidAmount: paid,
            targetAmount: target,
            totalPaid: paid,
            totalTarget: target,
            arrearsAmount: Math.max(0, target - paid),
            paidPeriodsCount: mp.filter((p) => p.status === 'PAID').length,
            totalPeriodsCount: mp.length,
          };
        }),
        transactionsSummary: ledger.slice(0, 180).map((tx) => ({
          id: tx.id,
          title: tx.title,
          subtitle: tx.subtitle,
          periodId: tx.periodId,
          periodTitle: tx.periodTitle,
          amount: tx.amount,
          dateLabel: tx.dateLabel,
          type: tx.type,
        })),
      };
      await createSharedReportWeb(db, report);
      setLatestShareId(shareId);
      setReportIsActive(true);
      onToast('Link & QR Laporan Publik berhasil dibuat!');
      return report;
    } catch (err) {
      onToast(err instanceof Error ? err.message : 'Gagal membuat laporan publik.', true);
      return null;
    } finally {
      setBusy(false);
    }
  };

  if (loadingClasses) {
    return (
      <div className="mx-auto max-w-xl px-4 py-16 text-center">
        <div className="glass-card rounded-3xl p-8">
          <div className="mx-auto h-10 w-10 animate-spin rounded-full border-4 border-emerald-200 border-t-emerald-700" />
          <p className="mt-4 text-sm font-bold text-slate-700">Memuat ruang kas kelas Anda...</p>
        </div>
      </div>
    );
  }

  if (!classRoom) {
    return (
      <div className="mx-auto max-w-xl px-4 py-10">
        <div className="glass-card rounded-3xl p-6 text-center sm:p-8">
          <h2 className="text-xl font-extrabold text-slate-900">
            Selamat Datang, {user?.displayName || 'Pengguna KasKU'}!
          </h2>
          <p className="mt-2 text-xs leading-relaxed text-slate-600">
            Anda belum terhubung ke ruang kas kelas mana pun. Buat kelas baru sebagai Bendahara atau gabung dengan kode kelas yang dibagikan teman Anda.
          </p>
          <div className="mt-6 grid gap-3 sm:grid-cols-2">
            <button
              type="button"
              onClick={() => setCreateJoinMode('create')}
              className="inline-flex h-12 items-center justify-center gap-2 rounded-2xl bg-emerald-700 px-4 text-xs font-bold text-white shadow-md hover:bg-emerald-800"
            >
              <Plus className="h-4 w-4" />
              Buat Ruang Kas Kelas
            </button>
            <button
              type="button"
              onClick={() => setCreateJoinMode('join')}
              className="glass-card-subtle inline-flex h-12 items-center justify-center gap-2 rounded-2xl px-4 text-xs font-bold text-slate-800 hover:bg-white"
            >
              <Users className="h-4 w-4" />
              Gabung via Kode Kelas
            </button>
          </div>
          <button
            type="button"
            onClick={onExitDemo}
            className="mt-4 text-xs font-semibold text-emerald-700 hover:underline"
          >
            Kembali ke Beranda Portal
          </button>
        </div>

        <CreateJoinClassSheet
          mode={createJoinMode || 'create'}
          open={createJoinMode !== null}
          onClose={() => setCreateJoinMode(null)}
          defaultTreasurerName={user?.displayName || 'Bendahara'}
          busy={busy}
          onCreateClass={async (data) => {
            setBusy(true);
            try {
              const db = await getKasFirestore();
              if (!db || !user?.uid) return;
              const created = await createClassRoomWeb(db, user.uid, data);
              setSelectedClassId(created.id);
              setCreateJoinMode(null);
              onToast(`Kelas "${created.name}" berhasil dibuat!`);
            } catch (err) {
              onToast(err instanceof Error ? err.message : 'Gagal membuat kelas.', true);
            } finally {
              setBusy(false);
            }
          }}
          onJoinClass={async (code) => {
            setBusy(true);
            try {
              const db = await getKasFirestore();
              if (!db || !user?.uid) return;
              const cid = await joinClassByCodeWeb(db, user.uid, code);
              setSelectedClassId(cid);
              setCreateJoinMode(null);
              onToast(`Berhasil bergabung ke kelas ${code}.`);
            } catch (err) {
              onToast(err instanceof Error ? err.message : 'Gagal bergabung.', true);
            } finally {
              setBusy(false);
            }
          }}
        />
      </div>
    );
  }

  const navItems: Array<{ id: PortalPageId; label: string; icon: typeof Home }> = [
    { id: 'dashboard', label: 'Beranda', icon: Home },
    { id: 'iuran', label: 'Siswa & Iuran', icon: Users },
    { id: 'transaksi', label: 'Catat Kas', icon: ArrowLeftRight },
    { id: 'bagikan', label: 'Bagikan', icon: Share2 },
    { id: 'backup', label: 'Backup', icon: FolderSync },
    { id: 'tim', label: 'Tim', icon: ShieldCheck },
  ];

  return (
    <div className="mx-auto flex max-w-6xl gap-6 px-4 pb-24 pt-5 sm:px-6 lg:pb-10">
      {/* Desktop Glass Sidebar */}
      <aside className="no-print hidden w-60 shrink-0 lg:block">
        <div className="glass-card sticky top-20 space-y-1.5 rounded-3xl p-3">
          {navItems.map((item) => {
            const Icon = item.icon;
            const active = activePage === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => setActivePage(item.id)}
                className={`flex w-full items-center gap-3 rounded-2xl px-3.5 py-2.5 text-left text-xs font-bold transition ${
                  active
                    ? 'bg-emerald-700 text-white shadow-sm'
                    : 'text-slate-700 hover:bg-white/70'
                }`}
              >
                <Icon className="h-4 w-4 shrink-0" />
                <span>{item.label}</span>
              </button>
            );
          })}
        </div>
      </aside>

      {/* Main Content */}
      <div className="min-w-0 flex-1">
        {activePage === 'dashboard' && (
          <DashboardPage
            classRoom={classRoom}
            isDemo={isDemo}
            isTreasurer={isTreasurer}
            currentUid={currentUid}
            userName={user?.displayName || classRoom.treasurerName}
            themeId={themeId}
            totalIncome={totals.totalIncome}
            totalExpense={totals.totalExpense}
            netBalance={totals.netBalance}
            ledger={ledger}
            pendingSubmissions={pendingSubmissions}
            pendingConfirmations={pendingConfirmations}
            reminders={reminders}
            unpaidCount={unpaidMembersForActivePeriod.length}
            onOpenClassSelector={() => setShowClassSelector(true)}
            onNavigatePage={(page) => setActivePage(page)}
            onOpenCashIn={() => {
              setTxInitialIncome(true);
              setActivePage('transaksi');
            }}
            onOpenCashOut={() => {
              setTxInitialIncome(false);
              setActivePage('transaksi');
            }}
            onOpenReminder={() => setShowReminderSheet(true)}
            onApproveQris={async (sub) => {
              if (isDemo) {
                setSubmissions((prev) => prev.filter((s) => s.id !== sub.id));
                setPayments((prev) =>
                  prev.map((p) =>
                    p.periodId === sub.periodId && p.memberId === sub.memberId
                      ? { ...p, paidAmount: p.targetAmount, status: 'PAID', method: 'QRIS' }
                      : p
                  )
                );
                onToast(`Pembayaran ${sub.memberName} disetujui.`);
                return;
              }
              const db = await getKasFirestore();
              if (db) {
                await approveOrRejectQrisWeb(db, classRoom, sub, payments, true);
                onToast(`Pembayaran ${sub.memberName} disetujui.`);
              }
            }}
            onVerifyConfirmation={async (conf, approve) => {
              if (isDemo) {
                setConfirmations((prev) => prev.filter((c) => c.id !== conf.id));
                if (approve) {
                  setPayments((prev) =>
                    prev.map((p) =>
                      p.periodId === conf.periodId && p.memberId === conf.memberId
                        ? { ...p, paidAmount: p.targetAmount, status: 'PAID', method: 'QRIS' }
                        : p
                    )
                  );
                }
                onToast(
                  approve
                    ? `Konfirmasi ${conf.memberName} diverifikasi.`
                    : `Konfirmasi ${conf.memberName} ditolak.`
                );
                return;
              }
              const db = await getKasFirestore();
              if (db) {
                await verifyPublicConfirmationWeb(
                  db,
                  classRoom,
                  conf,
                  payments,
                  approve,
                  currentUid
                );
                onToast(
                  approve
                    ? `Konfirmasi ${conf.memberName} diverifikasi.`
                    : `Konfirmasi ${conf.memberName} ditolak.`
                );
              }
            }}
            onCopyCode={async () => {
              await navigator.clipboard.writeText(classRoom.classCode).catch(() => undefined);
              onToast(`Kode kelas ${classRoom.classCode} disalin!`);
            }}
            onToast={onToast}
          />
        )}

        {activePage === 'bagikan' && (
          <ShareReportPage
            classRoom={classRoom}
            isDemo={isDemo}
            isTreasurer={isTreasurer}
            themeId={themeId}
            activePeriodTitle={activePeriod?.title || 'Laporan Kas'}
            totalIncome={totals.totalIncome}
            totalExpense={totals.totalExpense}
            netBalance={totals.netBalance}
            latestShareId={latestShareId}
            reportIsActive={reportIsActive}
            busy={busy}
            onGenerateOrRefreshReport={handleGenerateSharedReport}
            onSelectReportBackground={async (bgId) => {
              if (isDemo) {
                setClassRoom((prev) => (prev ? { ...prev, reportBackground: bgId } : prev));
                onToast('Background laporan diperbarui.');
                return;
              }
              const db = await getKasFirestore();
              if (db) {
                await updateClassConfigWeb(db, classRoom, { reportBackground: bgId });
                onToast('Background laporan diperbarui.');
              }
            }}
            onToggleReportActive={async (shareId, active) => {
              const db = await getKasFirestore();
              if (db) {
                await toggleSharedReportActiveWeb(db, shareId, active);
                setReportIsActive(active);
                onToast(active ? 'Tautan diaktifkan.' : 'Tautan dinonaktifkan.');
              }
            }}
            onOpenPublicPreview={onOpenPublicReport}
            onToast={onToast}
          />
        )}

        {activePage === 'iuran' && (
          <MembersBillingPage
            periods={periods}
            activePeriod={activePeriod}
            members={members}
            payments={payments}
            isTreasurer={isTreasurer}
            onSelectPeriod={setSelectedPeriodId}
            onOpenNewBillSheet={() => setShowNewBillSheet(true)}
            onToggleSlotPayment={handleToggleSlotPayment}
            onOpenAddStudent={() => setStudentEditor({ open: true, member: null })}
            onOpenEditStudent={(m) => setStudentEditor({ open: true, member: m })}
            onDeleteStudent={handleDeleteStudent}
            onOpenReminder={() => setShowReminderSheet(true)}
          />
        )}

        {activePage === 'transaksi' && (
          <TransactionFormPage
            key={txInitialIncome ? 'in' : 'out'}
            initialIsIncome={txInitialIncome}
            periods={periods}
            activePeriodId={activePeriod?.id || ''}
            customCategories={classRoom.customCategories || []}
            recentLedger={ledger}
            isTreasurer={isTreasurer}
            busy={busy}
            onSaveTransaction={handleSaveCashflow}
            onAddCategory={async (cat) => {
              if (isDemo) {
                setClassRoom((prev) =>
                  prev
                    ? {
                        ...prev,
                        customCategories: Array.from(new Set([...(prev.customCategories || []), cat])),
                      }
                    : prev
                );
                onToast(`Kategori "${cat}" ditambahkan.`);
                return;
              }
              const db = await getKasFirestore();
              if (db) {
                await addCustomCategoryWeb(db, classRoom, cat);
                onToast(`Kategori "${cat}" ditambahkan.`);
              }
            }}
          />
        )}

        {activePage === 'backup' && (
          <BackupExportPage
            classRoom={classRoom}
            periods={periods}
            members={members}
            payments={payments}
            incomes={incomes}
            expenses={expenses}
            ledger={ledger}
            totalIncome={totals.totalIncome}
            totalExpense={totals.totalExpense}
            netBalance={totals.netBalance}
            isTreasurer={isTreasurer}
            busy={busy}
            onRestoreBackup={async (snapshot: KasBackupSnapshot) => {
              setBusy(true);
              try {
                if (isDemo) {
                  setPeriods(snapshot.periods);
                  setMembers(snapshot.members);
                  setPayments(snapshot.payments);
                  setIncomes(snapshot.incomes);
                  setExpenses(snapshot.expenses);
                  onToast(`Data backup (${snapshot.members.length} siswa) dipulihkan.`);
                  return;
                }
                const db = await getKasFirestore();
                if (db) {
                  await restoreBackupWeb(db, classRoom, snapshot);
                  onToast(`Data backup (${snapshot.members.length} siswa) dipulihkan ke cloud.`);
                }
              } catch (err) {
                onToast(err instanceof Error ? err.message : 'Gagal memulihkan backup.', true);
              } finally {
                setBusy(false);
              }
            }}
            onUpdateQrisImage={async (base64) => {
              if (isDemo) {
                setClassRoom((prev) => (prev ? { ...prev, qrisImageBase64: base64 } : prev));
                return;
              }
              const db = await getKasFirestore();
              if (db) await updateClassConfigWeb(db, classRoom, { qrisImageBase64: base64 });
            }}
            onToast={onToast}
          />
        )}

        {activePage === 'tim' && (
          <TeamTreasurerPage
            classRoom={classRoom}
            currentUid={currentUid}
            userEmail={user?.email || ''}
            isDemo={isDemo}
            isOwner={isOwner}
            onOpenAddTreasurer={() => setShowAddTreasurerSheet(true)}
            onRemoveCoTreasurer={async (uid) => {
              if (isDemo) {
                setClassRoom((prev) =>
                  prev
                    ? {
                        ...prev,
                        coTreasurerUids: (prev.coTreasurerUids || []).filter((u) => u !== uid),
                        coTreasurerProfiles: (prev.coTreasurerProfiles || []).filter(
                          (p) => p.uid !== uid
                        ),
                      }
                    : prev
                );
                onToast('Bendahara pendamping dihapus.');
                return;
              }
              const db = await getKasFirestore();
              if (db) {
                await removeCoTreasurerWeb(db, classRoom, uid);
                onToast('Bendahara pendamping dihapus.');
              }
            }}
            onOpenGoogleSignIn={onGoogleSignIn}
            onSignOut={onSignOut}
            onToast={onToast}
          />
        )}
      </div>

      {/* Mobile Bottom Frosted Navigation */}
      <nav className="no-print glass-bottom-nav fixed bottom-0 left-0 right-0 z-40 grid grid-cols-6 px-1 pt-1.5 lg:hidden">
        {navItems.map((item) => {
          const Icon = item.icon;
          const active = activePage === item.id;
          return (
            <button
              key={item.id}
              type="button"
              onClick={() => setActivePage(item.id)}
              className={`flex flex-col items-center justify-center gap-0.5 rounded-xl py-1.5 text-[10px] font-bold transition ${
                active ? 'text-emerald-700' : 'text-slate-500'
              }`}
            >
              <span
                className={`flex h-7 w-10 items-center justify-center rounded-full ${
                  active ? 'bg-emerald-100 text-emerald-700' : ''
                }`}
              >
                <Icon className="h-4 w-4" />
              </span>
              <span className="truncate">{item.label}</span>
            </button>
          );
        })}
      </nav>

      {/* Frosted Bottom Sheets */}
      <ClassSelectorSheet
        open={showClassSelector}
        onClose={() => setShowClassSelector(false)}
        classes={classes}
        activeClassId={classRoom.id}
        currentUid={currentUid}
        isDemo={isDemo}
        onSelectClass={(id) => setSelectedClassId(id)}
        onOpenCreateClass={() => {
          if (isDemo) {
            onToast('Masuk dengan Google terlebih dahulu untuk membuat kelas online.');
            onGoogleSignIn();
          } else {
            setCreateJoinMode('create');
          }
        }}
        onOpenJoinClass={() => {
          if (isDemo) {
            onToast('Masuk dengan Google terlebih dahulu untuk gabung kelas online.');
            onGoogleSignIn();
          } else {
            setCreateJoinMode('join');
          }
        }}
      />

      <NewBillSheet
        open={showNewBillSheet}
        onClose={() => setShowNewBillSheet(false)}
        defaultFee={classRoom.defaultFee}
        busy={busy}
        onSubmit={handleCreateBill}
      />

      <AddTreasurerSheet
        open={showAddTreasurerSheet}
        onClose={() => setShowAddTreasurerSheet(false)}
        busy={busy}
        onSubmit={async (emailOrUid) => {
          setBusy(true);
          try {
            if (isDemo) {
              const fakeUid = `demo_${Date.now()}`;
              setClassRoom((prev) =>
                prev
                  ? {
                      ...prev,
                      coTreasurerUids: [...(prev.coTreasurerUids || []), fakeUid],
                      coTreasurerProfiles: [
                        ...(prev.coTreasurerProfiles || []),
                        {
                          uid: fakeUid,
                          name: emailOrUid.includes('@') ? emailOrUid.split('@')[0] : 'Bendahara Baru',
                          email: emailOrUid.includes('@') ? emailOrUid : undefined,
                        },
                      ],
                    }
                  : prev
              );
              setShowAddTreasurerSheet(false);
              onToast('Bendahara pendamping ditambahkan.');
              return;
            }
            const db = await getKasFirestore();
            if (db) {
              const prof = await addCoTreasurerWeb(db, classRoom, emailOrUid);
              setShowAddTreasurerSheet(false);
              onToast(`${prof.name} ditambahkan ke Tim Bendahara!`);
            }
          } catch (err) {
            onToast(err instanceof Error ? err.message : 'Gagal menambah bendahara.', true);
          } finally {
            setBusy(false);
          }
        }}
      />

      {studentEditor.open && (
        <StudentEditorModal
          open={studentEditor.open}
          existingMember={studentEditor.member}
          onClose={() => setStudentEditor({ open: false, member: null })}
          busy={busy}
          onSave={handleSaveStudent}
        />
      )}

      <ReminderSheetModal
        open={showReminderSheet}
        onClose={() => setShowReminderSheet(false)}
        className={classRoom.name}
        periodTitle={activePeriod?.title || 'Iuran Kas'}
        amountDue={activePeriod?.targetAmount || classRoom.defaultFee}
        unpaidMembers={unpaidMembersForActivePeriod}
        initialSubject={reminderDraft.subject}
        initialMessage={reminderDraft.body}
        busy={busy}
        onSendAppAndWebNotification={async (title, message, alsoOpenEmail) => {
          setBusy(true);
          try {
            if (isDemo) {
              setReminders((prev) => [
                {
                  id: createFirestoreDocId('rem'),
                  title,
                  message,
                  periodId: activePeriod?.id,
                  periodTitle: activePeriod?.title || 'Iuran Kas',
                  reportUrl: reminderReportUrl,
                  recipientMemberIds: unpaidMembersForActivePeriod.map((m) => m.id),
                  recipientCount: unpaidMembersForActivePeriod.length,
                  channel: alsoOpenEmail ? 'APP_AND_EMAIL' : 'APP',
                  sentByUid: currentUid,
                  sentByName: user?.displayName || classRoom.treasurerName,
                },
                ...prev,
              ]);
              setShowReminderSheet(false);
              onToast('Pengingat Demo dikirim ke notifikasi aplikasi & laporan web!');
              return;
            }
            const db = await getKasFirestore();
            if (!db) return;
            await sendBillReminderWeb(db, classRoom, {
              title,
              message,
              periodId: activePeriod?.id,
              periodTitle: activePeriod?.title || 'Iuran Kas',
              reportUrl: reminderReportUrl,
              recipientMemberIds: unpaidMembersForActivePeriod.map((m) => m.id),
              channel: alsoOpenEmail ? 'APP_AND_EMAIL' : 'APP',
              sentByUid: currentUid,
              sentByName: user?.displayName || classRoom.treasurerName,
              shareIdHint: latestShareId || undefined,
            });
            setShowReminderSheet(false);
            onToast(
              `Pengingat dikirim ke ${unpaidMembersForActivePeriod.length} siswa melalui aplikasi KasKU & web!`
            );
          } catch (err) {
            onToast(err instanceof Error ? err.message : 'Gagal mengirim pengingat.', true);
          } finally {
            setBusy(false);
          }
        }}
        onOpenEmailClient={(subject, body, emails) => {
          if (emails.length === 0) {
            onToast('Belum ada email siswa tersimpan.', true);
            return;
          }
          const bcc = emails.map(encodeURIComponent).join(',');
          const mailtoUrl = `mailto:?bcc=${bcc}&subject=${encodeURIComponent(subject)}&body=${encodeURIComponent(body)}`;
          window.open(mailtoUrl, '_self');
          onToast(`Membuka aplikasi email untuk ${emails.length} siswa.`);
        }}
        onCopyEmailMessage={async (subject, body) => {
          await navigator.clipboard.writeText(`${subject}\n\n${body}`).catch(() => undefined);
          onToast('Teks pengingat berhasil disalin.');
        }}
      />

      <CreateJoinClassSheet
        mode={createJoinMode || 'create'}
        open={createJoinMode !== null}
        onClose={() => setCreateJoinMode(null)}
        defaultTreasurerName={user?.displayName || 'Bendahara'}
        busy={busy}
        onCreateClass={async (data) => {
          setBusy(true);
          try {
            const db = await getKasFirestore();
            if (!db || !user?.uid) return;
            const created = await createClassRoomWeb(db, user.uid, data);
            setSelectedClassId(created.id);
            setCreateJoinMode(null);
            onToast(`Kelas "${created.name}" berhasil dibuat!`);
          } catch (err) {
            onToast(err instanceof Error ? err.message : 'Gagal membuat kelas.', true);
          } finally {
            setBusy(false);
          }
        }}
        onJoinClass={async (code) => {
          setBusy(true);
          try {
            const db = await getKasFirestore();
            if (!db || !user?.uid) return;
            const cid = await joinClassByCodeWeb(db, user.uid, code);
            setSelectedClassId(cid);
            setCreateJoinMode(null);
            onToast(`Berhasil bergabung ke kelas ${code}.`);
          } catch (err) {
            onToast(err instanceof Error ? err.message : 'Gagal bergabung.', true);
          } finally {
            setBusy(false);
          }
        }}
      />
    </div>
  );
}
