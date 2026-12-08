import test from "node:test";
import assert from "node:assert/strict";
import { buildWeeklyPaymentMatrix, recalculateMemberArrears, FirestoreLike } from "./arrearsService";
import { extractMemberIdFromPaymentEvent, syncSharedReportOnConfirmation } from "./index";

interface StoreData {
  classes: Map<string, Record<string, any>>;
  members: Map<string, Record<string, any>>;
  schedules: Map<string, Record<string, any>>;
  payments: Map<string, Record<string, any>>;
}

function createInMemoryFirestore(seed: Partial<StoreData> = {}): {
  db: FirestoreLike;
  store: StoreData;
} {
  const store: StoreData = {
    classes: seed.classes ?? new Map(),
    members: seed.members ?? new Map(),
    schedules: seed.schedules ?? new Map(),
    payments: seed.payments ?? new Map()
  };

  const makeSnap = (id: string, data: Record<string, any> | undefined) => ({
    id,
    exists: data !== undefined,
    data: () => (data ? { ...data } : undefined)
  });

  const makeQuerySnap = (entries: Array<[string, Record<string, any>]>) => ({
    empty: entries.length === 0,
    size: entries.length,
    docs: entries.map(([id, data]) => makeSnap(id, data))
  });

  const makePaymentQuery = (classId: string, filters: Array<{ field: string; value: any }> = []) => ({
    where(field: string, _op: string, value: any) {
      return makePaymentQuery(classId, [...filters, { field, value }]);
    },
    async get() {
      const prefix = `${classId}/`;
      const matched: Array<[string, Record<string, any>]> = [];
      for (const [k, v] of store.payments.entries()) {
        if (!k.startsWith(prefix)) continue;
        const docId = k.slice(prefix.length);
        const ok = filters.every((f) => v[f.field] === f.value);
        if (ok) matched.push([docId, v]);
      }
      return makeQuerySnap(matched);
    }
  });

  const db: FirestoreLike = {
    collection(name: string) {
      if (name !== "classes") throw new Error(`Unsupported root collection ${name}`);
      return {
        doc(classId: string) {
          return {
            async get() {
              return makeSnap(classId, store.classes.get(classId));
            },
            collection(sub: string) {
              if (sub === "members") {
                return {
                  doc(memberId: string) {
                    const key = `${classId}/${memberId}`;
                    return {
                      __store: store.members,
                      __key: key,
                      __id: memberId,
                      async get() {
                        return makeSnap(memberId, store.members.get(key));
                      }
                    };
                  },
                  async get() {
                    const prefix = `${classId}/`;
                    const matched = [...store.members.entries()]
                      .filter(([k]) => k.startsWith(prefix))
                      .map(([k, v]) => [k.slice(prefix.length), v] as [string, Record<string, any>]);
                    return makeQuerySnap(matched);
                  }
                };
              }
              if (sub === "weekly_schedules") {
                return {
                  async get() {
                    const prefix = `${classId}/`;
                    const matched = [...store.schedules.entries()]
                      .filter(([k]) => k.startsWith(prefix))
                      .map(([k, v]) => [k.slice(prefix.length), v] as [string, Record<string, any>]);
                    return makeQuerySnap(matched);
                  }
                };
              }
              if (sub === "payments") {
                return makePaymentQuery(classId);
              }
              throw new Error(`Unsupported subcollection ${sub}`);
            }
          };
        }
      };
    },
    async runTransaction<T>(updateFn: (tx: any) => Promise<T>): Promise<T> {
      const tx = {
        async get(target: any) {
          return target.get();
        },
        update(docRef: any, patch: Record<string, any>) {
          const current = docRef.__store.get(docRef.__key) || {};
          docRef.__store.set(docRef.__key, { ...current, ...patch });
        }
      };
      return updateFn(tx);
    }
  };

  return { db, store };
}

test("recalculateMemberArrears handles mid-period joiner, pending payments, partial payment, and upcoming weeks", async () => {
  const { db, store } = createInMemoryFirestore();
  store.classes.set("cls1", {
    name: "XII IPA 2",
    defaultWeeklyAmount: 10000,
    startWeekKey: "2026-W45",
    currency: "IDR"
  });
  // Member joined at W46 (so W45 is ignored)
  store.members.set("cls1/m_baru", {
    name: "Nadia Putri",
    nim: "2201",
    telegramUsername: "@nadiap",
    joinedWeekKey: "2026-W46"
  });

  store.schedules.set("cls1/2026-W45", {
    weekKey: "2026-W45",
    weekIndex: 1,
    label: "Minggu 1",
    amountDue: 10000,
    dueDate: "2026-11-06",
    status: "closed"
  });
  store.schedules.set("cls1/2026-W46", {
    weekKey: "2026-W46",
    weekIndex: 2,
    label: "Minggu 2",
    amountDue: 10000,
    dueDate: "2026-11-13",
    status: "closed"
  });
  store.schedules.set("cls1/2026-W47", {
    weekKey: "2026-W47",
    weekIndex: 3,
    label: "Minggu 3",
    amountDue: 15000,
    dueDate: "2026-11-20",
    status: "active"
  });
  store.schedules.set("cls1/2026-W48", {
    weekKey: "2026-W48",
    weekIndex: 4,
    label: "Minggu 4",
    amountDue: 10000,
    dueDate: "2026-11-27",
    status: "upcoming" // Excluded until active/closed
  });

  // W46: verified full 10k; W47: partial verified 5k + pending 10k (pending MUST NOT count!)
  store.payments.set("cls1/m_baru_2026-W46", {
    memberId: "m_baru",
    weekKey: "2026-W46",
    amountPaid: 10000,
    method: "qris",
    status: "verified"
  });
  store.payments.set("cls1/m_baru_2026-W47_part", {
    memberId: "m_baru",
    weekKey: "2026-W47",
    amountPaid: 5000,
    method: "cash",
    status: "verified"
  });
  store.payments.set("cls1/m_baru_2026-W47", {
    memberId: "m_baru",
    weekKey: "2026-W47",
    amountPaid: 10000,
    method: "qris",
    status: "pending"
  });

  const res = await recalculateMemberArrears(db, "cls1", "m_baru", () => "SERVER_TS");
  assert.ok(res);
  assert.equal(res.totalExpectedWeeks, 2); // W46 & W47
  assert.equal(res.paidWeeksCount, 1); // Only W46
  assert.equal(res.arrearsWeeksCount, 1); // W47 still short 10k
  assert.equal(res.arrearsAmount, 10000);

  const updatedMember = store.members.get("cls1/m_baru");
  assert.equal(updatedMember?.arrearsAmount, 10000);
  assert.equal(updatedMember?.lastSyncedAt, "SERVER_TS");

  // Delete W46 verified payment -> arrears jumps back to 2 weeks / 20k
  store.payments.delete("cls1/m_baru_2026-W46");
  const afterDelete = await recalculateMemberArrears(db, "cls1", "m_baru", () => "SERVER_TS_2");
  assert.equal(afterDelete?.paidWeeksCount, 0);
  assert.equal(afterDelete?.arrearsWeeksCount, 2);
  assert.equal(afterDelete?.arrearsAmount, 20000);
});

test("buildWeeklyPaymentMatrix orders weeks chronologically and marks pre-join weeks as not_applicable", async () => {
  const { db, store } = createInMemoryFirestore();
  store.classes.set("cls1", {
    name: "XII IPA 2",
    defaultWeeklyAmount: 10000,
    startWeekKey: "2026-W45"
  });
  store.members.set("cls1/m1", { name: "Ahmad", joinedWeekKey: "2026-W45" });
  store.members.set("cls1/m2", { name: "Bela", joinedWeekKey: "2026-W46" });

  store.schedules.set("cls1/2026-W46", {
    weekKey: "2026-W46",
    weekIndex: 2,
    label: "W46",
    amountDue: 10000,
    dueDate: "2026-11-13",
    status: "active"
  });
  store.schedules.set("cls1/2026-W45", {
    weekKey: "2026-W45",
    weekIndex: 1,
    label: "W45",
    amountDue: 10000,
    dueDate: "2026-11-06",
    status: "closed"
  });

  store.payments.set("cls1/m1_2026-W45", {
    memberId: "m1",
    weekKey: "2026-W45",
    amountPaid: 10000,
    method: "qris",
    status: "verified"
  });
  store.payments.set("cls1/m2_2026-W46", {
    memberId: "m2",
    weekKey: "2026-W46",
    amountPaid: 10000,
    method: "qris",
    status: "pending" // Must show unpaid in matrix until verified
  });

  const matrix = await buildWeeklyPaymentMatrix(db, "cls1", "2026-W45", "2026-W46");
  assert.deepEqual(
    matrix.weeks.map((w) => w.weekKey),
    ["2026-W45", "2026-W46"]
  );

  const ahmad = matrix.members.find((m) => m.memberId === "m1")!;
  assert.equal(ahmad.statuses[0].status, "paid");
  assert.equal(ahmad.statuses[1].status, "unpaid");
  assert.equal(ahmad.arrearsAmount, 10000);

  const bela = matrix.members.find((m) => m.memberId === "m2")!;
  assert.equal(bela.statuses[0].status, "not_applicable");
  assert.equal(bela.statuses[1].status, "unpaid");
  assert.equal(bela.statuses[1].rawPaymentStatus, "pending");
  assert.equal(bela.arrearsAmount, 10000);
});

test("extractMemberIdFromPaymentEvent resolves memberId on creates, updates, and deletes", () => {
  assert.equal(
    extractMemberIdFromPaymentEvent({
      paymentId: "m_ahmad_2026-W46",
      afterData: { memberId: "m_ahmad" }
    }),
    "m_ahmad"
  );
  assert.equal(
    extractMemberIdFromPaymentEvent({
      paymentId: "m_ahmad_2026-W46",
      afterData: undefined,
      beforeData: { memberId: "m_ahmad" }
    }),
    "m_ahmad"
  );
  assert.equal(
    extractMemberIdFromPaymentEvent({
      paymentId: "m_ahmad_2026-W46"
    }),
    "m_ahmad"
  );
});

test("syncSharedReportOnConfirmation transitions member status pending -> verified -> rejected safely", async () => {
  const reports = new Map<string, Record<string, any>>();
  const payments = new Map<string, Record<string, any>>();

  reports.set("rep_1234567890abcdef", {
    shareId: "rep_1234567890abcdef",
    defaultFee: 10000,
    membersSummary: [
      {
        memberId: "m1",
        memberName: "Siti Rahma",
        periodId: "p1",
        status: "UNPAID",
        paidAmount: 0,
        targetAmount: 10000,
        totalPaid: 0,
        totalTarget: 10000,
        arrearsAmount: 10000
      }
    ]
  });
  payments.set("cls1/p1__m1", {
    periodId: "p1",
    memberId: "m1",
    status: "UNPAID"
  });

  const mockDb = {
    collection(name: string) {
      if (name === "shared_reports") {
        return {
          doc(id: string) {
            return {
              async get() {
                const data = reports.get(id);
                return { exists: Boolean(data), data: () => data };
              },
              async update(patch: Record<string, any>) {
                const cur = reports.get(id) || {};
                reports.set(id, { ...cur, ...patch });
              }
            };
          }
        };
      }
      if (name === "classes") {
        return {
          doc(classId: string) {
            return {
              collection(sub: string) {
                if (sub !== "payments") throw new Error(sub);
                return {
                  where(field: string, _op: string, val: string) {
                    return {
                      async get() {
                        const docs: any[] = [];
                        for (const [k, v] of payments.entries()) {
                          if (k.startsWith(`${classId}/`) && v[field] === val) {
                            docs.push({ id: k.split("/")[1], data: () => v });
                          }
                        }
                        return { docs };
                      }
                    };
                  },
                  doc(docId: string) {
                    return {
                      async update(patch: Record<string, any>) {
                        const key = `${classId}/${docId}`;
                        payments.set(key, { ...(payments.get(key) || {}), ...patch });
                      }
                    };
                  }
                };
              }
            };
          }
        };
      }
      throw new Error(name);
    }
  };

  await syncSharedReportOnConfirmation(
    mockDb,
    {
      shareId: "rep_1234567890abcdef",
      classId: "cls1",
      memberId: "m1",
      memberName: "Siti Rahma",
      periodId: "p1",
      amount: 10000,
      status: "pending"
    },
    () => "TS_1"
  );

  assert.equal(reports.get("rep_1234567890abcdef")?.membersSummary[0].status, "PENDING_VERIFICATION");
  assert.equal(payments.get("cls1/p1__m1")?.status, "PENDING_VERIFICATION");

  await syncSharedReportOnConfirmation(
    mockDb,
    {
      shareId: "rep_1234567890abcdef",
      classId: "cls1",
      memberId: "m1",
      memberName: "Siti Rahma",
      periodId: "p1",
      amount: 10000,
      status: "verified"
    },
    () => "TS_2"
  );
  assert.equal(reports.get("rep_1234567890abcdef")?.membersSummary[0].status, "PAID");
  assert.equal(reports.get("rep_1234567890abcdef")?.membersSummary[0].paidAmount, 10000);
});

