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
import { doc, onSnapshot, serverTimestamp, setDoc } from 'firebase/firestore';
import { buildDemoSharedReport } from '../lib/demoData';
import { getKasFirestore } from '../lib/firebase';
import {
  compressImageFileToBase64,
  createFirestoreDocId,
  downloadBase64Image,
  formatRupiah,
  formatTimestampLabel,
  safeImageDataUrl,
} from '../lib/formatters';
import {
  THEME_PALETTES,
  type SharedReportDocument,
  type SharedReportMemberSummary,
  type ThemeId,
} from '../types/kasku';

interface PublicReportPageProps {
  shareId: string;
  themeId: ThemeId;
  onGoHome: () => void;
  onToast: (msg: string, isError?: boolean) => void;
}

interface PendingCache {
  memberIds: string[];
  memberNames: string[];
}

function loadPendingCache(key: string): PendingCache {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return { memberIds: [], memberNames: [] };
    const parsed = JSON.parse(raw) as Partial<PendingCache>;
    return {
      memberIds: Array.isArray(parsed.memberIds) ? parsed.memberIds : [],
      memberNames: Array.isArray(parsed.memberNames) ? parsed.memberNames : [],
    };
  } catch {
    return { memberIds: [], memberNames: [] };
  }
}

function savePendingCache(key: string, cache: PendingCache): void {
  try {
    localStorage.setItem(key, JSON.stringify(cache));
  } catch {
    // Ignore storage quota errors
  }
}

export function PublicReportPage({
  shareId,
  themeId,
  onGoHome,
  onToast,
}: PublicReportPageProps) {
  const palette = THEME_PALETTES[themeId];
  const isDemo = shareId.toLowerCase() === 'demo';
  const cacheKey = `kasku_pending_report_${shareId}`;
  const qrisSectionRef = useRef<HTMLDivElement | null>(null);

  const [loading, setLoading] = useState(true);
  const [report, setReport] = useState<SharedReportDocument | null>(null);
  const [unavailableReason, setUnavailableReason] = useState<string | null>(null);
  const [pendingCache, setPendingCache] = useState<PendingCache>(() => loadPendingCache(cacheKey));

  // Filters
  const [memberSearch, setMemberSearch] = useState('');
  const [memberFilter, setMemberFilter] = useState<'ALL' | 'PAID' | 'PENDING' | 'UNPAID'>('ALL');
  const [txFilter, setTxFilter] = useState<'ALL' | 'INCOME' | 'EXPENSE'>('ALL');

  // Confirmation form
  const [useManualName, setUseManualName] = useState(false);
  const [selectedMemberId, setSelectedMemberId] = useState('');
  const [manualName, setManualName] = useState('');
  const [amountText, setAmountText] = useState('10000');
  const [noteText, setNoteText] = useState('');
  const [proofBase64, setProofBase64] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [submittedConfirmation, setSubmittedConfirmation] = useState<{
    memberName: string;
    amount: number;
  } | null>(null);

  useEffect(() => {
    setPendingCache(loadPendingCache(cacheKey));
  }, [cacheKey]);

  useEffect(() => {
    let cancelled = false;
    let unsub: (() => void) | null = null;
    let initializedDefaults = false;

    async function subscribeReport() {
      setLoading(true);
      setUnavailableReason(null);
      setSubmittedConfirmation(null);

      if (isDemo) {
        const demo = buildDemoSharedReport();
        if (!cancelled) {
          setReport(demo);
          setAmountText(String(demo.defaultFee || 10000));
          const firstUnpaid = demo.membersSummary.find((m) => m.status !== 'PAID') ?? demo.membersSummary[0];
          if (firstUnpaid) setSelectedMemberId(firstUnpaid.memberId);
          setLoading(false);
        }
        return;
      }

      if (!/^[a-zA-Z0-9_-]{16,64}$/.test(shareId)) {
        if (!cancelled) {
          setReport(null);
          setUnavailableReason('Format tautan laporan publik tidak valid.');
          setLoading(false);
        }
        return;
      }

      try {
        const db = await getKasFirestore();
        if (!db) {
          if (!cancelled) {
            setUnavailableReason('Koneksi Firebase belum terkonfigurasi di host ini.');
            setLoading(false);
          }
          return;
        }

        unsub = onSnapshot(
          doc(db, 'shared_reports', shareId),
          (snap) => {
            if (cancelled) return;
            if (!snap.exists()) {
              setReport(null);
              setUnavailableReason('Tautan laporan tidak ditemukan atau sudah ditutup oleh bendahara.');
              setLoading(false);
              return;
            }
            const data = snap.data() as SharedReportDocument;
            if (!data.isActive) {
              setReport(null);
              setUnavailableReason('Tautan laporan saat ini dinonaktifkan oleh bendahara.');
              setLoading(false);
              return;
            }
            setReport(data);
            setUnavailableReason(null);

            // Prune locally cached pending entries once the server marks them PAID
            const serverPaidIds = new Set(
              (data.membersSummary || [])
                .filter((m) => m.status === 'PAID')
                .map((m) => m.memberId)
            );
            const serverPaidNames = new Set(
              (data.membersSummary || [])
                .filter((m) => m.status === 'PAID')
                .map((m) => m.memberName.trim().toLowerCase())
            );
            setPendingCache((prev) => {
              const next: PendingCache = {
                memberIds: prev.memberIds.filter((id) => !serverPaidIds.has(id)),
                memberNames: prev.memberNames.filter((n) => !serverPaidNames.has(n)),
              };
              if (
                next.memberIds.length !== prev.memberIds.length ||
                next.memberNames.length !== prev.memberNames.length
              ) {
                savePendingCache(cacheKey, next);
              }
              return next;
            });

            if (!initializedDefaults) {
              initializedDefaults = true;
              setAmountText(String(data.defaultFee || 10000));
              const members = Array.isArray(data.membersSummary) ? data.membersSummary : [];
              if (members.length === 0) {
                setUseManualName(true);
              } else {
                const firstUnpaid = members.find((m) => m.status !== 'PAID') ?? members[0];
                setSelectedMemberId(firstUnpaid.memberId);
              }
            }
            setLoading(false);
          },
          () => {
            if (!cancelled) {
              setReport(null);
              setUnavailableReason('Tautan laporan tidak tersedia atau sudah ditutup oleh bendahara.');
              setLoading(false);
            }
          }
        );
      } catch {
        if (!cancelled) {
          setReport(null);
          setUnavailableReason('Tautan laporan tidak tersedia atau sudah ditutup oleh bendahara.');
          setLoading(false);
        }
      }
    }

    subscribeReport();
    return () => {
      cancelled = true;
      unsub?.();
    };
  }, [shareId, isDemo, cacheKey]);

  const membersList = useMemo(() => {
    const raw = report?.membersSummary ?? [];
    return raw.map((m) => {
      if (m.status === 'PAID') return m;
      const isLocallyPending =
        pendingCache.memberIds.includes(m.memberId) ||
        pendingCache.memberNames.includes(m.memberName.trim().toLowerCase());
      if (isLocallyPending && m.status !== 'PENDING_VERIFICATION') {
        return { ...m, status: 'PENDING_VERIFICATION' };
      }
      return m;
    });
  }, [report, pendingCache]);

  const transactionsList = useMemo(() => report?.transactionsSummary ?? [], [report]);

  const filteredMembers = useMemo(() => {
    const q = memberSearch.trim().toLowerCase();
    return membersList.filter((m) => {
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
  }, [membersList, memberSearch, memberFilter]);

  const filteredTransactions = useMemo(() => {
    return transactionsList.filter((tx) => {
      if (txFilter === 'INCOME') return tx.type !== 'EXPENSE';
      if (txFilter === 'EXPENSE') return tx.type === 'EXPENSE';
      return true;
    });
  }, [transactionsList, txFilter]);

  const selectedMemberObj: SharedReportMemberSummary | undefined = useMemo(
    () => membersList.find((m) => m.memberId === selectedMemberId),
    [membersList, selectedMemberId]
  );

  const qrisDataUrl = safeImageDataUrl(report?.qrisImageBase64);
  const proofPreviewUrl = safeImageDataUrl(proofBase64);

  const markMemberLocallyPending = (memberId: string | undefined, studentName: string) => {
    const normName = studentName.trim().toLowerCase();
    setPendingCache((prev) => {
      const next: PendingCache = {
        memberIds: memberId
          ? Array.from(new Set([...prev.memberIds, memberId]))
          : prev.memberIds,
        memberNames: normName
          ? Array.from(new Set([...prev.memberNames, normName]))
          : prev.memberNames,
      };
      savePendingCache(cacheKey, next);
      return next;
    });
  };

  const handleSelectMemberChange = (memberId: string) => {
    setSelectedMemberId(memberId);
    const found = membersList.find((m) => m.memberId === memberId);
    if (found) {
      const due = Math.max(0, (found.targetAmount || 0) - (found.paidAmount || 0));
      const suggested = due > 0 ? due : (report?.defaultFee || 10000);
      setAmountText(String(suggested));
    }
  };

  const handleProofFileChange = async (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const compressed = await compressImageFileToBase64(file);
      setProofBase64(compressed);
      onToast('Foto bukti transfer siap dikirim.');
    } catch (err) {
      onToast(err instanceof Error ? err.message : 'Gagal memproses gambar.', true);
    }
  };

  const handleSubmitConfirmation = async (e: FormEvent) => {
    e.preventDefault();
    if (!report) return;

    const studentName = useManualName
      ? manualName.trim()
      : (selectedMemberObj?.memberName || '').trim();
    if (studentName.length < 2 || studentName.length > 60) {
      onToast('Nama siswa harus 2–60 karakter.', true);
      return;
    }

    const parsedAmount = Math.round(Number(amountText));
    if (!Number.isFinite(parsedAmount) || parsedAmount < 1 || parsedAmount > 100000000) {
      onToast('Masukkan nominal pembayaran yang valid.', true);
      return;
    }

    const matchedMemberId = !useManualName
      ? selectedMemberObj?.memberId
      : membersList.find(
          (m) => m.memberName.trim().toLowerCase() === studentName.toLowerCase()
        )?.memberId;

    setSubmitting(true);
    try {
      if (isDemo) {
        markMemberLocallyPending(matchedMemberId, studentName);
        setSubmittedConfirmation({ memberName: studentName, amount: parsedAmount });
        setNoteText('');
        setProofBase64('');
        onToast('Simulasi demo: Status berubah menjadi Menunggu Verifikasi!');
        return;
      }

      const db = await getKasFirestore();
      if (!db) {
        onToast('Koneksi database belum tersedia.', true);
        return;
      }

      const confirmationId = createFirestoreDocId('conf');
      const payload: Record<string, unknown> = {
        shareId: report.shareId,
        classId: report.classId,
        treasurerUid: report.treasurerUid,
        ...(Array.isArray(report.coTreasurerUids) && report.coTreasurerUids.length > 0
          ? { coTreasurerUids: report.coTreasurerUids }
          : {}),
        memberName: studentName.slice(0, 60),
        amount: parsedAmount,
        status: 'pending',
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      };

      if (matchedMemberId && /^[a-zA-Z0-9_-]{1,128}$/.test(matchedMemberId)) {
        payload.memberId = matchedMemberId;
      }
      if (!useManualName && selectedMemberObj?.periodId && /^[a-zA-Z0-9_-]{1,128}$/.test(selectedMemberObj.periodId)) {
        payload.periodId = selectedMemberObj.periodId;
      }
      if (!useManualName && selectedMemberObj?.periodTitle) {
        payload.periodTitle = selectedMemberObj.periodTitle.slice(0, 80);
      } else if (report.periodTitle) {
        payload.periodTitle = report.periodTitle.slice(0, 80);
      }

      const cleanNote = noteText.trim().slice(0, 200);
      if (cleanNote.length > 0) {
        payload.note = cleanNote;
      }

      if (proofBase64.length >= 10 && proofBase64.length <= 350000) {
        payload.proofImageBase64 = proofBase64;
      }

      await setDoc(doc(db, 'payment_confirmations', confirmationId), payload);
      markMemberLocallyPending(matchedMemberId, studentName);
      setSubmittedConfirmation({ memberName: studentName, amount: parsedAmount });
      setNoteText('');
      setProofBase64('');
      onToast('Konfirmasi pembayaran terkirim! Status diperbarui ke Menunggu Verifikasi.');
    } catch (err) {
      console.error('Submit confirmation failed', err);
      onToast('Gagal mengirim konfirmasi. Pastikan link masih aktif.', true);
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

  if (!report || unavailableReason) {
    return (
      <div className="mx-auto max-w-lg px-4 py-12 sm:px-6">
        <div className="glass-card rounded-3xl p-7 text-center">
          <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl border border-amber-200/80 bg-amber-100/75 text-amber-700 backdrop-blur-md">
            <Lock className="h-7 w-7" />
          </div>
          <h1 className="mt-4 text-xl font-extrabold text-slate-900">
            Tautan Laporan Tidak Tersedia
          </h1>
          <p className="mt-2 text-sm leading-relaxed text-slate-600">
            {unavailableReason || 'Tautan laporan tidak ditemukan atau sudah ditutup oleh bendahara.'}
          </p>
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

  const paidCount = membersList.filter((m) => m.status === 'PAID').length;
  const pendingCount = membersList.filter((m) => m.status === 'PENDING_VERIFICATION').length;
  const unpaidCount = membersList.filter((m) => m.status === 'UNPAID').length;

  return (
    <div className="mx-auto max-w-4xl space-y-6 px-4 py-6 sm:px-6">
      {/* Header Banner */}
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
                {isDemo ? 'Pratinjau Demo Laporan Publik' : 'Laporan Keuangan Resmi'}
              </span>
              <span className="glass-hero-tile rounded-full px-2.5 py-0.5 font-mono text-xs font-bold">
                {report.classCode}
              </span>
            </div>
            <h1 className="text-2xl font-extrabold tracking-tight sm:text-3xl">{report.className}</h1>
            <p className="text-sm text-white/90">
              Periode: <span className="font-semibold">{report.periodTitle}</span> • Bendahara:{' '}
              <span className="font-semibold">{report.treasurerName}</span>
            </p>
            <p className="text-xs text-white/80">
              Terakhir diperbarui: {formatTimestampLabel(report.updatedAt)}
            </p>
          </div>

          <div className="no-print flex flex-wrap gap-2">
            {qrisDataUrl && (
              <button
                type="button"
                onClick={() => qrisSectionRef.current?.scrollIntoView({ behavior: 'smooth' })}
                className="inline-flex h-11 items-center gap-2 rounded-xl border border-amber-200/60 bg-amber-400 px-4 text-xs font-extrabold text-slate-950 shadow-sm transition hover:bg-amber-300"
              >
                <QrCode className="h-4 w-4" />
                Bayar Kas via QRIS
              </button>
            )}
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

      {/* Active Treasurer Reminder Banner */}
      {report.activeReminder && (
        <section className="no-print glass-card flex flex-wrap items-start justify-between gap-3 rounded-3xl border border-amber-300/70 bg-amber-50/85 p-4 sm:p-5">
          <div className="flex items-start gap-3">
            <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-2xl bg-amber-200/80 text-amber-900">
              <BellRing className="h-5 w-5" />
            </span>
            <div className="space-y-1">
              <div className="flex flex-wrap items-center gap-2">
                <span className="rounded-full bg-amber-200/90 px-2.5 py-0.5 text-[11px] font-bold text-amber-950">
                  Pengingat Bendahara
                </span>
                <span className="text-[11px] font-semibold text-amber-800">
                  {report.activeReminder.createdAtLabel}
                </span>
              </div>
              <h2 className="text-sm font-extrabold text-slate-900">{report.activeReminder.title}</h2>
              <p className="whitespace-pre-line text-xs leading-relaxed text-slate-700">
                {report.activeReminder.message}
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
            {formatRupiah(report.totalIncome)}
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
            {formatRupiah(report.totalExpense)}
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
            {formatRupiah(report.netBalance)}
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
              Nominal iuran default: <span className="font-money font-bold text-slate-900">{formatRupiah(report.defaultFee)}</span>
            </p>
          </div>
        </div>

        <div className="mt-5 grid gap-6 md:grid-cols-2">
          {/* QRIS Card */}
          <div className="glass-card-subtle flex flex-col items-center justify-center rounded-2xl p-5 text-center">
            <p className="text-xs font-semibold uppercase tracking-wider text-slate-600">
              Penerima / Merchant QRIS
            </p>
            <p className="mt-0.5 text-sm font-bold text-slate-900">{report.merchantName}</p>

            {qrisDataUrl ? (
              <>
                <div className="mt-4 rounded-2xl border border-white/90 bg-white/90 p-3 shadow-sm backdrop-blur-md">
                  <img
                    src={qrisDataUrl}
                    alt={`QRIS ${report.merchantName}`}
                    className="h-56 w-56 object-contain"
                  />
                </div>
                <button
                  type="button"
                  onClick={() => {
                    const ok = downloadBase64Image(
                      report.qrisImageBase64 || '',
                      `QRIS-${report.classCode || 'KasKU'}.jpg`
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
                Bendahara belum mengunggah gambar kode QRIS untuk laporan ini.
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
              <form onSubmit={handleSubmitConfirmation} className="space-y-3.5">
                <div className="flex items-center justify-between">
                  <h3 className="text-sm font-bold text-slate-900">Konfirmasi Sudah Bayar</h3>
                  {membersList.length > 0 && (
                    <button
                      type="button"
                      onClick={() => setUseManualName((prev) => !prev)}
                      className={`text-xs font-semibold ${palette.accentText} hover:underline`}
                    >
                      {useManualName ? 'Pilih dari daftar siswa' : 'Ketik nama manual'}
                    </button>
                  )}
                </div>

                {!useManualName && membersList.length > 0 ? (
                  <div>
                    <label htmlFor="conf-member-select" className="block text-xs font-semibold text-slate-700">
                      Nama Siswa
                    </label>
                    <select
                      id="conf-member-select"
                      value={selectedMemberId}
                      onChange={(e) => handleSelectMemberChange(e.target.value)}
                      className="glass-input mt-1 w-full rounded-xl px-3 py-2.5 text-sm font-medium text-slate-900"
                      required
                    >
                      {membersList.map((m) => (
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
                ) : (
                  <div>
                    <label htmlFor="conf-manual-name" className="block text-xs font-semibold text-slate-700">
                      Nama Siswa
                    </label>
                    <input
                      id="conf-manual-name"
                      type="text"
                      maxLength={60}
                      value={manualName}
                      onChange={(e) => setManualName(e.target.value)}
                      placeholder="Masukkan nama lengkap siswa"
                      className="glass-input mt-1 w-full rounded-xl px-3 py-2.5 text-sm text-slate-900"
                      required
                    />
                  </div>
                )}

                <div>
                  <label htmlFor="conf-amount" className="block text-xs font-semibold text-slate-700">
                    Nominal yang Dibayar (Rp)
                  </label>
                  <input
                    id="conf-amount"
                    type="number"
                    min={1}
                    max={100000000}
                    value={amountText}
                    onChange={(e) => setAmountText(e.target.value)}
                    className="glass-input font-money mt-1 w-full rounded-xl px-3 py-2.5 text-sm font-bold text-slate-900"
                    required
                  />
                </div>

                <div>
                  <label htmlFor="conf-note" className="block text-xs font-semibold text-slate-700">
                    Catatan (Opsional)
                  </label>
                  <input
                    id="conf-note"
                    type="text"
                    maxLength={200}
                    value={noteText}
                    onChange={(e) => setNoteText(e.target.value)}
                    placeholder="Misal: Transfer QRIS via GoPay / BCA Mobile"
                    className="glass-input mt-1 w-full rounded-xl px-3 py-2.5 text-sm text-slate-900"
                  />
                </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-700">
                    Upload Bukti Transfer (Opsional)
                  </label>
                  <label className="mt-1 flex cursor-pointer items-center justify-center gap-2 rounded-xl border border-dashed border-slate-300/90 bg-white/55 px-4 py-3 text-xs font-semibold text-slate-700 backdrop-blur-sm transition hover:bg-white/80">
                    <Upload className="h-4 w-4" />
                    <span>{proofPreviewUrl ? 'Ganti Gambar Bukti Transfer' : 'Pilih Screenshot Bukti Transfer'}</span>
                    <input
                      type="file"
                      accept="image/*"
                      onChange={handleProofFileChange}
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
              Status Pembayaran Anggota ({membersList.length})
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
          {filteredMembers.length === 0 ? (
            <p className="py-8 text-center text-sm text-slate-500">
              Tidak ada data anggota yang cocok dengan filter ini.
            </p>
          ) : (
            filteredMembers.map((member) => {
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
                      {typeof member.arrearsAmount === 'number' && member.arrearsAmount > 0
                        ? ` • Tunggakan total ${formatRupiah(member.arrearsAmount)}`
                        : ''}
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

      {/* Optional Cross-Period / Weekly Matrix Report Card */}
      {report.weeklyMatrixSummary?.weeks?.length && report.weeklyMatrixSummary?.rows?.length ? (
        <section className="print-card glass-card rounded-3xl p-5 sm:p-6">
          <h2 className="text-lg font-extrabold text-slate-900">Matriks Pembayaran Lintas Periode</h2>
          <p className="text-xs text-slate-600">Status iuran setiap anggota per minggu atau periode.</p>

          <div className="mt-4 overflow-x-auto rounded-2xl border border-white/70 bg-white/40 p-2 backdrop-blur-sm">
            <table className="w-full min-w-[520px] border-collapse text-left text-xs">
              <thead>
                <tr className="border-b border-slate-200/70 text-slate-600">
                  <th className="px-2 py-2.5 pr-3 font-bold">Nama</th>
                  {report.weeklyMatrixSummary.weeks.map((wk) => (
                    <th key={wk.key} className="px-2 py-2.5 text-center font-bold">
                      {wk.label}
                    </th>
                  ))}
                  <th className="px-2 py-2.5 pl-3 text-right font-bold">Tunggakan</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-200/50">
                {report.weeklyMatrixSummary.rows.map((row) => (
                  <tr key={row.memberId} className="transition hover:bg-white/45">
                    <td className="px-2 py-2.5 pr-3 font-semibold text-slate-900">{row.name}</td>
                    {row.statuses.map((st, idx) => (
                      <td key={`${row.memberId}_${idx}`} className="px-2 py-2.5 text-center">
                        {st === 'paid' ? (
                          <span className="inline-block rounded-md border border-emerald-200/80 bg-emerald-100/80 px-2 py-0.5 font-bold text-emerald-800">
                            Lunas
                          </span>
                        ) : st === 'pending' ? (
                          <span className="inline-block rounded-md border border-amber-200/80 bg-amber-100/80 px-2 py-0.5 font-bold text-amber-800">
                            Proses
                          </span>
                        ) : st === 'not_applicable' ? (
                          <span className="text-slate-400">—</span>
                        ) : (
                          <span className="inline-block rounded-md border border-rose-200/80 bg-rose-100/80 px-2 py-0.5 font-bold text-rose-700">
                            Belum
                          </span>
                        )}
                      </td>
                    ))}
                    <td className="font-money px-2 py-2.5 pl-3 text-right font-bold text-slate-800">
                      {formatRupiah(row.arrearsAmount)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      ) : null}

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
