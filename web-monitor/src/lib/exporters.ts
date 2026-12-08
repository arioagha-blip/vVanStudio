import { formatRupiah } from './formatters';
import type {
  KasBackupSnapshot,
  KasLedgerItem,
  LiveClassRoom,
  LiveExpense,
  LiveIncome,
  LiveMember,
  LivePayment,
  LivePeriod,
} from '../types/kasku';

function triggerDownload(blob: Blob, filename: string): void {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  window.setTimeout(() => URL.revokeObjectURL(url), 1500);
}

function slug(name: string): string {
  return (name || 'kasku')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '_')
    .replace(/^_|_$/g, '') || 'kasku';
}

function todayIdDate(): string {
  return new Intl.DateTimeFormat('id-ID', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  }).format(new Date());
}

function escPdf(raw: string): string {
  return raw
    .replace(/\\/g, '\\\\')
    .replace(/\(/g, '\\(')
    .replace(/\)/g, '\\)')
    .replace(/[^\x20-\x7E]/g, ' ');
}

export function exportRealPdfReport(params: {
  classRoom: LiveClassRoom;
  totalIncome: number;
  totalExpense: number;
  netBalance: number;
  ledger: KasLedgerItem[];
  members: LiveMember[];
  payments: LivePayment[];
}): void {
  const { classRoom, totalIncome, totalExpense, netBalance, ledger, members, payments } = params;
  const pageLines: string[][] = [];
  let currentLines: string[] = [
    `LAPORAN KEUANGAN KASKU - ${classRoom.name}`,
    `Kode Kelas: ${classRoom.classCode} | Bendahara: ${classRoom.treasurerName} | Dicetak: ${todayIdDate()}`,
    '----------------------------------------------------------------------',
    `Saldo Kas Saat Ini : ${formatRupiah(netBalance)}`,
    `Total Pemasukan    : ${formatRupiah(totalIncome)}`,
    `Total Pengeluaran  : ${formatRupiah(totalExpense)}`,
    `Jumlah Siswa       : ${members.length} anggota`,
    '----------------------------------------------------------------------',
    `RIWAYAT TRANSAKSI (${ledger.length} mutasi):`,
  ];

  for (const tx of ledger.slice(0, 80)) {
    const sign = tx.type === 'EXPENSE' ? '-' : '+';
    currentLines.push(
      `${tx.dateLabel.slice(0, 12).padEnd(13)} | ${tx.title.slice(0, 28).padEnd(29)} | ${sign}${formatRupiah(tx.amount)}`
    );
    if (currentLines.length >= 43) {
      pageLines.push(currentLines);
      currentLines = [`Lanjutan Laporan KasKU - ${classRoom.name}`];
    }
  }

  currentLines.push('----------------------------------------------------------------------');
  currentLines.push('REKAP PEMBAYARAN SISWA:');
  for (const m of members.slice(0, 80)) {
    const mPays = payments.filter((p) => p.memberId === m.id);
    const paid = mPays.reduce((s, p) => s + (p.paidAmount || 0), 0);
    const target = mPays.reduce((s, p) => s + (p.targetAmount || 0), 0);
    const status = paid >= target && target > 0 ? 'LUNAS' : `KURANG ${formatRupiah(Math.max(0, target - paid))}`;
    currentLines.push(`${(m.studentNumber || '-').padEnd(4)} ${m.name.slice(0, 26).padEnd(27)} | ${formatRupiah(paid)} / ${formatRupiah(target)} | ${status}`);
    if (currentLines.length >= 43) {
      pageLines.push(currentLines);
      currentLines = [`Lanjutan Rekap Siswa - ${classRoom.name}`];
    }
  }
  if (currentLines.length > 0) pageLines.push(currentLines);

  // Build valid multi-page PDF 1.4
  const encoder = new TextEncoder();
  const objects: string[] = [];
  const pageObjNums: number[] = [];

  // Obj 1: Catalog, Obj 2: Pages, Obj 3: Font
  objects.push(''); // placeholder 1
  objects.push(''); // placeholder 2
  objects.push('3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>\nendobj\n');

  let nextId = 4;
  for (const lines of pageLines) {
    const contentId = nextId++;
    const pageId = nextId++;
    pageObjNums.push(pageId);

    const streamText =
      'BT\n/F1 9.5 Tf\n36 800 Td\n15 TL\n' +
      lines.map((line, i) => (i === 0 ? `(${escPdf(line)}) Tj\n` : `T* (${escPdf(line)}) Tj\n`)).join('') +
      'ET\n';

    const streamLen = encoder.encode(streamText).length;
    objects.push(`${contentId} 0 obj\n<< /Length ${streamLen} >>\nstream\n${streamText}endstream\nendobj\n`);
    objects.push(
      `${pageId} 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents ${contentId} 0 R /Resources << /Font << /F1 3 0 R >> >> >>\nendobj\n`
    );
  }

  objects[0] = '1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n';
  objects[1] = `2 0 obj\n<< /Type /Pages /Kids [${pageObjNums.map((n) => `${n} 0 R`).join(' ')}] /Count ${pageObjNums.length} >>\nendobj\n`;

  let pdf = '%PDF-1.4\n';
  const offsets: number[] = [];
  for (const obj of objects) {
    offsets.push(encoder.encode(pdf).length);
    pdf += obj;
  }
  const xrefPos = encoder.encode(pdf).length;
  pdf += `xref\n0 ${objects.length + 1}\n0000000000 65535 f \n`;
  for (const off of offsets) {
    pdf += `${String(off).padStart(10, '0')} 00000 n \n`;
  }
  pdf += `trailer\n<< /Size ${objects.length + 1} /Root 1 0 R >>\nstartxref\n${xrefPos}\n%%EOF\n`;

  triggerDownload(new Blob([pdf], { type: 'application/pdf' }), `laporan_kas_${slug(classRoom.name)}.pdf`);
}

// CRC32 table for pure-TS uncompressed OpenXML ZIP (.xlsx)
const CRC_TABLE = (() => {
  const tbl = new Uint32Array(256);
  for (let i = 0; i < 256; i++) {
    let c = i;
    for (let k = 0; k < 8; k++) c = (c & 1) !== 0 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
    tbl[i] = c >>> 0;
  }
  return tbl;
})();

function crc32(bytes: Uint8Array): number {
  let c = 0xffffffff;
  for (let i = 0; i < bytes.length; i++) {
    c = CRC_TABLE[(c ^ bytes[i]) & 0xff] ^ (c >>> 8);
  }
  return (c ^ 0xffffffff) >>> 0;
}

function buildZipStore(entries: Array<{ name: string; content: string }>): Uint8Array {
  const enc = new TextEncoder();
  const localParts: Uint8Array[] = [];
  const centralParts: Uint8Array[] = [];
  let offset = 0;

  for (const entry of entries) {
    const nameBytes = enc.encode(entry.name);
    const dataBytes = enc.encode(entry.content);
    const crc = crc32(dataBytes);

    const localHeader = new ArrayBuffer(30 + nameBytes.length);
    const lv = new DataView(localHeader);
    lv.setUint32(0, 0x04034b50, true);
    lv.setUint16(4, 20, true);
    lv.setUint16(6, 0x0800, true); // UTF-8
    lv.setUint16(8, 0, true); // Store
    lv.setUint16(10, 0, true);
    lv.setUint16(12, 0x5421, true);
    lv.setUint32(14, crc, true);
    lv.setUint32(18, dataBytes.length, true);
    lv.setUint32(22, dataBytes.length, true);
    lv.setUint16(26, nameBytes.length, true);
    lv.setUint16(28, 0, true);
    new Uint8Array(localHeader).set(nameBytes, 30);

    const localChunk = new Uint8Array(30 + nameBytes.length + dataBytes.length);
    localChunk.set(new Uint8Array(localHeader), 0);
    localChunk.set(dataBytes, 30 + nameBytes.length);
    localParts.push(localChunk);

    const centralHeader = new ArrayBuffer(46 + nameBytes.length);
    const cv = new DataView(centralHeader);
    cv.setUint32(0, 0x02014b50, true);
    cv.setUint16(4, 20, true);
    cv.setUint16(6, 20, true);
    cv.setUint16(8, 0x0800, true);
    cv.setUint16(10, 0, true);
    cv.setUint16(12, 0, true);
    cv.setUint16(14, 0x5421, true);
    cv.setUint32(16, crc, true);
    cv.setUint32(20, dataBytes.length, true);
    cv.setUint32(24, dataBytes.length, true);
    cv.setUint16(28, nameBytes.length, true);
    cv.setUint16(30, 0, true);
    cv.setUint16(32, 0, true);
    cv.setUint16(34, 0, true);
    cv.setUint16(36, 0, true);
    cv.setUint32(38, 0, true);
    cv.setUint32(42, offset, true);
    new Uint8Array(centralHeader).set(nameBytes, 46);
    centralParts.push(new Uint8Array(centralHeader));

    offset += localChunk.length;
  }

  const centralLen = centralParts.reduce((s, p) => s + p.length, 0);
  const eocd = new ArrayBuffer(22);
  const ev = new DataView(eocd);
  ev.setUint32(0, 0x06054b50, true);
  ev.setUint16(4, 0, true);
  ev.setUint16(6, 0, true);
  ev.setUint16(8, entries.length, true);
  ev.setUint16(10, entries.length, true);
  ev.setUint32(12, centralLen, true);
  ev.setUint32(16, offset, true);
  ev.setUint16(20, 0, true);

  const totalLen = offset + centralLen + 22;
  const out = new Uint8Array(totalLen);
  let cursor = 0;
  for (const part of localParts) {
    out.set(part, cursor);
    cursor += part.length;
  }
  for (const part of centralParts) {
    out.set(part, cursor);
    cursor += part.length;
  }
  out.set(new Uint8Array(eocd), cursor);
  return out;
}

function escXml(v: string | number): string {
  return String(v)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function colRef(colIdx: number): string {
  let n = colIdx + 1;
  let s = '';
  while (n > 0) {
    const rem = (n - 1) % 26;
    s = String.fromCharCode(65 + rem) + s;
    n = Math.floor((n - 1) / 26);
  }
  return s;
}

function buildWorksheetXml(rows: Array<Array<string | number>>): string {
  const rowXml = rows
    .map((cells, rIdx) => {
      const r = rIdx + 1;
      const cellXml = cells
        .map((val, cIdx) => {
          const ref = `${colRef(cIdx)}${r}`;
          if (typeof val === 'number') {
            return `<c r="${ref}"><v>${val}</v></c>`;
          }
          return `<c r="${ref}" t="inlineStr"><is><t>${escXml(val)}</t></is></c>`;
        })
        .join('');
      return `<row r="${r}">${cellXml}</row>`;
    })
    .join('');

  return `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetData>${rowXml}</sheetData>
</worksheet>`;
}

export function exportRealXlsxReport(params: {
  classRoom: LiveClassRoom;
  totalIncome: number;
  totalExpense: number;
  netBalance: number;
  ledger: KasLedgerItem[];
  members: LiveMember[];
  payments: LivePayment[];
}): void {
  const { classRoom, totalIncome, totalExpense, netBalance, ledger, members, payments } = params;

  const sheet1Rows: Array<Array<string | number>> = [
    [`Laporan KasKU - ${classRoom.name}`, '', '', '', ''],
    ['Saldo Akhir', netBalance, 'Pemasukan', totalIncome, 'Pengeluaran', totalExpense],
    [],
    ['Tanggal', 'Judul / Keperluan', 'Kategori / Periode', 'Jenis', 'Nominal (Rp)'],
    ...ledger.map((tx) => [
      tx.dateLabel,
      tx.title,
      `${tx.subtitle} (${tx.periodTitle})`,
      tx.type === 'EXPENSE' ? 'Pengeluaran' : 'Pemasukan',
      tx.type === 'EXPENSE' ? -tx.amount : tx.amount,
    ]),
  ];

  const sheet2Rows: Array<Array<string | number>> = [
    ['No Absen', 'Nama Siswa', 'Gender', 'Terkumpul (Rp)', 'Target (Rp)', 'Sisa (Rp)', 'Status'],
    ...members.map((m) => {
      const mPays = payments.filter((p) => p.memberId === m.id);
      const paid = mPays.reduce((s, p) => s + (p.paidAmount || 0), 0);
      const target = mPays.reduce((s, p) => s + (p.targetAmount || 0), 0);
      const diff = Math.max(0, target - paid);
      return [
        m.studentNumber || '-',
        m.name,
        m.gender === 'L' ? 'Laki-laki' : m.gender === 'P' ? 'Perempuan' : '-',
        paid,
        target,
        diff,
        diff === 0 && target > 0 ? 'Lunas' : 'Belum Lunas',
      ];
    }),
  ];

  const zipBytes = buildZipStore([
    {
      name: '[Content_Types].xml',
      content: `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>`,
    },
    {
      name: '_rels/.rels',
      content: `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>`,
    },
    {
      name: 'xl/_rels/workbook.xml.rels',
      content: `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>`,
    },
    {
      name: 'xl/workbook.xml',
      content: `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Mutasi Transaksi" sheetId="1" r:id="rId1"/>
    <sheet name="Rekap Siswa" sheetId="2" r:id="rId2"/>
  </sheets>
</workbook>`,
    },
    {
      name: 'xl/styles.xml',
      content: `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="1"><font><sz val="11"/><name val="Calibri"/></font></fonts>
  <fills count="1"><fill><patternFill patternType="none"/></fill></fills>
  <borders count="1"><border/></borders>
  <cellXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellXfs>
</styleSheet>`,
    },
    { name: 'xl/worksheets/sheet1.xml', content: buildWorksheetXml(sheet1Rows) },
    { name: 'xl/worksheets/sheet2.xml', content: buildWorksheetXml(sheet2Rows) },
  ]);

  const bufferCopy = new ArrayBuffer(zipBytes.byteLength);
  new Uint8Array(bufferCopy).set(zipBytes);
  triggerDownload(
    new Blob([bufferCopy], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
    }),
    `laporan_kas_${slug(classRoom.name)}.xlsx`
  );
}

export function buildKasBackupSnapshot(params: {
  classRoom: LiveClassRoom;
  periods: LivePeriod[];
  members: LiveMember[];
  payments: LivePayment[];
  incomes: LiveIncome[];
  expenses: LiveExpense[];
}): KasBackupSnapshot {
  const { classRoom, periods, members, payments, incomes, expenses } = params;
  return {
    format: 'KASKU_BACKUP_V1',
    formatVersion: 1,
    exportedAt: new Date().toISOString(),
    className: classRoom.name,
    classCode: classRoom.classCode,
    defaultFee: classRoom.defaultFee || 10000,
    merchantName: classRoom.merchantName || '',
    customCategories: classRoom.customCategories || [],
    periods,
    members,
    payments,
    incomes,
    expenses,
  };
}

export function downloadKasBackupFile(snapshot: KasBackupSnapshot): void {
  const json = JSON.stringify(snapshot, null, 2);
  triggerDownload(
    new Blob([json], { type: 'application/json;charset=utf-8' }),
    `backup_${slug(snapshot.className)}.kasbackup`
  );
}

export function parseKasBackupJson(rawText: string): KasBackupSnapshot {
  const parsed = JSON.parse(rawText) as Partial<KasBackupSnapshot>;
  if (!parsed || typeof parsed !== 'object' || parsed.format !== 'KASKU_BACKUP_V1') {
    throw new Error('File bukan format backup KasKU (.kasbackup) yang valid.');
  }
  return {
    format: 'KASKU_BACKUP_V1',
    formatVersion: Number(parsed.formatVersion || 1),
    exportedAt: String(parsed.exportedAt || ''),
    className: String(parsed.className || 'KasKU Kelas'),
    classCode: String(parsed.classCode || 'KASKU'),
    defaultFee: Number(parsed.defaultFee || 10000),
    merchantName: String(parsed.merchantName || ''),
    customCategories: Array.isArray(parsed.customCategories) ? parsed.customCategories.map(String) : [],
    periods: Array.isArray(parsed.periods) ? parsed.periods : [],
    members: Array.isArray(parsed.members) ? parsed.members : [],
    payments: Array.isArray(parsed.payments) ? parsed.payments : [],
    incomes: Array.isArray(parsed.incomes) ? parsed.incomes : [],
    expenses: Array.isArray(parsed.expenses) ? parsed.expenses : [],
  };
}

export function buildWhatsAppReportMessage(params: {
  className: string;
  periodTitle: string;
  netBalance: number;
  totalIncome: number;
  totalExpense: number;
  shareUrl: string;
}): string {
  const { className, periodTitle, netBalance, totalIncome, totalExpense, shareUrl } = params;
  return [
    `*Laporan Keuangan KasKU — ${className}*`,
    `Periode: *${periodTitle}*`,
    `Saldo Akhir: *${formatRupiah(netBalance)}*`,
    `Pemasukan: ${formatRupiah(totalIncome)} | Pengeluaran: ${formatRupiah(totalExpense)}`,
    '',
    'Pantau rincian kas, cek status lunas/belum, dan bayar via QRIS langsung di browser:',
    shareUrl,
  ].join('\n');
}
