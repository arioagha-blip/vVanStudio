export type ScheduleStatus = "upcoming" | "active" | "closed";
export type WeeklyPaymentStatus = "pending" | "verified" | "rejected";
export type MatrixCellStatus = "paid" | "unpaid" | "not_applicable";

export interface ClassDoc {
  name: string;
  defaultWeeklyAmount?: number;
  startWeekKey?: string;
  currency?: string;
}

export interface MemberDoc {
  id: string;
  name: string;
  nim?: string;
  telegramUsername?: string;
  joinedWeekKey?: string;
  totalExpectedWeeks?: number;
  paidWeeksCount?: number;
  arrearsWeeksCount?: number;
  arrearsAmount?: number;
  lastSyncedAt?: unknown;
}

export interface WeeklyScheduleDoc {
  weekKey: string;
  weekIndex: number;
  label: string;
  amountDue: number;
  dueDate: string;
  status: ScheduleStatus | string;
}

export interface WeeklyPaymentDoc {
  id?: string;
  memberId: string;
  weekKey: string;
  amountPaid: number;
  method: string;
  status: WeeklyPaymentStatus | string;
  paidAt?: unknown;
  verifiedBy?: string;
}

export interface ArrearsCalculationResult {
  classId: string;
  memberId: string;
  totalExpectedWeeks: number;
  paidWeeksCount: number;
  arrearsWeeksCount: number;
  arrearsAmount: number;
}

export interface MatrixCell {
  weekKey: string;
  status: MatrixCellStatus;
  amountDue: number;
  amountPaid: number;
  rawPaymentStatus?: string;
}

export interface MatrixMemberRow {
  memberId: string;
  name: string;
  nim: string;
  telegramUsername: string;
  joinedWeekKey: string;
  totalExpectedWeeks: number;
  paidWeeksCount: number;
  arrearsWeeksCount: number;
  arrearsAmount: number;
  statuses: MatrixCell[];
}

export interface WeeklyPaymentMatrix {
  classId: string;
  startWeekKey?: string;
  endWeekKey?: string;
  weeks: WeeklyScheduleDoc[];
  members: MatrixMemberRow[];
}

export function sortSchedulesChronologically(schedules: WeeklyScheduleDoc[]): WeeklyScheduleDoc[] {
  return [...schedules].sort((a, b) => {
    const idxDiff = (a.weekIndex ?? 0) - (b.weekIndex ?? 0);
    if (idxDiff !== 0) return idxDiff;
    return String(a.weekKey || "").localeCompare(String(b.weekKey || ""));
  });
}

export function isScheduleDueForMember(
  schedule: WeeklyScheduleDoc,
  effectiveJoinedWeekKey: string
): boolean {
  if (!schedule || schedule.status === "upcoming") return false;
  if (!effectiveJoinedWeekKey) return true;
  return String(schedule.weekKey) >= effectiveJoinedWeekKey;
}

export function computeMemberArrearsFromData(params: {
  classId: string;
  member: MemberDoc;
  schedules: WeeklyScheduleDoc[];
  verifiedPayments: WeeklyPaymentDoc[];
  fallbackStartWeekKey?: string;
}): ArrearsCalculationResult {
  const { classId, member, schedules, verifiedPayments, fallbackStartWeekKey = "" } = params;
  const effectiveJoinedWeek = String(member.joinedWeekKey || fallbackStartWeekKey || "").trim();

  const dueSchedules = sortSchedulesChronologically(schedules).filter((sch) =>
    isScheduleDueForMember(sch, effectiveJoinedWeek)
  );

  // Sum verified payment amounts per weekKey so partial/split verified entries are aggregated cleanly.
  const paidByWeek = new Map<string, number>();
  for (const pay of verifiedPayments) {
    if (pay.memberId !== member.id) continue;
    if (String(pay.status).toLowerCase() !== "verified") continue;
    const prev = paidByWeek.get(pay.weekKey) ?? 0;
    const amt = Math.max(0, Number(pay.amountPaid || 0));
    paidByWeek.set(pay.weekKey, prev + amt);
  }

  let paidWeeksCount = 0;
  let arrearsAmount = 0;

  for (const sch of dueSchedules) {
    const amountDue = Math.max(0, Number(sch.amountDue || 0));
    const paidAmount = paidByWeek.get(sch.weekKey) ?? 0;
    if (paidAmount >= amountDue) {
      paidWeeksCount += 1;
    } else {
      arrearsAmount += Math.max(0, amountDue - paidAmount);
    }
  }

  const totalExpectedWeeks = dueSchedules.length;
  const arrearsWeeksCount = Math.max(0, totalExpectedWeeks - paidWeeksCount);

  return {
    classId,
    memberId: member.id,
    totalExpectedWeeks,
    paidWeeksCount,
    arrearsWeeksCount,
    arrearsAmount
  };
}

export function computeWeeklyPaymentMatrixFromData(params: {
  classId: string;
  members: MemberDoc[];
  schedules: WeeklyScheduleDoc[];
  payments: WeeklyPaymentDoc[];
  startWeekKey?: string;
  endWeekKey?: string;
  fallbackStartWeekKey?: string;
}): WeeklyPaymentMatrix {
  const {
    classId,
    members,
    schedules,
    payments,
    startWeekKey,
    endWeekKey,
    fallbackStartWeekKey = ""
  } = params;

  const orderedWeeks = sortSchedulesChronologically(schedules).filter((sch) => {
    if (startWeekKey && sch.weekKey < startWeekKey) return false;
    if (endWeekKey && sch.weekKey > endWeekKey) return false;
    return true;
  });

  // Group all payments by memberId + weekKey for fast matrix & arrears resolution
  const verifiedSumMap = new Map<string, number>();
  const latestRawStatusMap = new Map<string, string>();
  for (const pay of payments) {
    const key = `${pay.memberId}__${pay.weekKey}`;
    const normStatus = String(pay.status || "").toLowerCase();
    latestRawStatusMap.set(key, normStatus);
    if (normStatus === "verified") {
      verifiedSumMap.set(key, (verifiedSumMap.get(key) ?? 0) + Math.max(0, Number(pay.amountPaid || 0)));
    }
  }

  const sortedMembers = [...members].sort((a, b) =>
    String(a.name || "").localeCompare(String(b.name || ""), "id")
  );

  const matrixRows: MatrixMemberRow[] = sortedMembers.map((member) => {
    const effectiveJoinedWeek = String(member.joinedWeekKey || fallbackStartWeekKey || "").trim();
    const memberVerifiedPayments = payments.filter(
      (p) => p.memberId === member.id && String(p.status).toLowerCase() === "verified"
    );
    const arrears = computeMemberArrearsFromData({
      classId,
      member,
      schedules,
      verifiedPayments: memberVerifiedPayments,
      fallbackStartWeekKey
    });

    const statuses: MatrixCell[] = orderedWeeks.map((week) => {
      if (effectiveJoinedWeek && week.weekKey < effectiveJoinedWeek) {
        return {
          weekKey: week.weekKey,
          status: "not_applicable",
          amountDue: Math.max(0, Number(week.amountDue || 0)),
          amountPaid: 0
        };
      }

      const key = `${member.id}__${week.weekKey}`;
      const verifiedPaid = verifiedSumMap.get(key) ?? 0;
      const amountDue = Math.max(0, Number(week.amountDue || 0));
      const rawStatus = latestRawStatusMap.get(key);
      const isPaid = verifiedPaid >= amountDue && amountDue > 0;

      return {
        weekKey: week.weekKey,
        status: isPaid ? "paid" : "unpaid",
        amountDue,
        amountPaid: verifiedPaid,
        ...(rawStatus ? { rawPaymentStatus: rawStatus } : {})
      };
    });

    return {
      memberId: member.id,
      name: member.name,
      nim: member.nim || "",
      telegramUsername: member.telegramUsername || "",
      joinedWeekKey: effectiveJoinedWeek,
      totalExpectedWeeks: arrears.totalExpectedWeeks,
      paidWeeksCount: arrears.paidWeeksCount,
      arrearsWeeksCount: arrears.arrearsWeeksCount,
      arrearsAmount: arrears.arrearsAmount,
      statuses
    };
  });

  return {
    classId,
    ...(startWeekKey ? { startWeekKey } : {}),
    ...(endWeekKey ? { endWeekKey } : {}),
    weeks: orderedWeeks,
    members: matrixRows
  };
}
