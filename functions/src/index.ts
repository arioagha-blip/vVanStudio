import { initializeApp, getApps } from "firebase-admin/app";
import { FieldValue, getFirestore } from "firebase-admin/firestore";
import { onDocumentWritten } from "firebase-functions/v2/firestore";
import { buildWeeklyPaymentMatrix, recalculateMemberArrears } from "./arrearsService";

export const FIRESTORE_DATABASE_ID =
  "ai-studio-android-kaskelas-f3a49f51-0a0a-4c83-ad93-1e2cf4f95293";

if (getApps().length === 0) {
  initializeApp();
}

const db = getFirestore(FIRESTORE_DATABASE_ID);

/**
 * Resolves memberId from either the post-write document, pre-write document (for deletes),
 * or deterministic paymentId format `{memberId}_{weekKey}`.
 */
export function extractMemberIdFromPaymentEvent(params: {
  paymentId: string;
  afterData?: Record<string, unknown>;
  beforeData?: Record<string, unknown>;
}): string | null {
  const fromAfter = params.afterData?.memberId;
  if (typeof fromAfter === "string" && fromAfter.trim()) return fromAfter.trim();

  const fromBefore = params.beforeData?.memberId;
  if (typeof fromBefore === "string" && fromBefore.trim()) return fromBefore.trim();

  // Handle period payment format (`periodId__memberId`) or weekly format (`memberId_weekKey`)
  if (params.paymentId.includes("__")) {
    const parts = params.paymentId.split("__");
    return parts[parts.length - 1] || null;
  }
  const lastUnderscore = params.paymentId.lastIndexOf("_");
  if (lastUnderscore > 0) {
    return params.paymentId.slice(0, lastUnderscore);
  }
  return null;
}

export function mapConfirmationStatusToMemberStatus(
  rawStatus: unknown
): "PENDING_VERIFICATION" | "PAID" | "UNPAID" | null {
  const s = String(rawStatus || "").toLowerCase().trim();
  if (s === "pending") return "PENDING_VERIFICATION";
  if (s === "verified" || s === "approved") return "PAID";
  if (s === "rejected") return "UNPAID";
  return null;
}

export async function syncSharedReportOnConfirmation(
  firestore: Pick<FirebaseFirestore.Firestore, "collection"> | any,
  afterData: Record<string, unknown> | undefined,
  timestampFactory: () => unknown = () => FieldValue.serverTimestamp()
): Promise<boolean> {
  if (!afterData) return false;
  const shareId = typeof afterData.shareId === "string" ? afterData.shareId.trim() : "";
  const classId = typeof afterData.classId === "string" ? afterData.classId.trim() : "";
  const memberId = typeof afterData.memberId === "string" ? afterData.memberId.trim() : "";
  const memberName = typeof afterData.memberName === "string" ? afterData.memberName.trim() : "";
  const periodId = typeof afterData.periodId === "string" ? afterData.periodId.trim() : "";
  const amount = Math.max(0, Number(afterData.amount || 0));
  const nextMemberStatus = mapConfirmationStatusToMemberStatus(afterData.status);

  if (!shareId || !nextMemberStatus) return false;

  const norm = (v: unknown) => String(v || "").trim().toLowerCase();
  const targetName = norm(memberName);
  let updatedSomething = false;

  // 1. Update public shared_reports/{shareId} membersSummary snapshot
  try {
    const reportRef = firestore.collection("shared_reports").doc(shareId);
    const reportSnap = await reportRef.get();
    if (reportSnap.exists) {
      const reportData = reportSnap.data() || {};
      const membersSummary = Array.isArray(reportData.membersSummary)
        ? [...reportData.membersSummary]
        : [];

      let changed = false;
      const updatedSummary = membersSummary.map((entry: Record<string, any>) => {
        const entryId = String(entry.memberId || "").trim();
        const entryName = norm(entry.memberName || entry.name);
        const entryPeriodId = String(entry.periodId || "").trim();

        const idMatches = Boolean(memberId && entryId && entryId === memberId);
        const nameMatches = Boolean(targetName && entryName && entryName === targetName);
        if (!idMatches && !nameMatches) return entry;

        if (periodId && entryPeriodId && entryPeriodId !== periodId) {
          return entry;
        }

        const currentStatus = String(entry.status || "UNPAID").toUpperCase();
        if (nextMemberStatus === "PENDING_VERIFICATION") {
          if (currentStatus === "PAID") return entry;
          changed = true;
          return { ...entry, status: "PENDING_VERIFICATION" };
        }
        if (nextMemberStatus === "PAID") {
          const prevPaid = Number(entry.paidAmount ?? entry.totalPaid ?? 0);
          const targetAmt = Number(entry.targetAmount ?? entry.totalTarget ?? reportData.defaultFee ?? amount);
          const nextPaid = Math.max(prevPaid, Math.min(targetAmt || prevPaid + amount, prevPaid + amount));
          const totalTarget = Number(entry.totalTarget ?? targetAmt);
          const nextArrears = Math.max(0, totalTarget - nextPaid);
          changed = true;
          return {
            ...entry,
            status: "PAID",
            paidAmount: nextPaid,
            totalPaid: Math.max(Number(entry.totalPaid ?? 0), nextPaid),
            arrearsAmount: nextArrears
          };
        }
        if (nextMemberStatus === "UNPAID" && currentStatus === "PENDING_VERIFICATION") {
          changed = true;
          return { ...entry, status: "UNPAID" };
        }
        return entry;
      });

      if (changed) {
        await reportRef.update({
          membersSummary: updatedSummary,
          updatedAt: timestampFactory()
        });
        updatedSomething = true;
      }
    }
  } catch (err) {
    console.error("Failed updating shared_reports on confirmation:", err);
  }

  // 2. Also mark live class payment as PENDING_VERIFICATION when confirmation is pending
  if (nextMemberStatus === "PENDING_VERIFICATION" && classId && memberId) {
    try {
      const paymentsCol = firestore.collection("classes").doc(classId).collection("payments");
      const querySnap = await paymentsCol.where("memberId", "==", memberId).get();
      for (const docSnap of querySnap.docs) {
        const pay = docSnap.data() || {};
        if (periodId && pay.periodId && String(pay.periodId) !== periodId) continue;
        if (String(pay.status || "").toUpperCase() === "UNPAID") {
          await paymentsCol.doc(docSnap.id).update({
            status: "PENDING_VERIFICATION",
            updatedAt: timestampFactory()
          });
          updatedSomething = true;
          break;
        }
      }
    } catch (err) {
      console.error("Failed marking class payment PENDING_VERIFICATION:", err);
    }
  }

  return updatedSomething;
}

/**
 * Firestore Trigger: automatically recalculates member arrears whenever a payment
 * document is created, updated (e.g., pending -> verified), or deleted.
 */
export const onPaymentWritten = onDocumentWritten(
  {
    document: "classes/{classId}/payments/{paymentId}",
    database: FIRESTORE_DATABASE_ID
  },
  async (event) => {
    const { classId, paymentId } = event.params;
    const afterData = event.data?.after.exists ? event.data.after.data() : undefined;
    const beforeData = event.data?.before.exists ? event.data.before.data() : undefined;

    const memberId = extractMemberIdFromPaymentEvent({
      paymentId,
      afterData,
      beforeData
    });

    // Only trigger weekly arrears recalculation when weekly schedules exist or weekKey is involved
    const hasWeekKey =
      typeof afterData?.weekKey === "string" || typeof beforeData?.weekKey === "string";
    if (!memberId || !hasWeekKey) {
      return null;
    }

    return recalculateMemberArrears(db, classId, memberId);
  }
);

/**
 * Firestore Trigger: syncs public QRIS confirmation status (`pending` / `verified` / `rejected`)
 * back into `shared_reports/{shareId}.membersSummary` and class payment status in real time.
 */
export const onPaymentConfirmationWritten = onDocumentWritten(
  {
    document: "payment_confirmations/{confirmationId}",
    database: FIRESTORE_DATABASE_ID
  },
  async (event) => {
    const afterData = event.data?.after.exists ? event.data.after.data() : undefined;
    return syncSharedReportOnConfirmation(db, afterData);
  }
);

export { recalculateMemberArrears, buildWeeklyPaymentMatrix };
export * from "./types";
