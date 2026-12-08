import { FieldValue, Firestore } from "firebase-admin/firestore";
import {
  ArrearsCalculationResult,
  ClassDoc,
  MemberDoc,
  WeeklyPaymentDoc,
  WeeklyPaymentMatrix,
  WeeklyScheduleDoc,
  computeMemberArrearsFromData,
  computeWeeklyPaymentMatrixFromData
} from "./types";

export interface FirestoreLike {
  collection(path: string): any;
  runTransaction<T>(updateFunction: (tx: any) => Promise<T>): Promise<T>;
}

/**
 * Recalculates a single member's expected weeks, paid weeks, arrears weeks,
 * and total nominal arrears atomically inside a Firestore transaction.
 */
export async function recalculateMemberArrears(
  db: Firestore | FirestoreLike,
  classId: string,
  memberId: string,
  serverTimestampFactory: () => unknown = () => FieldValue.serverTimestamp()
): Promise<ArrearsCalculationResult | null> {
  if (!classId || !memberId) {
    throw new Error("classId and memberId are required.");
  }

  const classRef = db.collection("classes").doc(classId);
  const memberRef = classRef.collection("members").doc(memberId);
  const schedulesQuery = classRef.collection("weekly_schedules");
  const paymentsQuery = classRef
    .collection("payments")
    .where("memberId", "==", memberId)
    .where("status", "==", "verified");

  return db.runTransaction(async (tx: any) => {
    const [classSnap, memberSnap, schedulesSnap, paymentsSnap] = await Promise.all([
      tx.get(classRef),
      tx.get(memberRef),
      tx.get(schedulesQuery),
      tx.get(paymentsQuery)
    ]);

    if (!memberSnap.exists) {
      return null;
    }

    const classData = (classSnap.exists ? classSnap.data() : {}) as Partial<ClassDoc>;
    const memberData = memberSnap.data() as Omit<MemberDoc, "id">;
    const member: MemberDoc = { id: memberSnap.id, ...memberData };

    const schedules: WeeklyScheduleDoc[] = schedulesSnap.docs.map((doc: any) => {
      const data = doc.data() as Partial<WeeklyScheduleDoc>;
      return {
        weekKey: data.weekKey || doc.id,
        weekIndex: Number(data.weekIndex ?? 0),
        label: String(data.label || doc.id),
        amountDue: Number(data.amountDue ?? classData.defaultWeeklyAmount ?? 0),
        dueDate: String(data.dueDate || ""),
        status: String(data.status || "active")
      };
    });

    const verifiedPayments: WeeklyPaymentDoc[] = paymentsSnap.docs.map((doc: any) => {
      const data = doc.data() as WeeklyPaymentDoc;
      return {
        id: doc.id,
        memberId: data.memberId,
        weekKey: data.weekKey,
        amountPaid: Number(data.amountPaid ?? 0),
        method: String(data.method || ""),
        status: String(data.status || "")
      };
    });

    const result = computeMemberArrearsFromData({
      classId,
      member,
      schedules,
      verifiedPayments,
      fallbackStartWeekKey: classData.startWeekKey || ""
    });

    tx.update(memberRef, {
      totalExpectedWeeks: result.totalExpectedWeeks,
      paidWeeksCount: result.paidWeeksCount,
      arrearsWeeksCount: result.arrearsWeeksCount,
      arrearsAmount: result.arrearsAmount,
      lastSyncedAt: serverTimestampFactory()
    });

    return result;
  });
}

/**
 * Builds the chronological weekly dues matrix across all members for a class.
 */
export async function buildWeeklyPaymentMatrix(
  db: Firestore | FirestoreLike,
  classId: string,
  startWeekKey?: string,
  endWeekKey?: string
): Promise<WeeklyPaymentMatrix> {
  if (!classId) {
    throw new Error("classId is required.");
  }

  const classRef = db.collection("classes").doc(classId);
  const [classSnap, membersSnap, schedulesSnap, paymentsSnap] = await Promise.all([
    classRef.get(),
    classRef.collection("members").get(),
    classRef.collection("weekly_schedules").get(),
    classRef.collection("payments").get()
  ]);

  const classData = (classSnap.exists ? classSnap.data() : {}) as Partial<ClassDoc>;

  const members: MemberDoc[] = membersSnap.docs.map((doc: any) => ({
    id: doc.id,
    ...(doc.data() as Omit<MemberDoc, "id">)
  }));

  const schedules: WeeklyScheduleDoc[] = schedulesSnap.docs.map((doc: any) => {
    const data = doc.data() as Partial<WeeklyScheduleDoc>;
    return {
      weekKey: data.weekKey || doc.id,
      weekIndex: Number(data.weekIndex ?? 0),
      label: String(data.label || doc.id),
      amountDue: Number(data.amountDue ?? classData.defaultWeeklyAmount ?? 0),
      dueDate: String(data.dueDate || ""),
      status: String(data.status || "active")
    };
  });

  const payments: WeeklyPaymentDoc[] = paymentsSnap.docs.map((doc: any) => ({
    id: doc.id,
    ...(doc.data() as Omit<WeeklyPaymentDoc, "id">)
  }));

  return computeWeeklyPaymentMatrixFromData({
    classId,
    members,
    schedules,
    payments,
    startWeekKey,
    endWeekKey,
    fallbackStartWeekKey: classData.startWeekKey || ""
  });
}
