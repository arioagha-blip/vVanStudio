const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const TREASURER_UID = "treasurer_uid_1";
const MEMBER_UID = "member_uid_2";
const OUTSIDER_UID = "outsider_uid_3";
const CLASS_ID = "cls_xiipa2";
const CLASS_CODE = "XIIPA2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

async function seedClassAndPeriod() {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("classes").doc(CLASS_ID).set({
      name: "XII IPA 2",
      classCode: CLASS_CODE,
      treasurerUid: TREASURER_UID,
      treasurerName: "Raka Pratama",
      merchantName: "Kas XII IPA 2",
      defaultFee: 10000,
      memberUids: [TREASURER_UID, MEMBER_UID],
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("classCodes").doc(CLASS_CODE).set({
      classId: CLASS_ID,
      className: "XII IPA 2",
      treasurerUid: TREASURER_UID,
      createdAt: now,
    });
    await db.collection("classes").doc(CLASS_ID).collection("periods").doc("p1").set({
      title: "Minggu 1",
      type: "ROUTINE",
      targetAmount: 10000,
      dueDateLabel: "Jumat, 4 Des",
      status: "ACTIVE",
      treasurerUid: TREASURER_UID,
      memberUids: [TREASURER_UID, MEMBER_UID],
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("classes").doc(CLASS_ID).collection("members").doc("m1").set({
      name: "Siti Rahma",
      studentNumber: "01",
      treasurerUid: TREASURER_UID,
      memberUids: [TREASURER_UID, MEMBER_UID],
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("classes").doc(CLASS_ID).collection("payments").doc("p1__m1").set({
      periodId: "p1",
      memberId: "m1",
      memberName: "Siti Rahma",
      targetAmount: 10000,
      paidAmount: 0,
      status: "UNPAID",
      method: "NONE",
      paidAtLabel: "-",
      treasurerUid: TREASURER_UID,
      memberUids: [TREASURER_UID, MEMBER_UID],
      createdAt: now,
      updatedAt: now,
    });
  });
}

test("Unauthenticated users cannot list classes or classCodes, and cannot read private QRIS proof images", async () => {
  await seedClassAndPeriod();
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("classes").where("memberUids", "array-contains", TREASURER_UID).get());
  await assertFails(unauth.collection("classes").get());
  await assertFails(unauth.collection("classCodes").get());
  await assertFails(unauth.collection("classes").doc(CLASS_ID).collection("qrisSubmissions").get());
});

test("Treasurer can atomically create class + lookup code + initial period, members, and payments in one WriteBatch", async () => {
  const treasDb = testEnv.authenticatedContext(TREASURER_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const classRef = treasDb.collection("classes").doc("cls_new");
  const batch = treasDb.batch();
  batch.set(classRef, {
    name: "XI IPS 1",
    classCode: "XIIPS1",
    treasurerUid: TREASURER_UID,
    treasurerName: "Budi",
    merchantName: "Kas XI IPS 1",
    qrisImageBase64: "dGVzdF9xcmlzX2dhbGxlcnk=",
    defaultFee: 15000,
    memberUids: [TREASURER_UID],
    createdAt: now,
    updatedAt: now,
  });
  batch.set(treasDb.collection("classCodes").doc("XIIPS1"), {
    classId: "cls_new",
    className: "XI IPS 1",
    treasurerUid: TREASURER_UID,
    createdAt: now,
  });
  batch.set(classRef.collection("periods").doc("p_minggu_1"), {
    title: "Kas Minggu 1",
    type: "ROUTINE",
    targetAmount: 15000,
    dueDateLabel: "28 Nov 2026",
    status: "ACTIVE",
    treasurerUid: TREASURER_UID,
    memberUids: [TREASURER_UID],
    createdAt: now,
    updatedAt: now,
  });
  batch.set(classRef.collection("members").doc("m_1"), {
    name: "Andi Saputra",
    studentNumber: "01",
    treasurerUid: TREASURER_UID,
    memberUids: [TREASURER_UID],
    createdAt: now,
    updatedAt: now,
  });
  batch.set(classRef.collection("payments").doc("p_minggu_1__m_1"), {
    periodId: "p_minggu_1",
    memberId: "m_1",
    memberName: "Andi Saputra",
    targetAmount: 15000,
    paidAmount: 0,
    status: "UNPAID",
    method: "NONE",
    paidAtLabel: "-",
    treasurerUid: TREASURER_UID,
    memberUids: [TREASURER_UID],
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Subsequent batch after parent class already exists (createPeriod / addMember parity)
  const t2 = new Date(Date.now() - 1000);
  const batch2 = treasDb.batch();
  batch2.set(classRef.collection("members").doc("m_2"), {
    name: "Citra Lestari",
    studentNumber: "02",
    treasurerUid: TREASURER_UID,
    memberUids: [TREASURER_UID],
    createdAt: t2,
    updatedAt: t2,
  });
  batch2.set(classRef.collection("payments").doc("p_minggu_1__m_2"), {
    periodId: "p_minggu_1",
    memberId: "m_2",
    memberName: "Citra Lestari",
    targetAmount: 15000,
    paidAmount: 0,
    status: "UNPAID",
    method: "NONE",
    paidAtLabel: "-",
    treasurerUid: TREASURER_UID,
    memberUids: [TREASURER_UID],
    createdAt: t2,
    updatedAt: t2,
  });
  await assertSucceeds(batch2.commit());

  await assertSucceeds(treasDb.collection("classes").where("memberUids", "array-contains", TREASURER_UID).get());
  // Unfiltered list query must fail
  await assertFails(treasDb.collection("classes").get());
  // Listing classCodes must fail
  await assertFails(treasDb.collection("classCodes").get());

  // Outsider cannot bind a classCode to treasurer's class or inject subcollection docs
  await assertFails(
    outsiderDb.collection("classCodes").doc("FAKE99").set({
      classId: "cls_new",
      className: "Fake",
      treasurerUid: OUTSIDER_UID,
      createdAt: t2,
    })
  );
  await assertFails(
    outsiderDb.collection("classes").doc("cls_new").collection("periods").doc("p_fake").set({
      title: "Fake Period",
      type: "ROUTINE",
      targetAmount: 15000,
      dueDateLabel: "28 Nov 2026",
      status: "ACTIVE",
      treasurerUid: OUTSIDER_UID,
      memberUids: [OUTSIDER_UID],
      createdAt: t2,
      updatedAt: t2,
    })
  );
});

test("Class member can read class data and submit QRIS proof, but cannot approve or record cash or create expenses", async () => {
  await seedClassAndPeriod();
  const memberDb = testEnv.authenticatedContext(MEMBER_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Allowed reads matching Kotlin queries
  await assertSucceeds(
    memberDb.collection("classes").doc(CLASS_ID).collection("periods")
      .where("memberUids", "array-contains", MEMBER_UID).get()
  );
  await assertSucceeds(
    memberDb.collection("classes").doc(CLASS_ID).collection("payments")
      .where("memberUids", "array-contains", MEMBER_UID).get()
  );

  // Member submits QRIS proof
  await assertSucceeds(
    memberDb.collection("classes").doc(CLASS_ID).collection("qrisSubmissions").doc("sub1").set({
      periodId: "p1",
      memberId: "m1",
      memberName: "Siti Rahma",
      submittedByUid: MEMBER_UID,
      amount: 10000,
      note: "Transfer via Dana",
      proofImageBase64: "dGVzdF9pbWFnZV9kYXRh",
      status: "PENDING",
      treasurerUid: TREASURER_UID,
      memberUids: [TREASURER_UID, MEMBER_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Member can mark payment PENDING_VERIFICATION without changing paidAmount or method
  await assertSucceeds(
    memberDb.collection("classes").doc(CLASS_ID).collection("payments").doc("p1__m1").update({
      status: "PENDING_VERIFICATION",
      updatedAt: now,
    })
  );

  // Member CANNOT self-approve payment or set PAID / paidAmount
  await assertFails(
    memberDb.collection("classes").doc(CLASS_ID).collection("payments").doc("p1__m1").update({
      status: "PAID",
      paidAmount: 10000,
      method: "QRIS",
      updatedAt: now,
    })
  );

  // Member CANNOT approve QRIS submission
  await assertFails(
    memberDb.collection("classes").doc(CLASS_ID).collection("qrisSubmissions").doc("sub1").update({
      status: "APPROVED",
      updatedAt: now,
    })
  );

  // Member CANNOT create expense or alter QRIS settings
  await assertFails(
    memberDb.collection("classes").doc(CLASS_ID).collection("expenses").doc("exp1").set({
      periodId: "p1",
      title: "Spidol",
      category: "ATK",
      amount: 12000,
      dateLabel: "28 Nov",
      recordedByUid: MEMBER_UID,
      treasurerUid: TREASURER_UID,
      memberUids: [TREASURER_UID, MEMBER_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    memberDb.collection("classes").doc(CLASS_ID).update({
      merchantName: "Fake Merchant",
      updatedAt: now,
    })
  );
});

test("Treasurer can approve QRIS once (terminal state locked), record cash, and record expenses", async () => {
  await seedClassAndPeriod();
  const memberDb = testEnv.authenticatedContext(MEMBER_UID).firestore();
  const treasDb = testEnv.authenticatedContext(TREASURER_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    memberDb.collection("classes").doc(CLASS_ID).collection("qrisSubmissions").doc("sub1").set({
      periodId: "p1",
      memberId: "m1",
      memberName: "Siti Rahma",
      submittedByUid: MEMBER_UID,
      amount: 10000,
      proofImageBase64: "dGVzdF9pbWFnZV9kYXRh",
      status: "PENDING",
      treasurerUid: TREASURER_UID,
      memberUids: [TREASURER_UID, MEMBER_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Treasurer approves submission
  await assertSucceeds(
    treasDb.collection("classes").doc(CLASS_ID).collection("qrisSubmissions").doc("sub1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal state lock: cannot re-flip APPROVED -> REJECTED
  await assertFails(
    treasDb.collection("classes").doc(CLASS_ID).collection("qrisSubmissions").doc("sub1").update({
      status: "REJECTED",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Treasurer updates payment as PAID
  await assertSucceeds(
    treasDb.collection("classes").doc(CLASS_ID).collection("payments").doc("p1__m1").update({
      paidAmount: 10000,
      status: "PAID",
      method: "QRIS",
      paidAtLabel: "28 Nov 2026",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Treasurer records expense
  await assertSucceeds(
    treasDb.collection("classes").doc(CLASS_ID).collection("expenses").doc("exp1").set({
      periodId: "p1",
      title: "Spidol Papan Tulis",
      category: "Perlengkapan",
      amount: 15000,
      dateLabel: "28 Nov 2026",
      recordedByUid: TREASURER_UID,
      treasurerUid: TREASURER_UID,
      memberUids: [TREASURER_UID, MEMBER_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Outsider cannot read private class data or hijack treasurerUid, but can join via classCode append", async () => {
  await seedClassAndPeriod();
  const treasDb = testEnv.authenticatedContext(TREASURER_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    treasDb.collection("classes").doc(CLASS_ID).update({
      monitorEnabled: false,
      updatedAt: now,
    })
  );
  await assertFails(outsiderDb.collection("classes").doc(CLASS_ID).get());
  await assertSucceeds(outsiderDb.collection("classCodes").doc(CLASS_CODE).get());

  // Outsider cannot hijack treasurerUid
  await assertFails(
    outsiderDb.collection("classes").doc(CLASS_ID).update({
      treasurerUid: OUTSIDER_UID,
      memberUids: [TREASURER_UID, MEMBER_UID, OUTSIDER_UID],
      updatedAt: now,
    })
  );

  // Outsider can append ONLY their own UID to memberUids
  await assertSucceeds(
    outsiderDb.collection("classes").doc(CLASS_ID).update({
      memberUids: [TREASURER_UID, MEMBER_UID, OUTSIDER_UID],
      updatedAt: now,
    })
  );
});

test("Partial QRIS installment updates payment status incrementally and reaches PAID on second approval", async () => {
  await seedClassAndPeriod();
  const memberDb = testEnv.authenticatedContext(MEMBER_UID).firestore();
  const treasDb = testEnv.authenticatedContext(TREASURER_UID).firestore();
  const t1 = new Date(Date.now() - 2000);

  // First partial installment submission (Rp 4.000 of Rp 10.000)
  await assertSucceeds(
    memberDb.collection("classes").doc(CLASS_ID).collection("qrisSubmissions").doc("sub_part1").set({
      periodId: "p1",
      memberId: "m1",
      memberName: "Siti Rahma",
      submittedByUid: MEMBER_UID,
      amount: 4000,
      proofImageBase64: "dGVzdF9wYXJ0XzE=",
      status: "PENDING",
      treasurerUid: TREASURER_UID,
      memberUids: [TREASURER_UID, MEMBER_UID],
      createdAt: t1,
      updatedAt: t1,
    })
  );

  // Treasurer approves first installment -> paidAmount=4000, status remains UNPAID
  await assertSucceeds(
    treasDb.collection("classes").doc(CLASS_ID).collection("qrisSubmissions").doc("sub_part1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 1500),
    })
  );
  await assertSucceeds(
    treasDb.collection("classes").doc(CLASS_ID).collection("payments").doc("p1__m1").update({
      paidAmount: 4000,
      status: "UNPAID",
      method: "QRIS",
      paidAtLabel: "28 Nov 2026",
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Second installment submission (Rp 6.000) completes target Rp 10.000
  const t2 = new Date(Date.now() - 1000);
  await assertSucceeds(
    memberDb.collection("classes").doc(CLASS_ID).collection("qrisSubmissions").doc("sub_part2").set({
      periodId: "p1",
      memberId: "m1",
      memberName: "Siti Rahma",
      submittedByUid: MEMBER_UID,
      amount: 6000,
      proofImageBase64: "dGVzdF9wYXJ0XzI=",
      status: "PENDING",
      treasurerUid: TREASURER_UID,
      memberUids: [TREASURER_UID, MEMBER_UID],
      createdAt: t2,
      updatedAt: t2,
    })
  );

  await assertSucceeds(
    treasDb.collection("classes").doc(CLASS_ID).collection("payments").doc("p1__m1").update({
      paidAmount: 10000,
      status: "PAID",
      method: "QRIS",
      paidAtLabel: "28 Nov 2026",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-class isolation prevents member of Class A from reading or writing Class B", async () => {
  await seedClassAndPeriod();
  const OTHER_CLASS = "cls_xiips1";
  const OTHER_TREASURER = "other_treasurer_uid";
  const now = new Date(Date.now() - 3000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("classes").doc(OTHER_CLASS).set({
      name: "XII IPS 1",
      classCode: "XIIPS1",
      treasurerUid: OTHER_TREASURER,
      treasurerName: "Budi",
      merchantName: "Kas XII IPS 1",
      monitorEnabled: false,
      defaultFee: 15000,
      memberUids: [OTHER_TREASURER],
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("classes").doc(OTHER_CLASS).collection("periods").doc("p_other").set({
      title: "Minggu 1",
      type: "ROUTINE",
      targetAmount: 15000,
      dueDateLabel: "Jumat",
      status: "ACTIVE",
      treasurerUid: OTHER_TREASURER,
      memberUids: [OTHER_TREASURER],
      createdAt: now,
      updatedAt: now,
    });
  });

  const assert = require("node:assert/strict");
  const memberADb = testEnv.authenticatedContext(MEMBER_UID).firestore();
  await assertFails(memberADb.collection("classes").doc(OTHER_CLASS).get());
  await assertFails(memberADb.collection("classes").doc(OTHER_CLASS).collection("periods").doc("p_other").get());
  await assertFails(
    memberADb.collection("classes").doc(OTHER_CLASS).collection("periods")
      .where("memberUids", "array-contains", OTHER_TREASURER).get()
  );
  // Self-filtered query succeeds but leaks 0 documents from Class B
  const ownScopedSnap = await assertSucceeds(
    memberADb.collection("classes").doc(OTHER_CLASS).collection("periods")
      .where("memberUids", "array-contains", MEMBER_UID).get()
  );
  assert.equal(ownScopedSnap.empty, true);
  // Member A cannot submit QRIS proof into Class B
  await assertFails(
    memberADb.collection("classes").doc(OTHER_CLASS).collection("qrisSubmissions").doc("sub_cross").set({
      periodId: "p_other",
      memberId: "m1",
      memberName: "Siti Rahma",
      submittedByUid: MEMBER_UID,
      amount: 15000,
      proofImageBase64: "dGVzdF9jcm9zcw==",
      status: "PENDING",
      treasurerUid: OTHER_TREASURER,
      memberUids: [OTHER_TREASURER],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Payload validation rejects invalid amounts and oversized Base64 proofs", async () => {
  await seedClassAndPeriod();
  const memberDb = testEnv.authenticatedContext(MEMBER_UID).firestore();
  const treasDb = testEnv.authenticatedContext(TREASURER_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Zero amount QRIS submission rejected
  await assertFails(
    memberDb.collection("classes").doc(CLASS_ID).collection("qrisSubmissions").doc("sub_zero").set({
      periodId: "p1",
      memberId: "m1",
      memberName: "Siti Rahma",
      submittedByUid: MEMBER_UID,
      amount: 0,
      proofImageBase64: "dGVzdF9pbWFnZV9kYXRh",
      status: "PENDING",
      treasurerUid: TREASURER_UID,
      memberUids: [TREASURER_UID, MEMBER_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Oversized proof > 350,000 chars rejected
  await assertFails(
    memberDb.collection("classes").doc(CLASS_ID).collection("qrisSubmissions").doc("sub_huge").set({
      periodId: "p1",
      memberId: "m1",
      memberName: "Siti Rahma",
      submittedByUid: MEMBER_UID,
      amount: 10000,
      proofImageBase64: "a".repeat(350001),
      status: "PENDING",
      treasurerUid: TREASURER_UID,
      memberUids: [TREASURER_UID, MEMBER_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Negative expense rejected
  await assertFails(
    treasDb.collection("classes").doc(CLASS_ID).collection("expenses").doc("exp_bad").set({
      periodId: "p1",
      title: "Spidol",
      category: "ATK",
      amount: -5000,
      dateLabel: "28 Nov 2026",
      recordedByUid: TREASURER_UID,
      treasurerUid: TREASURER_UID,
      memberUids: [TREASURER_UID, MEMBER_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Web Monitor guest can read active class data via exact code and submit PENDING QRIS proof without login, but cannot tamper balances or read other proofs", async () => {
  await seedClassAndPeriod();
  const unauth = testEnv.unauthenticatedContext().firestore();
  const treasDb = testEnv.authenticatedContext(TREASURER_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Lookup by exact classCode & read transparency data succeeds
  await assertSucceeds(unauth.collection("classCodes").doc(CLASS_CODE).get());
  await assertSucceeds(unauth.collection("classes").doc(CLASS_ID).get());
  await assertSucceeds(unauth.collection("classes").doc(CLASS_ID).collection("periods").get());
  await assertSucceeds(unauth.collection("classes").doc(CLASS_ID).collection("members").get());
  await assertSucceeds(unauth.collection("classes").doc(CLASS_ID).collection("payments").get());
  await assertSucceeds(unauth.collection("classes").doc(CLASS_ID).collection("expenses").get());

  // Web guest submits PENDING QRIS proof in an atomic batch
  const batch = unauth.batch();
  batch.set(unauth.collection("classes").doc(CLASS_ID).collection("qrisSubmissions").doc("sub_web_1"), {
    periodId: "p1",
    memberId: "m1",
    memberName: "Siti Rahma",
    submittedByUid: "web_guest",
    amount: 10000,
    note: "Transfer via Web Monitor",
    proofImageBase64: "dGVzdF93ZWJfcHJvb2Y=",
    status: "PENDING",
    treasurerUid: TREASURER_UID,
    memberUids: [TREASURER_UID, MEMBER_UID],
    createdAt: now,
    updatedAt: now,
  });
  batch.update(unauth.collection("classes").doc(CLASS_ID).collection("payments").doc("p1__m1"), {
    status: "PENDING_VERIFICATION",
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Web guest CANNOT read transfer proofs, self-approve PAID, alter paidAmount, or fake member/period IDs
  await assertFails(unauth.collection("classes").doc(CLASS_ID).collection("qrisSubmissions").doc("sub_web_1").get());
  await assertFails(unauth.collection("classes").doc(CLASS_ID).collection("qrisSubmissions").get());
  await assertFails(
    unauth.collection("classes").doc(CLASS_ID).collection("payments").doc("p1__m1").update({
      status: "PAID",
      paidAmount: 10000,
      updatedAt: now,
    })
  );
  await assertFails(
    unauth.collection("classes").doc(CLASS_ID).collection("qrisSubmissions").doc("sub_web_fake").set({
      periodId: "p1",
      memberId: "m_nonexistent",
      memberName: "Fake",
      submittedByUid: "web_guest",
      amount: 10000,
      proofImageBase64: "dGVzdF93ZWJfcHJvb2Y=",
      status: "PENDING",
      treasurerUid: TREASURER_UID,
      memberUids: [TREASURER_UID, MEMBER_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Treasurer disables monitorEnabled -> unauthenticated reads and writes are immediately denied
  await assertSucceeds(
    treasDb.collection("classes").doc(CLASS_ID).update({
      monitorEnabled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(unauth.collection("classes").doc(CLASS_ID).get());
  await assertFails(unauth.collection("classes").doc(CLASS_ID).collection("payments").get());
});

test("Shared reports allow single-doc get when active, block mass list, and allow public pending payment_confirmations only without update or delete", async () => {
  await seedClassAndPeriod();
  const treasDb = testEnv.authenticatedContext(TREASURER_UID).firestore();
  const unauth = testEnv.unauthenticatedContext().firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const SHARE_ID = "rep_xiipa2_9a8b7c6d5e4f";

  // Treasurer creates shared_report snapshot (>=16 chars)
  await assertSucceeds(
    treasDb.collection("shared_reports").doc(SHARE_ID).set({
      shareId: SHARE_ID,
      classId: CLASS_ID,
      className: "XII IPA 2",
      classCode: CLASS_CODE,
      treasurerUid: TREASURER_UID,
      treasurerName: "Raka Pratama",
      merchantName: "Kas XII IPA 2",
      qrisImageBase64: "dGVzdF9xcmlzX2Zyb21fdHJlYXN1cmVy",
      periodTitle: "Desember 2026",
      defaultFee: 10000,
      totalIncome: 80000,
      totalExpense: 25000,
      netBalance: 55000,
      isActive: true,
      membersSummary: [{ memberId: "m1", name: "Siti Rahma", status: "UNPAID" }],
      transactionsSummary: [{ id: "tx1", title: "Spidol", amount: 25000, kind: "EXPENSE" }],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Public single-document get succeeds when active
  await assertSucceeds(unauth.collection("shared_reports").doc(SHARE_ID).get());
  // Public & outsider mass listing MUST fail
  await assertFails(unauth.collection("shared_reports").get());
  await assertFails(outsiderDb.collection("shared_reports").get());

  // Public student creates a pending payment_confirmation referencing the active shared_report
  await assertSucceeds(
    unauth.collection("payment_confirmations").doc("conf_web_1").set({
      shareId: SHARE_ID,
      classId: CLASS_ID,
      treasurerUid: TREASURER_UID,
      memberId: "m1",
      memberName: "Siti Rahma",
      periodId: "p1",
      periodTitle: "Minggu 1",
      amount: 10000,
      note: "Transfer QRIS Mandiri",
      proofImageBase64: "dGVzdF9idWt0aV9xcl9wcm9vZg==",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Public cannot read, list, update, or delete payment_confirmations
  await assertFails(unauth.collection("payment_confirmations").doc("conf_web_1").get());
  await assertFails(unauth.collection("payment_confirmations").get());
  await assertFails(
    unauth.collection("payment_confirmations").doc("conf_web_1").update({
      status: "verified",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(unauth.collection("payment_confirmations").doc("conf_web_1").delete());

  // Public cannot forge status == verified on create
  await assertFails(
    unauth.collection("payment_confirmations").doc("conf_web_forged").set({
      shareId: SHARE_ID,
      classId: CLASS_ID,
      treasurerUid: TREASURER_UID,
      memberName: "Attacker",
      amount: 10000,
      status: "verified",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Treasurer can list and verify the confirmation once
  await assertSucceeds(
    treasDb.collection("payment_confirmations").where("treasurerUid", "==", TREASURER_UID).get()
  );
  await assertSucceeds(
    treasDb.collection("payment_confirmations").doc("conf_web_1").update({
      status: "verified",
      verifiedByUid: TREASURER_UID,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Treasurer closes the shared link (isActive: false) -> public get AND public confirmation create are denied
  await assertSucceeds(
    treasDb.collection("shared_reports").doc(SHARE_ID).update({
      isActive: false,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(unauth.collection("shared_reports").doc(SHARE_ID).get());
  await assertFails(
    unauth.collection("payment_confirmations").doc("conf_web_closed").set({
      shareId: SHARE_ID,
      classId: CLASS_ID,
      treasurerUid: TREASURER_UID,
      memberName: "Siti Rahma",
      amount: 10000,
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Treasurer can manage weekly_schedules and deterministic weekly payments", async () => {
  await seedClassAndPeriod();
  const treasDb = testEnv.authenticatedContext(TREASURER_UID).firestore();
  const memberDb = testEnv.authenticatedContext(MEMBER_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    treasDb.collection("classes").doc(CLASS_ID).collection("weekly_schedules").doc("2026-W48").set({
      weekKey: "2026-W48",
      weekIndex: 1,
      label: "Minggu 1 (Des)",
      amountDue: 10000,
      dueDate: "2026-12-04",
      status: "active",
      treasurerUid: TREASURER_UID,
      memberUids: [TREASURER_UID, MEMBER_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    treasDb.collection("classes").doc(CLASS_ID).collection("payments").doc("m1_2026-W48").set({
      memberId: "m1",
      weekKey: "2026-W48",
      amountPaid: 10000,
      method: "qris",
      status: "verified",
      paidAt: now,
      verifiedBy: TREASURER_UID,
      treasurerUid: TREASURER_UID,
      memberUids: [TREASURER_UID, MEMBER_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Member cannot write or tamper weekly_schedules
  await assertFails(
    memberDb.collection("classes").doc(CLASS_ID).collection("weekly_schedules").doc("2026-W49").set({
      weekKey: "2026-W49",
      weekIndex: 2,
      label: "Fake Week",
      amountDue: 10000,
      dueDate: "2026-12-11",
      status: "active",
      treasurerUid: TREASURER_UID,
      memberUids: [TREASURER_UID, MEMBER_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Co-treasurer added by Owner can manage periods, members with gender, incomes, expenses, and shared reports, but cannot hijack roles or delete class", async () => {
  await seedClassAndPeriod();
  const CO_TREAS_UID = "co_treasurer_uid_9";
  const treasDb = testEnv.authenticatedContext(TREASURER_UID).firestore();
  const coTreasDb = testEnv.authenticatedContext(CO_TREAS_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Owner adds Co-Treasurer to class
  await assertSucceeds(
    treasDb.collection("classes").doc(CLASS_ID).update({
      coTreasurerUids: [CO_TREAS_UID],
      coTreasurers: [
        {
          uid: CO_TREAS_UID,
          name: "Beni Wakil",
          email: "beni@sekolah.id",
          role: "Bendahara",
          addedAtLabel: "04 Des 2026",
        },
      ],
      memberUids: [TREASURER_UID, MEMBER_UID, CO_TREAS_UID],
      customCategories: ["Perlengkapan", "Dana BOS"],
      reportBackground: "lavender",
      updatedAt: now,
    })
  );

  // Co-Treasurer CANNOT modify coTreasurerUids or delete the class
  await assertFails(
    coTreasDb.collection("classes").doc(CLASS_ID).update({
      coTreasurerUids: [CO_TREAS_UID, OUTSIDER_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(coTreasDb.collection("classes").doc(CLASS_ID).delete());

  // Co-Treasurer CAN update operational class fields (customCategories, reportBackground)
  await assertSucceeds(
    coTreasDb.collection("classes").doc(CLASS_ID).update({
      customCategories: ["Perlengkapan", "Dana BOS", "Sosial"],
      reportBackground: "mint",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Co-Treasurer CAN create a multi-month bill period & member with gender & KasIncome
  await assertSucceeds(
    coTreasDb.collection("classes").doc(CLASS_ID).collection("periods").doc("p_bulanan_1").set({
      title: "Kas Bulanan Genap",
      type: "ROUTINE",
      scheme: "BULANAN",
      startMonth: 12,
      startYear: 2025,
      endMonth: 2,
      endYear: 2026,
      monthKeys: ["2025-12", "2026-01", "2026-02"],
      monthLabels: ["Des", "Jan", "Feb"],
      targetAmount: 20000,
      dueDateLabel: "Des 2025 - Feb 2026",
      status: "ACTIVE",
      treasurerUid: TREASURER_UID,
      memberUids: [TREASURER_UID, MEMBER_UID, CO_TREAS_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    coTreasDb.collection("classes").doc(CLASS_ID).collection("members").doc("m_gender").set({
      name: "Dina Kartika",
      studentNumber: "11",
      gender: "P",
      treasurerUid: TREASURER_UID,
      memberUids: [TREASURER_UID, MEMBER_UID, CO_TREAS_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    coTreasDb.collection("classes").doc(CLASS_ID).collection("incomes").doc("inc_1").set({
      periodId: "p1",
      title: "Sumbangan Komite",
      category: "Dana BOS",
      amount: 250000,
      dateLabel: "04 Des 2026",
      note: "Dana awal semester",
      recordedByUid: CO_TREAS_UID,
      treasurerUid: TREASURER_UID,
      memberUids: [TREASURER_UID, MEMBER_UID, CO_TREAS_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Member cannot write incomes
  const memberDb = testEnv.authenticatedContext(MEMBER_UID).firestore();
  await assertFails(
    memberDb.collection("classes").doc(CLASS_ID).collection("incomes").doc("inc_bad").set({
      periodId: "p1",
      title: "Fake Income",
      category: "Lainnya",
      amount: 10000,
      dateLabel: "04 Des 2026",
      recordedByUid: MEMBER_UID,
      treasurerUid: TREASURER_UID,
      memberUids: [TREASURER_UID, MEMBER_UID, CO_TREAS_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("userProfiles enforces strict owner-only PII isolation and emailLookup enforces exact SHA-256 lookup without listing", async () => {
  const aliceDb = testEnv.authenticatedContext(TREASURER_UID).firestore();
  const bobDb = testEnv.authenticatedContext(MEMBER_UID).firestore();
  const unauth = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  const SAMPLE_SHA256 = "b4c9a289323b21a01c3e940f150eb9b8c542587f1abfd8f0e1cc1ffc5e475514";

  await assertSucceeds(
    aliceDb.collection("userProfiles").doc(TREASURER_UID).set({
      uid: TREASURER_UID,
      displayName: "Raka Pratama",
      email: "raka@sekolah.id",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Owner can update displayName and compressed photoBase64; outsider cannot
  await assertSucceeds(
    aliceDb.collection("userProfiles").doc(TREASURER_UID).update({
      displayName: "Raka Bendahara",
      photoBase64: "dGVzdF9hdmF0YXJfYmFzZTY0",
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("userProfiles").doc(TREASURER_UID).update({
      photoBase64: "aGlqYWNr",
      updatedAt: now,
    })
  );
  // Bob cannot read Alice's PII profile or list profiles
  await assertFails(bobDb.collection("userProfiles").doc(TREASURER_UID).get());
  await assertFails(bobDb.collection("userProfiles").get());

  // SHA-256 emailLookup write & exact get
  await assertSucceeds(
    aliceDb.collection("emailLookup").doc(SAMPLE_SHA256).set({
      uid: TREASURER_UID,
      displayName: "Raka Pratama",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Signed-in Bob can resolve exact SHA-256 hash, cannot list, cannot overwrite, unauth cannot read
  await assertSucceeds(bobDb.collection("emailLookup").doc(SAMPLE_SHA256).get());
  await assertFails(bobDb.collection("emailLookup").get());
  await assertFails(unauth.collection("emailLookup").doc(SAMPLE_SHA256).get());
  await assertFails(
    bobDb.collection("emailLookup").doc(SAMPLE_SHA256).update({
      displayName: "Hijacked",
      updatedAt: now,
    })
  );
});

test("Member optional email validation and class reminders enforce treasurer-only writes and scoped reads", async () => {
  await seedClassAndPeriod();
  const treasDb = testEnv.authenticatedContext(TREASURER_UID).firestore();
  const memberDb = testEnv.authenticatedContext(MEMBER_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const unauth = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  // Treasurer can store valid student email and reject malformed email
  await assertSucceeds(
    treasDb.collection("classes").doc(CLASS_ID).collection("members").doc("m1").update({
      email: "siti.rahma@sekolah.sch.id",
      updatedAt: now,
    })
  );
  await assertFails(
    treasDb.collection("classes").doc(CLASS_ID).collection("members").doc("m1").update({
      email: "bukan-email-valid",
      updatedAt: now,
    })
  );

  // Treasurer creates reminder notification
  const remPayload = {
    title: "Pengingat Tagihan Minggu 1",
    message: "Mohon segera melunasi iuran kas Minggu 1 sebesar Rp 10.000.",
    periodId: "p1",
    periodTitle: "Minggu 1",
    reportUrl: "https://kasku.web.app/laporan/rep_xiipa2_9a8b7c6d5e4f",
    recipientMemberIds: ["m1"],
    recipientCount: 1,
    channel: "APP_AND_EMAIL",
    sentByUid: TREASURER_UID,
    sentByName: "Raka Pratama",
    treasurerUid: TREASURER_UID,
    memberUids: [TREASURER_UID, MEMBER_UID],
    createdAt: now,
  };
  await assertSucceeds(
    treasDb.collection("classes").doc(CLASS_ID).collection("reminders").doc("rem_1").set(remPayload)
  );

  // Class member & public monitor (while active) can read reminders, member cannot create/delete
  await assertSucceeds(
    memberDb.collection("classes").doc(CLASS_ID).collection("reminders")
      .where("memberUids", "array-contains", MEMBER_UID).get()
  );
  await assertSucceeds(
    unauth.collection("classes").doc(CLASS_ID).collection("reminders").get()
  );
  await assertFails(
    memberDb.collection("classes").doc(CLASS_ID).collection("reminders").doc("rem_bad").set({
      ...remPayload,
      sentByUid: MEMBER_UID,
    })
  );
  await assertFails(
    memberDb.collection("classes").doc(CLASS_ID).collection("reminders").doc("rem_1").delete()
  );

  // Treasurer can attach activeReminder on shared_reports
  const SHARE_ID = "rep_xiipa2_rem_123456";
  await assertSucceeds(
    treasDb.collection("shared_reports").doc(SHARE_ID).set({
      shareId: SHARE_ID,
      classId: CLASS_ID,
      className: "XII IPA 2",
      classCode: CLASS_CODE,
      treasurerUid: TREASURER_UID,
      treasurerName: "Raka Pratama",
      merchantName: "Kas XII IPA 2",
      periodTitle: "Minggu 1",
      defaultFee: 10000,
      totalIncome: 0,
      totalExpense: 0,
      netBalance: 0,
      isActive: true,
      activeReminder: {
        id: "rem_1",
        title: "Pengingat Tagihan Minggu 1",
        message: "Mohon segera melunasi iuran kas Minggu 1.",
        periodTitle: "Minggu 1",
        createdAtLabel: "06 Des 2026",
      },
      membersSummary: [{ memberId: "m1", name: "Siti Rahma", status: "UNPAID" }],
      transactionsSummary: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // When monitor is disabled, unauthenticated and outsider reads on reminders fail
  await assertSucceeds(
    treasDb.collection("classes").doc(CLASS_ID).update({
      monitorEnabled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(unauth.collection("classes").doc(CLASS_ID).collection("reminders").get());
  await assertFails(outsiderDb.collection("classes").doc(CLASS_ID).collection("reminders").doc("rem_1").get());
});



