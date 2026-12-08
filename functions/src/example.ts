import { getFirestore } from "firebase-admin/firestore";
import { buildWeeklyPaymentMatrix, recalculateMemberArrears } from "./arrearsService";
import { FIRESTORE_DATABASE_ID } from "./index";

/**
 * Contoh pemanggilan langsung di script backend / Cloud Function / CLI admin.
 */
export async function runExampleWorkflow() {
  const db = getFirestore(FIRESTORE_DATABASE_ID);
  const classId = "cls_xiipa2";
  const memberId = "m_ahmad";

  // 1. Hitung ulang tunggakan anggota tertentu secara transaksional
  const summary = await recalculateMemberArrears(db, classId, memberId);
  console.log("Ringkasan tunggakan terbaru:", summary);

  // 2. Bangun matriks iuran mingguan dari minggu 2026-W45 sampai 2026-W48
  const matrix = await buildWeeklyPaymentMatrix(db, classId, "2026-W45", "2026-W48");
  console.log(`Kolom minggu (${matrix.weeks.length}):`, matrix.weeks.map((w) => w.label));
  for (const row of matrix.members) {
    console.log(
      `${row.name} | Lunas: ${row.paidWeeksCount}/${row.totalExpectedWeeks} | Tunggakan: Rp ${row.arrearsAmount}`
    );
  }
}
