import {
  arrayRemove,
  arrayUnion,
  collection,
  deleteField,
  doc,
  getDoc,
  getDocs,
  query,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
  writeBatch,
  type Firestore,
} from 'firebase/firestore';
import { sha256Hex } from './firebase';
import { createFirestoreDocId, formatRupiah, normalizeClassCode } from './formatters';
import type {
  ActiveReportReminder,
  CoTreasurerProfile,
  KasBackupSnapshot,
  LiveClassRoom,
  LiveMember,
  LivePayment,
  LivePaymentConfirmation,
  LivePeriod,
  LiveQrisSubmission,
  PeriodScheme,
  SharedReportDocument,
} from '../types/kasku';

const SHORT_MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'Mei', 'Jun', 'Jul', 'Agu', 'Sep', 'Okt', 'Nov', 'Des'];

function todayShortLabel(): string {
  return new Intl.DateTimeFormat('id-ID', { day: '2-digit', month: 'short', year: 'numeric' }).format(new Date());
}

export function isValidEmail(raw: string): boolean {
  const clean = raw.trim();
  if (!clean) return true;
  return clean.length <= 160 && /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(clean);
}

export function buildMonthRange(
  scheme: PeriodScheme,
  startMonth?: number,
  startYear?: number,
  endMonth?: number,
  endYear?: number
): { monthKeys: string[]; monthLabels: string[] } {
  if (scheme !== 'BULANAN' || !startMonth || !startYear || !endMonth || !endYear) {
    return { monthKeys: [], monthLabels: [] };
  }
  const keys: string[] = [];
  const labels: string[] = [];
  let y = startYear;
  let m = startMonth;
  let guard = 0;
  while ((y < endYear || (y === endYear && m <= endMonth)) && guard < 24) {
    keys.push(`${y}-${String(m).padStart(2, '0')}`);
    labels.push(SHORT_MONTHS[(m - 1) % 12] || `B${m}`);
    m += 1;
    if (m > 12) {
      m = 1;
      y += 1;
    }
    guard += 1;
  }
  return { monthKeys: keys, monthLabels: labels };
}

function generateClassCode(name: string): string {
  const letters = name.toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 4).padEnd(3, 'K');
  const suffix = Math.random().toString(36).toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 4).padEnd(4, '9');
  return `${letters}${suffix}`;
}

export async function createClassRoomWeb(
  db: Firestore,
  uid: string,
  params: {
    className: string;
    treasurerName: string;
    merchantName: string;
    defaultFee: number;
    rawMemberNames: string;
    qrisImageBase64?: string | null;
  }
): Promise<LiveClassRoom> {
  const classId = createFirestoreDocId('cls');
  const classCode = generateClassCode(params.className);
  const cleanName = params.className.trim();
  const cleanTreasurer = params.treasurerName.trim() || 'Bendahara';
  const cleanMerchant = params.merchantName.trim() || `QRIS ${cleanName}`;

  const memberNames = params.rawMemberNames
    .split(/[\n,]+/)
    .map((s) => s.trim())
    .filter((s) => s.length >= 2)
    .slice(0, 60);

  const memberUids = [uid];
  const customCategories = ['Perlengkapan Kelas', 'Acara & Transport', 'Akademik', 'Donasi / Hibah', 'Lainnya'];
  const classRoom: LiveClassRoom = {
    id: classId,
    name: cleanName,
    classCode,
    treasurerUid: uid,
    treasurerName: cleanTreasurer,
    coTreasurerUids: [],
    coTreasurerProfiles: [],
    merchantName: cleanMerchant,
    qrisImageBase64: params.qrisImageBase64 || null,
    monitorEnabled: true,
    defaultFee: params.defaultFee,
    reportBackground: 'DEFAULT_MINT',
    customCategories,
    memberUids,
  };

  const batch = writeBatch(db);
  const classRef = doc(db, 'classes', classId);
  const classPayload: Record<string, unknown> = {
    name: cleanName,
    classCode,
    treasurerUid: uid,
    treasurerName: cleanTreasurer,
    coTreasurerUids: [],
    coTreasurers: [],
    merchantName: cleanMerchant,
    monitorEnabled: true,
    defaultFee: params.defaultFee,
    reportBackground: 'DEFAULT_MINT',
    customCategories,
    memberUids,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
  if (params.qrisImageBase64 && params.qrisImageBase64.length <= 350000) {
    classPayload.qrisImageBase64 = params.qrisImageBase64;
  }
  batch.set(classRef, classPayload);

  batch.set(doc(db, 'classCodes', classCode), {
    classId,
    className: cleanName,
    treasurerUid: uid,
    createdAt: serverTimestamp(),
  });

  const now = new Date();
  const startMonth = now.getMonth() + 1;
  const startYear = now.getFullYear();
  const endD = new Date(startYear, now.getMonth() + 2, 1);
  const { monthKeys, monthLabels } = buildMonthRange(
    'BULANAN',
    startMonth,
    startYear,
    endD.getMonth() + 1,
    endD.getFullYear()
  );

  const periodId = createFirestoreDocId('per');
  batch.set(doc(classRef, 'periods', periodId), {
    title: 'Kas Bulanan Kelas',
    type: 'ROUTINE',
    scheme: 'BULANAN',
    startMonth,
    startYear,
    endMonth: endD.getMonth() + 1,
    endYear: endD.getFullYear(),
    monthKeys,
    monthLabels,
    targetAmount: params.defaultFee,
    dueDateLabel: 'Tiap tanggal 10',
    status: 'ACTIVE',
    treasurerUid: uid,
    memberUids,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });

  memberNames.forEach((name, idx) => {
    const mId = createFirestoreDocId('mem');
    batch.set(doc(classRef, 'members', mId), {
      name,
      studentNumber: String(idx + 1).padStart(2, '0'),
      gender: '',
      treasurerUid: uid,
      memberUids,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });

    if (monthKeys.length > 0) {
      monthKeys.forEach((mk, mIdx) => {
        const payId = `${periodId}__${mId}__${mk}`;
        batch.set(doc(classRef, 'payments', payId), {
          periodId,
          memberId: mId,
          memberName: name,
          monthKey: mk,
          monthLabel: monthLabels[mIdx] || mk,
          targetAmount: params.defaultFee,
          paidAmount: 0,
          status: 'UNPAID',
          method: 'NONE',
          paidAtLabel: '-',
          treasurerUid: uid,
          memberUids,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      });
    } else {
      const payId = `${periodId}__${mId}`;
      batch.set(doc(classRef, 'payments', payId), {
        periodId,
        memberId: mId,
        memberName: name,
        targetAmount: params.defaultFee,
        paidAmount: 0,
        status: 'UNPAID',
        method: 'NONE',
        paidAtLabel: '-',
        treasurerUid: uid,
        memberUids,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
    }
  });

  await batch.commit();
  return classRoom;
}

export async function joinClassByCodeWeb(
  db: Firestore,
  uid: string,
  rawCode: string
): Promise<string> {
  const code = normalizeClassCode(rawCode);
  const codeSnap = await getDoc(doc(db, 'classCodes', code));
  if (!codeSnap.exists()) {
    throw new Error(`Kode kelas "${code}" tidak ditemukan.`);
  }
  const classId = String(codeSnap.data()?.classId || '');
  const classRef = doc(db, 'classes', classId);
  await updateDoc(classRef, {
    memberUids: arrayUnion(uid),
    updatedAt: serverTimestamp(),
  });
  return classId;
}

export async function createBillPeriodWeb(
  db: Firestore,
  classRoom: LiveClassRoom,
  members: LiveMember[],
  params: {
    title: string;
    scheme: PeriodScheme;
    targetAmount: number;
    dueDateLabel: string;
    startMonth?: number;
    startYear?: number;
    endMonth?: number;
    endYear?: number;
  }
): Promise<string> {
  const periodId = createFirestoreDocId('per');
  const classRef = doc(db, 'classes', classRoom.id);
  const { monthKeys, monthLabels } = buildMonthRange(
    params.scheme,
    params.startMonth,
    params.startYear,
    params.endMonth,
    params.endYear
  );
  const type =
    params.scheme === 'SEKALI_BAYAR' || params.scheme === 'TABUNGAN' ? 'EVENT' : 'ROUTINE';

  const periodPayload: Record<string, unknown> = {
    title: params.title.trim(),
    type,
    scheme: params.scheme,
    targetAmount: params.targetAmount,
    dueDateLabel: params.dueDateLabel.trim() || '-',
    status: 'ACTIVE',
    treasurerUid: classRoom.treasurerUid,
    memberUids: classRoom.memberUids,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
  if (params.startMonth) periodPayload.startMonth = params.startMonth;
  if (params.startYear) periodPayload.startYear = params.startYear;
  if (params.endMonth) periodPayload.endMonth = params.endMonth;
  if (params.endYear) periodPayload.endYear = params.endYear;
  if (monthKeys.length > 0) periodPayload.monthKeys = monthKeys;
  if (monthLabels.length > 0) periodPayload.monthLabels = monthLabels;

  const batch = writeBatch(db);
  batch.set(doc(classRef, 'periods', periodId), periodPayload);

  members.forEach((m) => {
    if (monthKeys.length > 0) {
      monthKeys.forEach((mk, idx) => {
        const payId = `${periodId}__${m.id}__${mk}`;
        batch.set(doc(classRef, 'payments', payId), {
          periodId,
          memberId: m.id,
          memberName: m.name,
          monthKey: mk,
          monthLabel: monthLabels[idx] || mk,
          targetAmount: params.targetAmount,
          paidAmount: 0,
          status: 'UNPAID',
          method: 'NONE',
          paidAtLabel: '-',
          treasurerUid: classRoom.treasurerUid,
          memberUids: classRoom.memberUids,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      });
    } else {
      const payId = `${periodId}__${m.id}`;
      batch.set(doc(classRef, 'payments', payId), {
        periodId,
        memberId: m.id,
        memberName: m.name,
        targetAmount: params.targetAmount,
        paidAmount: 0,
        status: 'UNPAID',
        method: 'NONE',
        paidAtLabel: '-',
        treasurerUid: classRoom.treasurerUid,
        memberUids: classRoom.memberUids,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
    }
  });

  await batch.commit();
  return periodId;
}

/**
 * Updates active `shared_reports` snapshots for this class after treasurer actions so `/laporan/:shareId` stays synced.
 */
async function syncActiveSharedReportsMemberStatus(
  db: Firestore,
  classRoom: LiveClassRoom,
  params: {
    shareIdHint?: string | null;
    memberId?: string | null;
    memberName: string;
    periodId?: string | null;
    nextStatus: 'PAID' | 'UNPAID' | 'PENDING_VERIFICATION';
    paidAmount?: number;
    amountDelta?: number;
    newTransaction?: {
      id: string;
      title: string;
      subtitle: string;
      periodId?: string;
      periodTitle?: string;
      amount: number;
      dateLabel: string;
      type: string;
    };
  }
): Promise<void> {
  try {
    const snap = await getDocs(
      query(
        collection(db, 'shared_reports'),
        where('classId', '==', classRoom.id),
        where('treasurerUid', '==', classRoom.treasurerUid)
      )
    );
    const docsToSync = snap.docs.filter(
      (d) => d.id === params.shareIdHint || d.data()?.isActive === true
    );
    const norm = (v: unknown) => String(v || '').trim().toLowerCase();
    const targetName = norm(params.memberName);

    for (const reportDoc of docsToSync) {
      const data = reportDoc.data() || {};
      const membersSummary = Array.isArray(data.membersSummary) ? [...data.membersSummary] : [];
      let changed = false;

      const updatedSummary = membersSummary.map((entry: Record<string, any>) => {
        const entryId = String(entry.memberId || '').trim();
        const entryName = norm(entry.memberName || entry.name);
        const idMatches = Boolean(params.memberId && entryId && entryId === params.memberId);
        const nameMatches = Boolean(targetName && entryName && entryName === targetName);
        if (!idMatches && !nameMatches) return entry;

        changed = true;
        const targetAmt = Number(entry.targetAmount ?? entry.totalTarget ?? data.defaultFee ?? 0);
        const prevPaid = Number(entry.paidAmount ?? entry.totalPaid ?? 0);
        let nextPaid = prevPaid;
        if (typeof params.paidAmount === 'number') {
          nextPaid = params.paidAmount;
        } else if (typeof params.amountDelta === 'number') {
          nextPaid = Math.max(0, prevPaid + params.amountDelta);
        } else if (params.nextStatus === 'PAID') {
          nextPaid = Math.max(prevPaid, targetAmt);
        }

        const totalTarget = Number(entry.totalTarget ?? targetAmt);
        const nextTotalPaid =
          typeof params.amountDelta === 'number'
            ? Math.max(0, Number(entry.totalPaid ?? prevPaid) + params.amountDelta)
            : nextPaid;
        return {
          ...entry,
          status: params.nextStatus,
          paidAmount: nextPaid,
          ...(entry.totalPaid !== undefined ? { totalPaid: nextTotalPaid } : {}),
          ...(entry.arrearsAmount !== undefined
            ? { arrearsAmount: Math.max(0, totalTarget - nextTotalPaid) }
            : {}),
        };
      });

      const patch: Record<string, unknown> = {
        updatedAt: serverTimestamp(),
      };
      if (changed) {
        patch.membersSummary = updatedSummary;
      }
      if (params.amountDelta && params.amountDelta > 0) {
        const nextIncome = Math.max(0, Number(data.totalIncome || 0) + params.amountDelta);
        const totalExpense = Math.max(0, Number(data.totalExpense || 0));
        patch.totalIncome = nextIncome;
        patch.netBalance = nextIncome - totalExpense;
      }
      if (params.newTransaction) {
        const prevTxs = Array.isArray(data.transactionsSummary) ? data.transactionsSummary : [];
        if (!prevTxs.some((t: Record<string, unknown>) => t.id === params.newTransaction?.id)) {
          patch.transactionsSummary = [params.newTransaction, ...prevTxs].slice(0, 200);
        }
      }

      if (changed || patch.totalIncome !== undefined || patch.transactionsSummary !== undefined) {
        await updateDoc(reportDoc.ref, patch);
      }
    }
  } catch {
    // Non-fatal sync error when no active shared_reports exist
  }
}

export async function toggleSlotPaymentWeb(
  db: Firestore,
  classRoom: LiveClassRoom,
  payment: LivePayment,
  markPaid: boolean,
  method: 'CASH' | 'QRIS' = 'CASH'
): Promise<void> {
  const payRef = doc(db, 'classes', classRoom.id, 'payments', payment.id);
  const dateLabel = new Intl.DateTimeFormat('id-ID', {
    day: '2-digit',
    month: 'short',
  }).format(new Date());

  await updateDoc(payRef, {
    paidAmount: markPaid ? payment.targetAmount : 0,
    status: markPaid ? 'PAID' : 'UNPAID',
    method: markPaid ? method : 'NONE',
    paidAtLabel: markPaid ? dateLabel : '-',
    rejectionReason: deleteField(),
    updatedAt: serverTimestamp(),
  });

  const delta = markPaid
    ? Math.max(0, payment.targetAmount - (payment.paidAmount || 0))
    : -(payment.paidAmount || 0);

  await syncActiveSharedReportsMemberStatus(db, classRoom, {
    memberId: payment.memberId,
    memberName: payment.memberName,
    periodId: payment.periodId,
    nextStatus: markPaid ? 'PAID' : 'UNPAID',
    amountDelta: delta,
  });
}

export async function addOrUpdateStudentWeb(
  db: Firestore,
  classRoom: LiveClassRoom,
  periods: LivePeriod[],
  payments: LivePayment[],
  params: {
    existingMember?: LiveMember | null;
    name: string;
    studentNumber: string;
    gender: string;
    email?: string;
  }
): Promise<void> {
  const classRef = doc(db, 'classes', classRoom.id);
  const batch = writeBatch(db);
  const cleanName = params.name.trim();
  const cleanNum = params.studentNumber.trim();
  const cleanGender = params.gender.trim().toUpperCase();
  const cleanEmail = (params.email || '').trim().toLowerCase().slice(0, 160);

  if (!isValidEmail(cleanEmail)) {
    throw new Error('Format email siswa tidak valid.');
  }

  if (!params.existingMember) {
    const memberId = createFirestoreDocId('mem');
    const memberPayload: Record<string, unknown> = {
      name: cleanName,
      studentNumber: cleanNum,
      gender: cleanGender,
      treasurerUid: classRoom.treasurerUid,
      memberUids: classRoom.memberUids,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (cleanEmail) {
      memberPayload.email = cleanEmail;
    }
    batch.set(doc(classRef, 'members', memberId), memberPayload);

    periods.forEach((p) => {
      const mKeys = p.monthKeys || [];
      const mLabels = p.monthLabels || [];
      if (mKeys.length > 0) {
        mKeys.forEach((mk, idx) => {
          const payId = `${p.id}__${memberId}__${mk}`;
          batch.set(doc(classRef, 'payments', payId), {
            periodId: p.id,
            memberId,
            memberName: cleanName,
            monthKey: mk,
            monthLabel: mLabels[idx] || mk,
            targetAmount: p.targetAmount,
            paidAmount: 0,
            status: 'UNPAID',
            method: 'NONE',
            paidAtLabel: '-',
            treasurerUid: classRoom.treasurerUid,
            memberUids: classRoom.memberUids,
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp(),
          });
        });
      } else {
        const payId = `${p.id}__${memberId}`;
        batch.set(doc(classRef, 'payments', payId), {
          periodId: p.id,
          memberId,
          memberName: cleanName,
          targetAmount: p.targetAmount,
          paidAmount: 0,
          status: 'UNPAID',
          method: 'NONE',
          paidAtLabel: '-',
          treasurerUid: classRoom.treasurerUid,
          memberUids: classRoom.memberUids,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      }
    });
  } else {
    const memberId = params.existingMember.id;
    batch.update(doc(classRef, 'members', memberId), {
      name: cleanName,
      studentNumber: cleanNum,
      gender: cleanGender,
      email: cleanEmail,
      updatedAt: serverTimestamp(),
    });
    payments
      .filter((p) => p.memberId === memberId)
      .forEach((p) => {
        batch.update(doc(classRef, 'payments', p.id), {
          memberName: cleanName,
          updatedAt: serverTimestamp(),
        });
      });
  }
  await batch.commit();
}

export async function deleteStudentWeb(
  db: Firestore,
  classRoom: LiveClassRoom,
  memberId: string,
  payments: LivePayment[]
): Promise<void> {
  const classRef = doc(db, 'classes', classRoom.id);
  const batch = writeBatch(db);
  batch.delete(doc(classRef, 'members', memberId));
  payments
    .filter((p) => p.memberId === memberId)
    .forEach((p) => {
      batch.delete(doc(classRef, 'payments', p.id));
    });
  await batch.commit();
}

export async function recordCashflowWeb(
  db: Firestore,
  classRoom: LiveClassRoom,
  recordedByUid: string,
  params: {
    isIncome: boolean;
    periodId: string;
    title: string;
    category: string;
    amount: number;
    dateLabel: string;
    note?: string;
    receiptImageBase64?: string | null;
  }
): Promise<void> {
  const classRef = doc(db, 'classes', classRoom.id);
  const colName = params.isIncome ? 'incomes' : 'expenses';
  const docId = createFirestoreDocId(params.isIncome ? 'inc' : 'exp');

  const payload: Record<string, unknown> = {
    periodId: params.periodId || 'kas_umum',
    title: params.title.trim(),
    category: params.category.trim() || 'Lainnya',
    amount: params.amount,
    dateLabel: params.dateLabel.trim(),
    recordedByUid,
    treasurerUid: classRoom.treasurerUid,
    memberUids: classRoom.memberUids,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
  const cleanNote = params.note?.trim().slice(0, 300);
  if (cleanNote) payload.note = cleanNote;
  if (params.receiptImageBase64 && params.receiptImageBase64.length <= 350000) {
    payload.receiptImageBase64 = params.receiptImageBase64;
  }

  await setDoc(doc(classRef, colName, docId), payload);
}

export async function addCustomCategoryWeb(
  db: Firestore,
  classRoom: LiveClassRoom,
  category: string
): Promise<void> {
  const clean = category.trim();
  if (!clean) return;
  await updateDoc(doc(db, 'classes', classRoom.id), {
    customCategories: arrayUnion(clean),
    updatedAt: serverTimestamp(),
  });
}

export async function updateClassConfigWeb(
  db: Firestore,
  classRoom: LiveClassRoom,
  patch: Partial<Pick<LiveClassRoom, 'reportBackground' | 'monitorEnabled' | 'merchantName' | 'defaultFee' | 'qrisImageBase64' | 'name'>>
): Promise<void> {
  const payload: Record<string, unknown> = {
    ...patch,
    updatedAt: serverTimestamp(),
  };
  if (patch.qrisImageBase64 === null) {
    payload.qrisImageBase64 = deleteField();
  }
  await updateDoc(doc(db, 'classes', classRoom.id), payload);
}

export async function addCoTreasurerWeb(
  db: Firestore,
  classRoom: LiveClassRoom,
  emailOrUid: string
): Promise<CoTreasurerProfile> {
  const clean = emailOrUid.trim();
  let targetUid = clean;
  let targetName = 'Bendahara Pendamping';
  let targetEmail: string | undefined;

  if (clean.includes('@')) {
    const hash = await sha256Hex(clean);
    const lookupSnap = await getDoc(doc(db, 'emailLookup', hash));
    if (!lookupSnap.exists()) {
      throw new Error(
        `Email "${clean}" belum pernah masuk ke KasKU. Minta calon bendahara login terlebih dahulu atau masukkan User ID-nya.`
      );
    }
    targetUid = String(lookupSnap.data()?.uid || '');
    targetName = String(lookupSnap.data()?.displayName || clean);
    targetEmail = clean.toLowerCase();
  } else {
    const profSnap = await getDoc(doc(db, 'userProfiles', clean));
    if (profSnap.exists()) {
      targetName = String(profSnap.data()?.displayName || targetName);
      targetEmail = profSnap.data()?.email ? String(profSnap.data()?.email) : undefined;
    }
  }

  if (!targetUid || targetUid === classRoom.treasurerUid) {
    throw new Error('User ID ini sudah menjadi Bendahara Utama.');
  }

  const nextCoUids = Array.from(new Set([...(classRoom.coTreasurerUids || []), targetUid]));
  const nextMemberUids = Array.from(new Set([...(classRoom.memberUids || []), targetUid]));
  const existingProfiles = (classRoom.coTreasurerProfiles || []).filter((p) => p.uid !== targetUid);
  const newProfile: CoTreasurerProfile = {
    uid: targetUid,
    name: targetName,
    ...(targetEmail ? { email: targetEmail } : {}),
  };
  const nextProfiles = [...existingProfiles, newProfile].map((p) => ({
    uid: p.uid,
    name: p.name,
    email: p.email || '',
    role: 'Bendahara',
    addedAtLabel: todayShortLabel(),
  }));

  const classRef = doc(db, 'classes', classRoom.id);
  const batch = writeBatch(db);
  batch.update(classRef, {
    coTreasurerUids: nextCoUids,
    coTreasurers: nextProfiles,
    memberUids: nextMemberUids,
    updatedAt: serverTimestamp(),
  });

  const subCols = ['periods', 'members', 'payments', 'incomes', 'expenses', 'reminders'];
  for (const colName of subCols) {
    const snap = await getDocs(collection(classRef, colName));
    snap.docs.forEach((d) => {
      batch.update(d.ref, {
        memberUids: nextMemberUids,
        ...(colName !== 'reminders' ? { updatedAt: serverTimestamp() } : {}),
      });
    });
  }

  const qrisSnap = await getDocs(collection(classRef, 'qrisSubmissions'));
  qrisSnap.docs.forEach((d) => {
    batch.update(d.ref, {
      coTreasurerUids: nextCoUids,
      memberUids: nextMemberUids,
    });
  });

  await batch.commit();
  return newProfile;
}

export async function removeCoTreasurerWeb(
  db: Firestore,
  classRoom: LiveClassRoom,
  targetUid: string
): Promise<void> {
  const nextCoUids = (classRoom.coTreasurerUids || []).filter((u) => u !== targetUid);
  const nextProfiles = (classRoom.coTreasurerProfiles || [])
    .filter((p) => p.uid !== targetUid)
    .map((p) => ({
      uid: p.uid,
      name: p.name,
      email: p.email || '',
      role: 'Bendahara',
      addedAtLabel: todayShortLabel(),
    }));
  const classRef = doc(db, 'classes', classRoom.id);
  const batch = writeBatch(db);
  batch.update(classRef, {
    coTreasurerUids: nextCoUids,
    coTreasurers: nextProfiles,
    updatedAt: serverTimestamp(),
  });
  const qrisSnap = await getDocs(collection(classRef, 'qrisSubmissions'));
  qrisSnap.docs.forEach((d) => {
    batch.update(d.ref, {
      coTreasurerUids: arrayRemove(targetUid),
    });
  });
  await batch.commit();
}

export async function approveOrRejectQrisWeb(
  db: Firestore,
  classRoom: LiveClassRoom,
  submission: LiveQrisSubmission,
  payments: LivePayment[],
  approve: boolean,
  rejectionReason?: string
): Promise<void> {
  const classRef = doc(db, 'classes', classRoom.id);
  const batch = writeBatch(db);
  const subUpdate: Record<string, unknown> = {
    status: approve ? 'APPROVED' : 'REJECTED',
    updatedAt: serverTimestamp(),
  };
  if (!approve) {
    subUpdate.rejectionReason = (rejectionReason || 'Bukti ditolak bendahara').slice(0, 200);
  }
  batch.update(doc(classRef, 'qrisSubmissions', submission.id), subUpdate);

  const matchingPay = payments.find(
    (p) => p.periodId === submission.periodId && p.memberId === submission.memberId
  );
  const dateLabel = new Intl.DateTimeFormat('id-ID', { day: '2-digit', month: 'short' }).format(new Date());
  if (matchingPay) {
    if (approve) {
      const nextPaid = Math.min(matchingPay.targetAmount, (matchingPay.paidAmount || 0) + submission.amount);
      batch.update(doc(classRef, 'payments', matchingPay.id), {
        paidAmount: nextPaid,
        status: nextPaid >= matchingPay.targetAmount ? 'PAID' : 'UNPAID',
        method: 'QRIS',
        paidAtLabel: dateLabel,
        rejectionReason: deleteField(),
        updatedAt: serverTimestamp(),
      });
    } else {
      batch.update(doc(classRef, 'payments', matchingPay.id), {
        status: matchingPay.paidAmount >= matchingPay.targetAmount ? 'PAID' : 'UNPAID',
        rejectionReason: (rejectionReason || 'Bukti ditolak').slice(0, 200),
        updatedAt: serverTimestamp(),
      });
    }
  }
  await batch.commit();

  await syncActiveSharedReportsMemberStatus(db, classRoom, {
    memberId: submission.memberId,
    memberName: submission.memberName,
    periodId: submission.periodId,
    nextStatus: approve ? 'PAID' : 'UNPAID',
    amountDelta: approve ? submission.amount : 0,
    ...(approve
      ? {
          newTransaction: {
            id: `sub_${submission.id}`,
            title: `Iuran ${submission.memberName}`,
            subtitle: 'QRIS (Terverifikasi)',
            periodId: submission.periodId,
            amount: submission.amount,
            dateLabel,
            type: 'INCOME_QRIS',
          },
        }
      : {}),
  });
}

export async function verifyPublicConfirmationWeb(
  db: Firestore,
  classRoom: LiveClassRoom,
  conf: LivePaymentConfirmation,
  payments: LivePayment[],
  verify: boolean,
  verifierUid: string,
  rejectionReason?: string
): Promise<void> {
  const batch = writeBatch(db);
  const confUpdate: Record<string, unknown> = {
    status: verify ? 'verified' : 'rejected',
    verifiedByUid: verifierUid || classRoom.treasurerUid,
    updatedAt: serverTimestamp(),
  };
  if (!verify) {
    confUpdate.rejectionReason = (rejectionReason || 'Bukti tidak cocok').slice(0, 200);
  }
  batch.update(doc(db, 'payment_confirmations', conf.id), confUpdate);

  const dateLabel = new Intl.DateTimeFormat('id-ID', { day: '2-digit', month: 'short' }).format(new Date());
  const pay =
    (conf.memberId && conf.periodId
      ? payments.find((p) => p.periodId === conf.periodId && p.memberId === conf.memberId && p.status !== 'PAID') ||
        payments.find((p) => p.periodId === conf.periodId && p.memberId === conf.memberId)
      : undefined) ||
    (conf.memberId ? payments.find((p) => p.memberId === conf.memberId && p.status !== 'PAID') : undefined);

  if (verify && pay) {
    const nextPaid = Math.min(pay.targetAmount, (pay.paidAmount || 0) + conf.amount);
    batch.update(doc(db, 'classes', classRoom.id, 'payments', pay.id), {
      paidAmount: nextPaid,
      status: nextPaid >= pay.targetAmount ? 'PAID' : 'UNPAID',
      method: 'QRIS',
      paidAtLabel: dateLabel,
      rejectionReason: deleteField(),
      updatedAt: serverTimestamp(),
    });
  } else if (!verify && pay && pay.status === 'PENDING_VERIFICATION') {
    batch.update(doc(db, 'classes', classRoom.id, 'payments', pay.id), {
      status: (pay.paidAmount || 0) >= pay.targetAmount ? 'PAID' : 'UNPAID',
      rejectionReason: (rejectionReason || 'Bukti tidak cocok').slice(0, 200),
      updatedAt: serverTimestamp(),
    });
  }

  await batch.commit();

  await syncActiveSharedReportsMemberStatus(db, classRoom, {
    shareIdHint: conf.shareId,
    memberId: conf.memberId,
    memberName: conf.memberName,
    periodId: conf.periodId,
    nextStatus: verify ? 'PAID' : 'UNPAID',
    amountDelta: verify ? conf.amount : 0,
    ...(verify
      ? {
          newTransaction: {
            id: `conf_${conf.id}`,
            title: `Iuran ${conf.memberName}`,
            subtitle: 'QRIS (Link Publik)',
            periodId: conf.periodId || '',
            amount: conf.amount,
            dateLabel,
            type: 'INCOME_QRIS',
          },
        }
      : {}),
  });
}

export async function createSharedReportWeb(
  db: Firestore,
  report: SharedReportDocument
): Promise<void> {
  const payload: Record<string, unknown> = {
    shareId: report.shareId,
    classId: report.classId,
    className: report.className,
    classCode: report.classCode,
    treasurerUid: report.treasurerUid,
    coTreasurerUids: report.coTreasurerUids || [],
    treasurerName: report.treasurerName,
    merchantName: report.merchantName,
    reportBackground: report.reportBackground || 'DEFAULT_MINT',
    periodTitle: report.periodTitle,
    defaultFee: report.defaultFee,
    totalIncome: Math.max(0, report.totalIncome),
    totalExpense: Math.max(0, report.totalExpense),
    netBalance: report.netBalance,
    isActive: report.isActive,
    membersSummary: report.membersSummary,
    transactionsSummary: report.transactionsSummary,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
  if (report.qrisImageBase64 && report.qrisImageBase64.length <= 350000) {
    payload.qrisImageBase64 = report.qrisImageBase64;
  }
  if (report.whatsappMessage?.trim()) {
    payload.whatsappMessage = report.whatsappMessage.trim().slice(0, 1500);
  }
  if (report.weeklyMatrixSummary) {
    payload.weeklyMatrixSummary = report.weeklyMatrixSummary;
  }
  if (report.activeReminder) {
    payload.activeReminder = report.activeReminder;
  }
  await setDoc(doc(db, 'shared_reports', report.shareId), payload);
}

export async function toggleSharedReportActiveWeb(
  db: Firestore,
  shareId: string,
  isActive: boolean
): Promise<void> {
  await updateDoc(doc(db, 'shared_reports', shareId), {
    isActive,
    updatedAt: serverTimestamp(),
  });
}

export async function sendBillReminderWeb(
  db: Firestore,
  classRoom: LiveClassRoom,
  params: {
    title: string;
    message: string;
    periodId?: string;
    periodTitle: string;
    reportUrl?: string;
    recipientMemberIds: string[];
    channel: 'APP' | 'EMAIL' | 'APP_AND_EMAIL';
    sentByUid: string;
    sentByName: string;
    shareIdHint?: string;
  }
): Promise<string> {
  const reminderId = createFirestoreDocId('rem');
  const remPayload: Record<string, unknown> = {
    title: params.title.trim().slice(0, 100),
    message: params.message.trim().slice(0, 1500),
    periodTitle: params.periodTitle.trim().slice(0, 80) || 'Iuran Kas',
    recipientMemberIds: params.recipientMemberIds.slice(0, 150),
    recipientCount: Math.min(150, params.recipientMemberIds.length),
    channel: params.channel,
    sentByUid: params.sentByUid,
    sentByName: params.sentByName.trim().slice(0, 60) || classRoom.treasurerName,
    treasurerUid: classRoom.treasurerUid,
    memberUids: classRoom.memberUids,
    createdAt: serverTimestamp(),
  };
  if (params.periodId && /^[a-zA-Z0-9_-]{1,128}$/.test(params.periodId)) {
    remPayload.periodId = params.periodId;
  }
  if (params.reportUrl?.trim()) {
    remPayload.reportUrl = params.reportUrl.trim().slice(0, 300);
  }

  await setDoc(doc(db, 'classes', classRoom.id, 'reminders', reminderId), remPayload);

  // Also attach activeReminder banner to active shared_reports for this class
  try {
    const activeReminder: ActiveReportReminder = {
      id: reminderId,
      title: String(remPayload.title),
      message: String(remPayload.message),
      periodTitle: String(remPayload.periodTitle),
      createdAtLabel: todayShortLabel(),
    };
    const snap = await getDocs(
      query(
        collection(db, 'shared_reports'),
        where('classId', '==', classRoom.id),
        where('treasurerUid', '==', classRoom.treasurerUid)
      )
    );
    const activeDocs = snap.docs.filter(
      (d) => d.id === params.shareIdHint || d.data()?.isActive === true
    );
    for (const reportDoc of activeDocs) {
      await updateDoc(reportDoc.ref, {
        activeReminder,
        updatedAt: serverTimestamp(),
      });
    }
  } catch {
    // Non-fatal if no public shared report exists yet
  }

  return reminderId;
}

export function buildReminderEmailText(params: {
  className: string;
  periodTitle: string;
  amountDue: number;
  reportUrl: string;
  downloadUrl: string;
  unpaidNames: string[];
}): { subject: string; body: string } {
  const subject = `Pengingat Iuran Kas ${params.className} — ${params.periodTitle}`;
  const previewNames =
    params.unpaidNames.length <= 8
      ? params.unpaidNames.join(', ')
      : `${params.unpaidNames.slice(0, 8).join(', ')}, dan ${params.unpaidNames.length - 8} lainnya`;
  const body = [
    `Halo teman-teman ${params.className},`,
    '',
    `Ini adalah pengingat pembayaran iuran kas untuk periode "${params.periodTitle}" sebesar ${formatRupiah(params.amountDue)}.`,
    previewNames ? `Siswa yang tercatat belum lunas: ${previewNames}.` : '',
    '',
    `Kamu bisa cek status & bayar via QRIS langsung lewat web:`,
    params.reportUrl,
    '',
    `Atau download / instal aplikasi KasKU di:`,
    params.downloadUrl,
    '',
    'Terima kasih!',
  ]
    .filter((line, i, arr) => !(line === '' && arr[i - 1] === ''))
    .join('\n');
  return { subject, body };
}

export async function restoreBackupWeb(
  db: Firestore,
  classRoom: LiveClassRoom,
  snapshot: KasBackupSnapshot
): Promise<void> {
  const classRef = doc(db, 'classes', classRoom.id);
  const batch = writeBatch(db);

  if (snapshot.customCategories.length > 0) {
    batch.update(classRef, {
      customCategories: snapshot.customCategories,
      updatedAt: serverTimestamp(),
    });
  }

  snapshot.periods.forEach((p) => {
    const payload: Record<string, unknown> = {
      title: p.title,
      type: p.type,
      scheme: p.scheme || 'BULANAN',
      targetAmount: p.targetAmount,
      dueDateLabel: p.dueDateLabel || '-',
      status: p.status || 'ACTIVE',
      treasurerUid: classRoom.treasurerUid,
      memberUids: classRoom.memberUids,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (p.startMonth) payload.startMonth = p.startMonth;
    if (p.startYear) payload.startYear = p.startYear;
    if (p.endMonth) payload.endMonth = p.endMonth;
    if (p.endYear) payload.endYear = p.endYear;
    if (p.monthKeys?.length) payload.monthKeys = p.monthKeys;
    if (p.monthLabels?.length) payload.monthLabels = p.monthLabels;
    batch.set(doc(classRef, 'periods', p.id), payload);
  });

  snapshot.members.forEach((m) => {
    const payload: Record<string, unknown> = {
      name: m.name,
      studentNumber: m.studentNumber || '',
      gender: m.gender || '',
      treasurerUid: classRoom.treasurerUid,
      memberUids: classRoom.memberUids,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (m.email?.trim() && isValidEmail(m.email)) {
      payload.email = m.email.trim().toLowerCase();
    }
    batch.set(doc(classRef, 'members', m.id), payload);
  });

  snapshot.payments.forEach((p) => {
    const payload: Record<string, unknown> = {
      periodId: p.periodId,
      memberId: p.memberId,
      memberName: p.memberName,
      targetAmount: p.targetAmount,
      paidAmount: p.paidAmount,
      status: p.status,
      method: p.method,
      paidAtLabel: p.paidAtLabel || '-',
      treasurerUid: classRoom.treasurerUid,
      memberUids: classRoom.memberUids,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (p.monthKey) payload.monthKey = p.monthKey;
    if (p.monthLabel) payload.monthLabel = p.monthLabel;
    batch.set(doc(classRef, 'payments', p.id), payload);
  });

  snapshot.incomes.forEach((inc) => {
    const payload: Record<string, unknown> = {
      periodId: inc.periodId || 'kas_umum',
      title: inc.title,
      category: inc.category || 'Kas Masuk',
      amount: inc.amount,
      dateLabel: inc.dateLabel,
      recordedByUid: classRoom.treasurerUid,
      treasurerUid: classRoom.treasurerUid,
      memberUids: classRoom.memberUids,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (inc.note) payload.note = inc.note;
    batch.set(doc(classRef, 'incomes', inc.id), payload);
  });

  snapshot.expenses.forEach((exp) => {
    const payload: Record<string, unknown> = {
      periodId: exp.periodId || 'kas_umum',
      title: exp.title,
      category: exp.category || 'Operasional',
      amount: exp.amount,
      dateLabel: exp.dateLabel,
      recordedByUid: classRoom.treasurerUid,
      treasurerUid: classRoom.treasurerUid,
      memberUids: classRoom.memberUids,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (exp.note) payload.note = exp.note;
    batch.set(doc(classRef, 'expenses', exp.id), payload);
  });

  await batch.commit();
}
