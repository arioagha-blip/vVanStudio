import type {
  LiveClassRoom,
  LiveExpense,
  LiveIncome,
  LiveMember,
  LivePayment,
  LivePaymentConfirmation,
  LivePeriod,
  LiveQrisSubmission,
  SharedReportDocument,
} from '../types/kasku';

export function generateSampleQrisBase64(): string {
  if (typeof document === 'undefined') return '';
  const canvas = document.createElement('canvas');
  canvas.width = 240;
  canvas.height = 240;
  const ctx = canvas.getContext('2d');
  if (!ctx) return '';

  ctx.fillStyle = '#FFFFFF';
  ctx.fillRect(0, 0, 240, 240);
  ctx.fillStyle = '#0F172A';

  const drawFinder = (x: number, y: number) => {
    ctx.fillStyle = '#0F172A';
    ctx.fillRect(x, y, 56, 56);
    ctx.fillStyle = '#FFFFFF';
    ctx.fillRect(x + 8, y + 8, 40, 40);
    ctx.fillStyle = '#0F172A';
    ctx.fillRect(x + 16, y + 16, 24, 24);
  };

  drawFinder(18, 18);
  drawFinder(166, 18);
  drawFinder(18, 166);

  for (let r = 0; r < 11; r += 1) {
    for (let c = 0; c < 11; c += 1) {
      if ((r < 4 && c < 4) || (r < 4 && c > 6) || (r > 6 && c < 4)) continue;
      if ((r * 7 + c * 11) % 3 === 0) {
        ctx.fillRect(24 + c * 18, 24 + r * 18, 12, 12);
      }
    }
  }
  const dataUrl = canvas.toDataURL('image/jpeg', 0.85);
  return dataUrl.split(',')[1] || '';
}

export function buildDemoSharedReport(): SharedReportDocument {
  return {
    shareId: 'DemoPublicReport2026',
    classId: 'demo_class_xi_ipa2',
    className: 'XII IPA 2 (Contoh Laporan Publik)',
    classCode: 'XIIPA2',
    treasurerUid: 'demo_treasurer',
    treasurerName: 'Nadia Putri (Bendahara)',
    merchantName: 'QRIS Kas Bersama XII IPA 2',
    qrisImageBase64: generateSampleQrisBase64(),
    periodTitle: 'Kas Bulanan (Des 2026 – Feb 2027)',
    defaultFee: 10000,
    totalIncome: 455000,
    totalExpense: 159000,
    netBalance: 296000,
    isActive: true,
    updatedAt: '03 Des 2026, 09:30 WIB',
    membersSummary: [
      {
        memberId: 'm1',
        memberName: 'Ahmad Fauzan',
        studentNumber: '01',
        gender: 'L',
        periodId: 'p_bulanan',
        periodTitle: 'Kas Bulanan Kelas',
        status: 'PAID',
        paidAmount: 30000,
        targetAmount: 30000,
        totalPaid: 80000,
        totalTarget: 80000,
        arrearsAmount: 0,
        paidPeriodsCount: 3,
        totalPeriodsCount: 3,
      },
      {
        memberId: 'm2',
        memberName: 'Alya Kartika',
        studentNumber: '02',
        gender: 'P',
        periodId: 'p_bulanan',
        periodTitle: 'Kas Bulanan Kelas',
        status: 'PAID',
        paidAmount: 30000,
        targetAmount: 30000,
        totalPaid: 80000,
        totalTarget: 80000,
        arrearsAmount: 0,
        paidPeriodsCount: 3,
        totalPeriodsCount: 3,
      },
      {
        memberId: 'm3',
        memberName: 'Bagas Pratama',
        studentNumber: '03',
        gender: 'L',
        periodId: 'p_bulanan',
        periodTitle: 'Kas Bulanan Kelas',
        status: 'PENDING_VERIFICATION',
        paidAmount: 20000,
        targetAmount: 30000,
        totalPaid: 60000,
        totalTarget: 80000,
        arrearsAmount: 20000,
        paidPeriodsCount: 2,
        totalPeriodsCount: 3,
      },
      {
        memberId: 'm4',
        memberName: 'Citra Lestari',
        studentNumber: '04',
        gender: 'P',
        periodId: 'p_bulanan',
        periodTitle: 'Kas Bulanan Kelas',
        status: 'UNPAID',
        paidAmount: 10000,
        targetAmount: 30000,
        totalPaid: 45000,
        totalTarget: 80000,
        arrearsAmount: 35000,
        paidPeriodsCount: 1,
        totalPeriodsCount: 3,
      },
      {
        memberId: 'm5',
        memberName: 'Dimas Saputra',
        studentNumber: '05',
        gender: 'L',
        periodId: 'p_bulanan',
        periodTitle: 'Kas Bulanan Kelas',
        status: 'UNPAID',
        paidAmount: 15000,
        targetAmount: 30000,
        totalPaid: 55000,
        totalTarget: 80000,
        arrearsAmount: 25000,
        paidPeriodsCount: 2,
        totalPeriodsCount: 3,
      },
      {
        memberId: 'm6',
        memberName: 'Farah Nabila',
        studentNumber: '06',
        gender: 'P',
        periodId: 'p_bulanan',
        periodTitle: 'Kas Bulanan Kelas',
        status: 'PAID',
        paidAmount: 30000,
        targetAmount: 30000,
        totalPaid: 80000,
        totalTarget: 80000,
        arrearsAmount: 0,
        paidPeriodsCount: 3,
        totalPeriodsCount: 3,
      },
    ],
    transactionsSummary: [
      {
        id: 'tx_1',
        title: 'Iuran Ahmad Fauzan (Feb)',
        subtitle: 'QRIS',
        periodTitle: 'Kas Bulanan',
        amount: 10000,
        dateLabel: '02 Des 2026',
        type: 'INCOME_QRIS',
      },
      {
        id: 'tx_2',
        title: 'Sumbangan Dana Bazar Kelas',
        subtitle: 'Pemasukan Lainnya',
        periodTitle: 'Kas Bulanan',
        amount: 75000,
        dateLabel: '01 Des 2026',
        type: 'INCOME_OTHER',
      },
      {
        id: 'tx_3',
        title: 'DP Sewa Bus Pariwisata',
        subtitle: 'Acara & Transport',
        periodTitle: 'Iuran Study Tour',
        amount: 100000,
        dateLabel: '27 Nov 2026',
        type: 'EXPENSE',
      },
      {
        id: 'tx_4',
        title: 'Fotokopi Modul Latihan UAS',
        subtitle: 'Akademik',
        periodTitle: 'Kas Bulanan',
        amount: 35000,
        dateLabel: '25 Nov 2026',
        type: 'EXPENSE',
      },
      {
        id: 'tx_5',
        title: 'Spidol Boardmarker & Penghapus',
        subtitle: 'Perlengkapan Kelas',
        periodTitle: 'Kas Bulanan',
        amount: 24000,
        dateLabel: '15 Nov 2026',
        type: 'EXPENSE',
      },
    ],
    weeklyMatrixSummary: {
      weeks: [
        { key: '2026-12', label: 'Des', amountDue: 10000 },
        { key: '2027-01', label: 'Jan', amountDue: 10000 },
        { key: '2027-02', label: 'Feb', amountDue: 10000 },
      ],
      rows: [
        { memberId: 'm1', name: 'Ahmad Fauzan', arrearsAmount: 0, paidPeriodsCount: 3, totalPeriodsCount: 3, statuses: ['paid', 'paid', 'paid'] },
        { memberId: 'm2', name: 'Alya Kartika', arrearsAmount: 0, paidPeriodsCount: 3, totalPeriodsCount: 3, statuses: ['paid', 'paid', 'paid'] },
        { memberId: 'm3', name: 'Bagas Pratama', arrearsAmount: 10000, paidPeriodsCount: 2, totalPeriodsCount: 3, statuses: ['paid', 'paid', 'pending'] },
        { memberId: 'm4', name: 'Citra Lestari', arrearsAmount: 20000, paidPeriodsCount: 1, totalPeriodsCount: 3, statuses: ['paid', 'unpaid', 'unpaid'] },
        { memberId: 'm5', name: 'Dimas Saputra', arrearsAmount: 15000, paidPeriodsCount: 2, totalPeriodsCount: 3, statuses: ['paid', 'paid', 'unpaid'] },
        { memberId: 'm6', name: 'Farah Nabila', arrearsAmount: 0, paidPeriodsCount: 3, totalPeriodsCount: 3, statuses: ['paid', 'paid', 'paid'] },
      ],
    },
  };
}

export interface DemoMonitorData {
  classRoom: LiveClassRoom;
  periods: LivePeriod[];
  members: LiveMember[];
  payments: LivePayment[];
  incomes: LiveIncome[];
  expenses: LiveExpense[];
  submissions: LiveQrisSubmission[];
  confirmations: LivePaymentConfirmation[];
}

export function buildDemoMonitorWorkspace(customCode = 'XIIPA2'): DemoMonitorData {
  const members: LiveMember[] = [
    { id: 'm1', name: 'Ahmad Fauzan', studentNumber: '01', gender: 'L' },
    { id: 'm2', name: 'Alya Kartika', studentNumber: '02', gender: 'P' },
    { id: 'm3', name: 'Bagas Pratama', studentNumber: '03', gender: 'L' },
    { id: 'm4', name: 'Citra Lestari', studentNumber: '04', gender: 'P' },
    { id: 'm5', name: 'Dimas Saputra', studentNumber: '05', gender: 'L' },
    { id: 'm6', name: 'Farah Nabila', studentNumber: '06', gender: 'P' },
    { id: 'm7', name: 'Gilang Ramadhan', studentNumber: '07', gender: 'L' },
    { id: 'm8', name: 'Hana Salsabila', studentNumber: '08', gender: 'P' },
  ];

  const monthKeys = ['2026-12', '2027-01', '2027-02', '2027-03'];
  const monthLabels = ['Des', 'Jan', 'Feb', 'Mar'];

  const periods: LivePeriod[] = [
    {
      id: 'p_bulanan_2026',
      title: 'Kas Bulanan XII IPA 2',
      type: 'ROUTINE',
      scheme: 'BULANAN',
      startMonth: 12,
      startYear: 2026,
      endMonth: 3,
      endYear: 2027,
      monthKeys,
      monthLabels,
      targetAmount: 15000,
      dueDateLabel: 'Tiap tanggal 10',
      status: 'ACTIVE',
    },
    {
      id: 'p_study_tour',
      title: 'Iuran Acara Study Tour',
      type: 'EVENT',
      scheme: 'SEKALI_BAYAR',
      targetAmount: 50000,
      dueDateLabel: '30 Des 2026',
      status: 'ACTIVE',
    },
  ];

  const payments: LivePayment[] = [];
  members.forEach((m, idx) => {
    monthKeys.forEach((mk, mIdx) => {
      const isPaid = idx < 4 ? mIdx <= 2 : idx < 6 ? mIdx <= 1 : mIdx === 0;
      const isPending = idx === 4 && mIdx === 2;
      payments.push({
        id: `p_bulanan_2026__${m.id}__${mk}`,
        periodId: 'p_bulanan_2026',
        memberId: m.id,
        memberName: m.name,
        monthKey: mk,
        monthLabel: monthLabels[mIdx],
        targetAmount: 15000,
        paidAmount: isPaid ? 15000 : 0,
        status: isPaid ? 'PAID' : isPending ? 'PENDING_VERIFICATION' : 'UNPAID',
        method: isPaid ? (mIdx % 2 === 0 ? 'QRIS' : 'CASH') : 'NONE',
        paidAtLabel: isPaid ? `0${mIdx + 2} ${monthLabels[mIdx]}` : '-',
      });
    });

    const tourPaid = idx < 4;
    payments.push({
      id: `p_study_tour__${m.id}`,
      periodId: 'p_study_tour',
      memberId: m.id,
      memberName: m.name,
      targetAmount: 50000,
      paidAmount: tourPaid ? 50000 : 0,
      status: tourPaid ? 'PAID' : 'UNPAID',
      method: tourPaid ? 'QRIS' : 'NONE',
      paidAtLabel: tourPaid ? '28 Nov 2026' : '-',
    });
  });

  return {
    classRoom: {
      id: 'demo_class_xi_ipa2',
      name: 'XII IPA 2 (Demo)',
      classCode: customCode || 'XIIPA2',
      treasurerUid: 'demo_treasurer',
      treasurerName: 'Nadia Putri',
      coTreasurerUids: ['demo_cotreasurer_budi'],
      coTreasurerProfiles: [
        { uid: 'demo_cotreasurer_budi', name: 'Budi Santoso', email: 'budi@sekolah.id' },
      ],
      merchantName: 'QRIS Kas XII IPA 2',
      monitorEnabled: true,
      defaultFee: 15000,
      reportBackground: 'DEFAULT_MINT',
      customCategories: ['Dana Kelas', 'Donasi / Hibah', 'Perlengkapan Kelas', 'Acara & Transport', 'Akademik'],
      memberUids: ['demo_treasurer', 'demo_cotreasurer_budi'],
      qrisImageBase64: generateSampleQrisBase64(),
    },
    periods,
    members,
    payments,
    incomes: [
      {
        id: 'inc_1',
        periodId: 'p_bulanan_2026',
        title: 'Dana Laba Stand Bazar',
        category: 'Dana Kelas',
        amount: 120000,
        dateLabel: '02 Des 2026',
        note: 'Hasil bersih bazar makanan kelas',
      },
      {
        id: 'inc_2',
        periodId: 'p_bulanan_2026',
        title: 'Hibah Alumni Angkatan',
        category: 'Donasi / Hibah',
        amount: 85000,
        dateLabel: '28 Nov 2026',
        note: 'Tambahan kas perlengkapan',
      },
    ],
    expenses: [
      {
        id: 'exp_1',
        periodId: 'p_bulanan_2026',
        title: 'Spidol Boardmarker & Penghapus',
        category: 'Perlengkapan Kelas',
        amount: 24000,
        dateLabel: '15 Nov 2026',
      },
      {
        id: 'exp_2',
        periodId: 'p_bulanan_2026',
        title: 'Fotokopi Modul Latihan UAS',
        category: 'Akademik',
        amount: 35000,
        dateLabel: '25 Nov 2026',
      },
      {
        id: 'exp_3',
        periodId: 'p_study_tour',
        title: 'DP Sewa Bus Pariwisata',
        category: 'Acara & Transport',
        amount: 100000,
        dateLabel: '27 Nov 2026',
      },
    ],
    submissions: [
      {
        id: 'sub_demo_1',
        periodId: 'p_bulanan_2026',
        memberId: 'm5',
        memberName: 'Dimas Saputra',
        submittedByUid: 'demo_member',
        amount: 15000,
        note: 'Iuran bulan Feb via QRIS',
        proofImageBase64: generateSampleQrisBase64(),
        status: 'PENDING',
      },
    ],
    confirmations: [
      {
        id: 'conf_demo_1',
        shareId: 'DemoPublicReport2026',
        classId: 'demo_class_xi_ipa2',
        periodId: 'p_study_tour',
        memberId: 'm7',
        memberName: 'Gilang Ramadhan',
        amount: 50000,
        note: 'Bayar Study Tour via Web Monitor',
        proofImageBase64: generateSampleQrisBase64(),
        status: 'PENDING',
      },
    ],
  };
}
