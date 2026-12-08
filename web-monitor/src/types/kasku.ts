export type ThemeId = 'zamrud' | 'biru' | 'indigo' | 'amber' | 'coral';

export interface ThemePalette {
  id: ThemeId;
  label: string;
  dotColor: string;
  heroGradient: string;
  ambientGradient: string;
  orbPrimary: string;
  orbSecondary: string;
  accentText: string;
  accentBg: string;
  accentRing: string;
  buttonBg: string;
  badgeBg: string;
  badgeText: string;
}

export const THEME_PALETTES: Record<ThemeId, ThemePalette> = {
  zamrud: {
    id: 'zamrud',
    label: 'Zamrud',
    dotColor: '#059669',
    heroGradient: 'from-emerald-800/95 via-emerald-600/92 to-teal-500/92',
    ambientGradient: 'from-[#E6FBF3] via-[#EAF3FF] to-[#F3ECFF]',
    orbPrimary: 'bg-emerald-300/40',
    orbSecondary: 'bg-sky-300/35',
    accentText: 'text-emerald-700',
    accentBg: 'bg-emerald-50',
    accentRing: 'ring-emerald-200',
    buttonBg: 'bg-emerald-700 hover:bg-emerald-800',
    badgeBg: 'bg-emerald-100/85',
    badgeText: 'text-emerald-800',
  },
  biru: {
    id: 'biru',
    label: 'Biru',
    dotColor: '#1D4ED8',
    heroGradient: 'from-blue-900/95 via-blue-700/92 to-cyan-500/92',
    ambientGradient: 'from-[#E7F4FF] via-[#EEFAFF] to-[#F1ECFF]',
    orbPrimary: 'bg-sky-300/40',
    orbSecondary: 'bg-violet-300/30',
    accentText: 'text-blue-700',
    accentBg: 'bg-blue-50',
    accentRing: 'ring-blue-200',
    buttonBg: 'bg-blue-700 hover:bg-blue-800',
    badgeBg: 'bg-blue-100/85',
    badgeText: 'text-blue-800',
  },
  indigo: {
    id: 'indigo',
    label: 'Indigo',
    dotColor: '#4338CA',
    heroGradient: 'from-indigo-900/95 via-indigo-700/92 to-violet-600/92',
    ambientGradient: 'from-[#EEF0FF] via-[#EAF4FF] to-[#E6FBF3]',
    orbPrimary: 'bg-indigo-300/38',
    orbSecondary: 'bg-emerald-300/30',
    accentText: 'text-indigo-700',
    accentBg: 'bg-indigo-50',
    accentRing: 'ring-indigo-200',
    buttonBg: 'bg-indigo-700 hover:bg-indigo-800',
    badgeBg: 'bg-indigo-100/85',
    badgeText: 'text-indigo-800',
  },
  amber: {
    id: 'amber',
    label: 'Amber',
    dotColor: '#B45309',
    heroGradient: 'from-amber-800/95 via-amber-600/92 to-orange-500/92',
    ambientGradient: 'from-[#FEF6E7] via-[#EAF5FF] to-[#F3EEFF]',
    orbPrimary: 'bg-amber-300/38',
    orbSecondary: 'bg-sky-300/32',
    accentText: 'text-amber-700',
    accentBg: 'bg-amber-50',
    accentRing: 'ring-amber-200',
    buttonBg: 'bg-amber-700 hover:bg-amber-800',
    badgeBg: 'bg-amber-100/85',
    badgeText: 'text-amber-800',
  },
  coral: {
    id: 'coral',
    label: 'Coral',
    dotColor: '#BE123C',
    heroGradient: 'from-rose-900/95 via-rose-700/92 to-pink-600/92',
    ambientGradient: 'from-[#FFF0F3] via-[#EEF4FF] to-[#EAFCF5]',
    orbPrimary: 'bg-rose-300/35',
    orbSecondary: 'bg-violet-300/30',
    accentText: 'text-rose-700',
    accentBg: 'bg-rose-50',
    accentRing: 'ring-rose-200',
    buttonBg: 'bg-rose-700 hover:bg-rose-800',
    badgeBg: 'bg-rose-100/85',
    badgeText: 'text-rose-800',
  },
};

export type PeriodScheme = 'MINGGUAN' | 'BULANAN' | 'SEKALI_BAYAR' | 'TABUNGAN';

export const PERIOD_SCHEME_LABELS: Record<PeriodScheme, string> = {
  MINGGUAN: 'Mingguan',
  BULANAN: 'Bulanan',
  SEKALI_BAYAR: 'Sekali Bayar',
  TABUNGAN: 'Tabungan',
};

export interface ReportBgPreset {
  id: string;
  label: string;
  swatch: string;
  gradient: string;
}

export const REPORT_BACKGROUND_PRESETS: ReportBgPreset[] = [
  { id: 'DEFAULT_MINT', label: 'Default Mint', swatch: '#059669', gradient: 'from-emerald-700 to-teal-500' },
  { id: 'ZAMRUD_ROYAL', label: 'Zamrud', swatch: '#047857', gradient: 'from-emerald-900 to-emerald-600' },
  { id: 'LANGIT_BIRU', label: 'Biru Langit', swatch: '#0284C7', gradient: 'from-sky-700 to-cyan-500' },
  { id: 'LAVENDER_SOFT', label: 'Lavender', swatch: '#7C3AED', gradient: 'from-violet-700 to-indigo-500' },
  { id: 'HANGAT_AMBER', label: 'Hangat', swatch: '#D97706', gradient: 'from-amber-600 to-orange-500' },
  { id: 'MALAM_ELEGAN', label: 'Malam', swatch: '#1E293B', gradient: 'from-slate-900 to-slate-700' },
];

export interface CoTreasurerProfile {
  uid: string;
  name: string;
  email?: string;
}

export interface SharedReportMemberSummary {
  memberId: string;
  memberName: string;
  studentNumber?: string;
  gender?: string;
  periodId?: string;
  periodTitle?: string;
  status: 'PAID' | 'PENDING_VERIFICATION' | 'UNPAID' | string;
  paidAmount: number;
  targetAmount: number;
  totalPaid?: number;
  totalTarget?: number;
  arrearsAmount?: number;
  paidPeriodsCount?: number;
  totalPeriodsCount?: number;
}

export interface SharedReportTransactionSummary {
  id: string;
  title: string;
  subtitle: string;
  periodId?: string;
  periodTitle?: string;
  amount: number;
  dateLabel: string;
  type: 'INCOME_QRIS' | 'INCOME_CASH' | 'INCOME_OTHER' | 'EXPENSE' | string;
}

export interface WeeklyMatrixWeek {
  key: string;
  label: string;
  amountDue: number;
}

export interface WeeklyMatrixRow {
  memberId: string;
  name: string;
  arrearsAmount: number;
  paidPeriodsCount: number;
  totalPeriodsCount: number;
  statuses: Array<'paid' | 'pending' | 'unpaid' | 'not_applicable' | string>;
}

export interface ActiveReportReminder {
  id: string;
  title: string;
  message: string;
  periodTitle: string;
  createdAtLabel: string;
}

export interface SharedReportDocument {
  shareId: string;
  classId: string;
  className: string;
  classCode: string;
  treasurerUid: string;
  coTreasurerUids?: string[];
  treasurerName: string;
  merchantName: string;
  qrisImageBase64?: string | null;
  reportBackground?: string;
  whatsappMessage?: string | null;
  activeReminder?: ActiveReportReminder | null;
  periodTitle: string;
  defaultFee: number;
  totalIncome: number;
  totalExpense: number;
  netBalance: number;
  isActive: boolean;
  membersSummary: SharedReportMemberSummary[];
  transactionsSummary: SharedReportTransactionSummary[];
  weeklyMatrixSummary?: {
    weeks?: WeeklyMatrixWeek[];
    rows?: WeeklyMatrixRow[];
  } | null;
  createdAt?: unknown;
  updatedAt?: unknown;
}

export interface LiveClassRoom {
  id: string;
  name: string;
  classCode: string;
  treasurerUid: string;
  treasurerName: string;
  coTreasurerUids?: string[];
  coTreasurerProfiles?: CoTreasurerProfile[];
  merchantName: string;
  qrisImageBase64?: string | null;
  monitorEnabled?: boolean;
  defaultFee: number;
  reportBackground?: string;
  customCategories?: string[];
  memberUids: string[];
  createdAt?: unknown;
  updatedAt?: unknown;
}

export interface LivePeriod {
  id: string;
  title: string;
  type: 'ROUTINE' | 'EVENT' | string;
  scheme?: PeriodScheme | string;
  startMonth?: number | null;
  startYear?: number | null;
  endMonth?: number | null;
  endYear?: number | null;
  monthKeys?: string[];
  monthLabels?: string[];
  targetAmount: number;
  dueDateLabel: string;
  status: 'ACTIVE' | 'ARCHIVED' | string;
  createdAt?: unknown;
  updatedAt?: unknown;
}

export interface LiveMember {
  id: string;
  name: string;
  studentNumber: string;
  gender?: 'L' | 'P' | '' | string;
  email?: string;
  createdAt?: unknown;
}

export interface LiveReminder {
  id: string;
  title: string;
  message: string;
  periodId?: string;
  periodTitle: string;
  reportUrl?: string;
  recipientMemberIds: string[];
  recipientCount: number;
  channel: 'APP' | 'EMAIL' | 'APP_AND_EMAIL' | string;
  sentByUid: string;
  sentByName: string;
  createdAt?: unknown;
}

export interface LivePayment {
  id: string;
  periodId: string;
  memberId: string;
  memberName: string;
  monthKey?: string | null;
  monthLabel?: string | null;
  targetAmount: number;
  paidAmount: number;
  status: 'PAID' | 'PENDING_VERIFICATION' | 'UNPAID' | string;
  method: 'NONE' | 'QRIS' | 'CASH' | string;
  paidAtLabel: string;
  rejectionReason?: string | null;
  createdAt?: unknown;
  updatedAt?: unknown;
}

export interface LiveIncome {
  id: string;
  periodId: string;
  title: string;
  category: string;
  amount: number;
  dateLabel: string;
  note?: string | null;
  receiptImageBase64?: string | null;
  recordedByUid?: string;
  createdAt?: unknown;
}

export interface LiveExpense {
  id: string;
  periodId: string;
  title: string;
  category: string;
  amount: number;
  dateLabel: string;
  note?: string | null;
  receiptImageBase64?: string | null;
  recordedByUid?: string;
  createdAt?: unknown;
}

export interface LiveQrisSubmission {
  id: string;
  periodId: string;
  memberId: string;
  memberName: string;
  submittedByUid: string;
  amount: number;
  note?: string | null;
  proofImageBase64: string;
  status: 'PENDING' | 'APPROVED' | 'REJECTED' | string;
  rejectionReason?: string | null;
  createdAt?: unknown;
  updatedAt?: unknown;
}

export interface LivePaymentConfirmation {
  id: string;
  shareId: string;
  classId: string;
  periodId?: string;
  memberId?: string | null;
  memberName: string;
  amount: number;
  note?: string | null;
  proofImageBase64: string;
  status: 'PENDING' | 'VERIFIED' | 'REJECTED' | string;
  rejectionReason?: string | null;
  createdAt?: unknown;
}

export interface KasLedgerItem {
  id: string;
  title: string;
  subtitle: string;
  periodId: string;
  periodTitle: string;
  amount: number;
  dateLabel: string;
  type: 'INCOME_QRIS' | 'INCOME_CASH' | 'INCOME_OTHER' | 'EXPENSE';
  note?: string | null;
  sortSec: number;
}

export interface KasBackupSnapshot {
  format: string;
  formatVersion: number;
  exportedAt: string;
  className: string;
  classCode: string;
  defaultFee: number;
  merchantName: string;
  customCategories: string[];
  periods: LivePeriod[];
  members: LiveMember[];
  payments: LivePayment[];
  incomes: LiveIncome[];
  expenses: LiveExpense[];
}

export type PortalPageId =
  | 'dashboard'
  | 'iuran'
  | 'transaksi'
  | 'bagikan'
  | 'backup'
  | 'tim';
