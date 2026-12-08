import { useState } from 'react';
import {
  ArrowLeft,
  Check,
  Copy,
  Database,
  FileText,
  Globe,
  Lock,
  Mail,
  Megaphone,
  ShieldCheck,
  Trash2,
  UserCheck,
} from 'lucide-react';
import { THEME_PALETTES, type ThemeId } from '../types/kasku';

interface PrivacyPolicyPageProps {
  themeId: ThemeId;
  onGoHome: () => void;
  onToast: (message: string, isError?: boolean) => void;
}

const CANONICAL_HOST = 'https://gen-lang-client-0505445186.web.app';
const DEVELOPER_EMAIL = 'arioagha@gmail.com';
const ANDROID_PACKAGE_ID = 'com.aistudio.kaskelas.mvrqzk';
const EFFECTIVE_DATE = '5 Desember 2026';

const SECTION_LINKS = [
  { id: 'data-dikumpulkan', label: '1. Data yang Dikumpulkan' },
  { id: 'tujuan-penggunaan', label: '2. Tujuan Penggunaan' },
  { id: 'admob-iklan', label: '3. Iklan & AdMob' },
  { id: 'keamanan-akses', label: '4. Keamanan & Akses' },
  { id: 'hapus-data', label: '5. Retensi & Hapus Data' },
  { id: 'kontak', label: '6. Kontak Pengembang' },
];

export function PrivacyPolicyPage({
  themeId,
  onGoHome,
  onToast,
}: PrivacyPolicyPageProps) {
  const palette = THEME_PALETTES[themeId];
  const [copiedKey, setCopiedKey] = useState<'privasi' | 'privacy-policy' | 'email' | null>(null);

  const origin =
    typeof window !== 'undefined' && window.location.origin.startsWith('http')
      ? window.location.origin
      : CANONICAL_HOST;
  const publicPrivasiUrl = `${origin}/privasi`;
  const publicEnglishAliasUrl = `${origin}/privacy-policy`;

  const copyValue = async (
    value: string,
    key: 'privasi' | 'privacy-policy' | 'email',
    successMessage: string
  ) => {
    try {
      await navigator.clipboard.writeText(value);
      setCopiedKey(key);
      onToast(successMessage);
      window.setTimeout(() => setCopiedKey(null), 2000);
    } catch {
      onToast('Gagal menyalin ke clipboard.', true);
    }
  };

  return (
    <div className="mx-auto max-w-4xl space-y-5 px-4 pt-6 sm:px-6">
      <div className="no-print flex flex-wrap items-center justify-between gap-3">
        <button
          type="button"
          onClick={onGoHome}
          className="glass-pill inline-flex min-h-11 items-center gap-2 rounded-2xl px-4 text-xs font-bold text-slate-800"
        >
          <ArrowLeft className="h-4 w-4" />
          Kembali ke Beranda KasKU
        </button>
        <span className="glass-pill inline-flex items-center gap-1.5 rounded-full px-3.5 py-1.5 text-[11px] font-bold text-emerald-800">
          <ShieldCheck className="h-3.5 w-3.5" />
          Dokumen Publik • Play Store &amp; AdMob Ready
        </span>
      </div>

      {/* Hero Header Card */}
      <section
        className={`glass-hero relative overflow-hidden rounded-3xl bg-gradient-to-br p-6 text-white sm:p-8 ${palette.heroGradient}`}
      >
        <div className="flex flex-col gap-5 sm:flex-row sm:items-start sm:justify-between">
          <div className="space-y-2">
            <span className="inline-flex items-center gap-1.5 rounded-full bg-white/20 px-3 py-1 text-[11px] font-bold tracking-wide uppercase backdrop-blur-sm">
              <Globe className="h-3.5 w-3.5" />
              Berlaku untuk Android &amp; Web PWA
            </span>
            <h1 className="text-2xl font-extrabold tracking-tight sm:text-3xl">
              Kebijakan Privasi KasKU
            </h1>
            <p className="max-w-2xl text-xs leading-relaxed text-emerald-50/95 sm:text-sm">
              Penjelasan resmi mengenai pengumpulan, penggunaan, perlindungan, dan hak penghapusan
              data pengguna pada aplikasi pencatatan kas kelas &amp; komunitas <strong>KasKU</strong>.
            </p>
          </div>
        </div>

        <div className="mt-5 grid gap-2.5 sm:grid-cols-3">
          <div className="glass-hero-tile rounded-2xl px-3.5 py-2.5">
            <p className="text-[11px] font-medium text-emerald-100">ID Paket Android</p>
            <p className="font-money mt-0.5 truncate text-xs font-bold text-white">
              {ANDROID_PACKAGE_ID}
            </p>
          </div>
          <div className="glass-hero-tile rounded-2xl px-3.5 py-2.5">
            <p className="text-[11px] font-medium text-emerald-100">Pembaruan Terakhir</p>
            <p className="mt-0.5 text-xs font-bold text-white">{EFFECTIVE_DATE}</p>
          </div>
          <div className="glass-hero-tile rounded-2xl px-3.5 py-2.5">
            <p className="text-[11px] font-medium text-emerald-100">Kontak Pengembang</p>
            <p className="font-money mt-0.5 truncate text-xs font-bold text-white">
              {DEVELOPER_EMAIL}
            </p>
          </div>
        </div>
      </section>

      {/* Public URL Copy Card for Play Console / AdMob */}
      <section className="no-print glass-card rounded-3xl p-5">
        <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h2 className="text-sm font-extrabold text-slate-900">
              URL Publik Resmi Kebijakan Privasi
            </h2>
            <p className="mt-0.5 text-xs text-slate-600">
              Salin tautan di bawah ini untuk formulir Google Play Console, Data Safety, atau AdMob.
            </p>
          </div>
        </div>

        <div className="mt-3.5 grid gap-2.5 sm:grid-cols-2">
          <div className="glass-card-subtle flex items-center justify-between gap-2 rounded-2xl px-3.5 py-2.5">
            <div className="min-w-0">
              <p className="text-[11px] font-bold text-slate-500">URL Utama (/privasi)</p>
              <p className="font-money truncate text-xs font-semibold text-slate-800">
                {publicPrivasiUrl}
              </p>
            </div>
            <button
              type="button"
              onClick={() =>
                void copyValue(
                  publicPrivasiUrl,
                  'privasi',
                  'URL /privasi berhasil disalin.'
                )
              }
              className="inline-flex min-h-10 shrink-0 items-center gap-1.5 rounded-xl bg-emerald-700 px-3 text-xs font-bold text-white shadow-xs transition hover:bg-emerald-800"
            >
              {copiedKey === 'privasi' ? (
                <>
                  <Check className="h-3.5 w-3.5" />
                  Tersalin
                </>
              ) : (
                <>
                  <Copy className="h-3.5 w-3.5" />
                  Salin
                </>
              )}
            </button>
          </div>

          <div className="glass-card-subtle flex items-center justify-between gap-2 rounded-2xl px-3.5 py-2.5">
            <div className="min-w-0">
              <p className="text-[11px] font-bold text-slate-500">URL Alias (/privacy-policy)</p>
              <p className="font-money truncate text-xs font-semibold text-slate-800">
                {publicEnglishAliasUrl}
              </p>
            </div>
            <button
              type="button"
              onClick={() =>
                void copyValue(
                  publicEnglishAliasUrl,
                  'privacy-policy',
                  'URL /privacy-policy berhasil disalin.'
                )
              }
              className="glass-pill inline-flex min-h-10 shrink-0 items-center gap-1.5 rounded-xl px-3 text-xs font-bold text-slate-800"
            >
              {copiedKey === 'privacy-policy' ? (
                <>
                  <Check className="h-3.5 w-3.5 text-emerald-700" />
                  Tersalin
                </>
              ) : (
                <>
                  <Copy className="h-3.5 w-3.5" />
                  Salin
                </>
              )}
            </button>
          </div>
        </div>

        {/* Anchor Navigation Pills */}
        <nav aria-label="Daftar bagian kebijakan privasi" className="mt-4 flex flex-wrap gap-2">
          {SECTION_LINKS.map((item) => (
            <a
              key={item.id}
              href={`#${item.id}`}
              className="glass-pill inline-flex min-h-9 items-center rounded-full px-3 py-1 text-[11px] font-bold text-slate-700 hover:text-emerald-800"
            >
              {item.label}
            </a>
          ))}
        </nav>
      </section>

      {/* Policy Sections */}
      <div className="space-y-4">
        <article id="data-dikumpulkan" className="glass-card scroll-mt-24 rounded-3xl p-5 sm:p-6">
          <div className="flex items-center gap-2.5">
            <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-2xl bg-emerald-100 text-emerald-800">
              <Database className="h-4.5 w-4.5" />
            </span>
            <h2 className="text-base font-extrabold text-slate-900">
              1. Informasi yang Kami Kumpulkan
            </h2>
          </div>
          <div className="mt-3.5 space-y-2.5 text-xs leading-relaxed text-slate-700 sm:text-sm">
            <p>
              <strong>a. Data Akun Google (Bendahara &amp; Pengelola):</strong> Saat Anda masuk
              menggunakan Google Sign-In, KasKU memproses nama tampilan, alamat email (untuk
              pencocokan undangan kolaborasi bendahara melalui hash SHA-256), foto profil opsional,
              dan pengenal unik akun (Firebase UID).
            </p>
            <p>
              <strong>b. Catatan Kas Kelas &amp; Komunitas:</strong> Data yang secara sadar Anda
              input ke dalam aplikasi, meliputi nama kelas/komunitas, kode akses kelas, daftar nama
              anggota/siswa, jenis kelamin opsional, kategori tagihan iuran, serta catatan
              pemasukan/pengeluaran kas.
            </p>
            <p>
              <strong>c. Gambar &amp; Media Opsional:</strong> Gambar kode QRIS bendahara, bukti
              transfer pembayaran iuran, atau foto nota pengeluaran yang Anda unggah sendiri. Di
              Android, pemilihan gambar menggunakan <em>Android Photo Picker</em> tanpa meminta izin
              baca seluruh penyimpanan perangkat.
            </p>
          </div>
        </article>

        <article id="tujuan-penggunaan" className="glass-card scroll-mt-24 rounded-3xl p-5 sm:p-6">
          <div className="flex items-center gap-2.5">
            <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-2xl bg-sky-100 text-sky-800">
              <FileText className="h-4.5 w-4.5" />
            </span>
            <h2 className="text-base font-extrabold text-slate-900">
              2. Cara Kami Menggunakan Informasi
            </h2>
          </div>
          <ul className="mt-3.5 list-disc space-y-2 pl-5 text-xs leading-relaxed text-slate-700 sm:text-sm">
            <li>
              Menyediakan otentikasi yang aman dan sinkronisasi data kas secara <em>real-time</em>{' '}
              antarperangkat (Android, iOS, Windows, dan macOS).
            </li>
            <li>
              Mengelola status pembayaran iuran anggota, verifikasi bukti transfer QRIS, serta
              kolaborasi antar bendahara dalam satu kelas yang sama.
            </li>
            <li>
              Menghasilkan tautan laporan kas publik bersifat baca-saja (<em>read-only</em>) apabila
              bendahara secara aktif memilih membagikan laporan kepada anggota/orang tua.
            </li>
            <li>
              Menyediakan fitur ekspor laporan PDF (<code>.pdf</code>), Excel (<code>.xlsx</code>),
              dan file cadangan lokal (<code>.kasbackup</code>) langsung di perangkat pengguna.
            </li>
          </ul>
        </article>

        <article id="admob-iklan" className="glass-card scroll-mt-24 rounded-3xl p-5 sm:p-6">
          <div className="flex items-center gap-2.5">
            <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-2xl bg-violet-100 text-violet-800">
              <Megaphone className="h-4.5 w-4.5" />
            </span>
            <h2 className="text-base font-extrabold text-slate-900">
              3. Layanan Pihak Ketiga &amp; Iklan (Firebase &amp; Google AdMob)
            </h2>
          </div>
          <div className="mt-3.5 space-y-2.5 text-xs leading-relaxed text-slate-700 sm:text-sm">
            <p>
              <strong>Firebase (Google LLC):</strong> KasKU menggunakan Firebase Authentication dan
              Cloud Firestore untuk login akun Google serta penyimpanan basis data awan yang
              terenkripsi saat transit (HTTPS/TLS) dan saat tersimpan di server Google.
            </p>
            <p>
              <strong>Google AdMob &amp; Persetujuan Privasi (UMP):</strong> Versi aplikasi Android
              KasKU menampilkan spanduk iklan melalui Google Mobile Ads SDK (AdMob). SDK iklan dapat
              memproses pengenal iklan perangkat (<em>Advertising ID</em>), perkiraan lokasi berbasis
              IP, dan informasi diagnostik dasar untuk menayangkan iklan yang relevan serta mencegah
              penipuan iklan.
            </p>
            <p>
              Pengguna di wilayah yang memerlukan persetujuan (seperti EEA/UK) akan melihat dialog
              persetujuan privasi Google (<em>User Messaging Platform</em>) dan dapat meninjau ulang
              atau mengubah pilihan personalisasi iklan kapan saja melalui menu{' '}
              <strong>Preferensi Privasi Iklan</strong> di dalam aplikasi Android KasKU.
            </p>
          </div>
        </article>

        <article id="keamanan-akses" className="glass-card scroll-mt-24 rounded-3xl p-5 sm:p-6">
          <div className="flex items-center gap-2.5">
            <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-2xl bg-emerald-100 text-emerald-800">
              <Lock className="h-4.5 w-4.5" />
            </span>
            <h2 className="text-base font-extrabold text-slate-900">
              4. Keamanan Data, Pembagian Laporan &amp; Privasi Anak
            </h2>
          </div>
          <div className="mt-3.5 space-y-2.5 text-xs leading-relaxed text-slate-700 sm:text-sm">
            <p>
              KasKU tidak menjual, menyewakan, atau memperdagangkan data pribadi maupun data
              keuangan kelas kepada pihak ketiga mana pun. Hak tulis pada database kelas dibatasi
              secara ketat oleh <em>Firestore Security Rules</em> hanya kepada Bendahara Utama
              (Owner) dan Tim Bendahara yang ditambahkan secara resmi.
            </p>
            <p>
              Halaman monitor kode kelas maupun tautan laporan bersama (<code>/laporan/...</code>)
              hanya dapat diakses oleh pihak yang memiliki kode atau tautan tersebut, dan pengunjung
              tanpa hak bendahara hanya dapat melihat ringkasan serta mengunggah bukti transfer
              iuran untuk diverifikasi.
            </p>
            <p>
              Aplikasi ini dirancang sebagai alat bantu administrasi bendahara kelas/komunitas
              (usia 13 tahun ke atas atau di bawah pengawasan pendidik/wali). Kami tidak dengan
              sengaja mengumpulkan data pribadi langsung dari anak di bawah umur tanpa pengelolaan
              oleh bendahara atau wali.
            </p>
          </div>
        </article>

        <article id="hapus-data" className="glass-card scroll-mt-24 rounded-3xl p-5 sm:p-6">
          <div className="flex items-center gap-2.5">
            <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-2xl bg-rose-100 text-rose-800">
              <Trash2 className="h-4.5 w-4.5" />
            </span>
            <h2 className="text-base font-extrabold text-slate-900">
              5. Retensi &amp; Permintaan Penghapusan Akun / Data
            </h2>
          </div>
          <div className="mt-3.5 space-y-2.5 text-xs leading-relaxed text-slate-700 sm:text-sm">
            <p>
              Data kelas dan riwayat transaksi disimpan selama kelas masih aktif dikelola oleh
              bendahara. Bendahara dapat mengedit atau menghapus data siswa, tagihan, transaksi,
              atau tautan laporan publik kapan saja langsung dari dalam aplikasi KasKU.
            </p>
            <p>
              <strong>Cara Meminta Penghapusan Akun &amp; Seluruh Data:</strong> Anda dapat meminta
              penghapusan akun Firebase Auth beserta seluruh data kelas milik Anda secara permanen
              dengan mengirimkan email ke{' '}
              <a
                href={`mailto:${DEVELOPER_EMAIL}?subject=Permintaan%20Hapus%20Data%20KasKU`}
                className="font-bold text-emerald-700 underline underline-offset-2"
              >
                {DEVELOPER_EMAIL}
              </a>{' '}
              dari email akun Google yang terdaftar (atau menyertakan User ID Anda). Permintaan akan
              diverifikasi dan diproses maksimal dalam <strong>7 hari kerja</strong>.
            </p>
          </div>
        </article>

        <article id="kontak" className="glass-card scroll-mt-24 rounded-3xl p-5 sm:p-6">
          <div className="flex items-center gap-2.5">
            <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-2xl bg-amber-100 text-amber-800">
              <UserCheck className="h-4.5 w-4.5" />
            </span>
            <h2 className="text-base font-extrabold text-slate-900">
              6. Perubahan Kebijakan &amp; Kontak Pengembang
            </h2>
          </div>
          <p className="mt-3 text-xs leading-relaxed text-slate-700 sm:text-sm">
            Kami dapat memperbarui Kebijakan Privasi ini sewaktu-waktu apabila ada penambahan fitur
            atau penyesuaian regulasi Google Play. Setiap perubahan akan langsung dipublikasikan
            pada halaman ini beserta tanggal pembaruan terbaru di bagian atas.
          </p>

          <div className="glass-card-subtle mt-4 flex flex-col gap-3 rounded-2xl p-4 sm:flex-row sm:items-center sm:justify-between">
            <div>
              <p className="text-xs font-bold text-slate-900">Hubungi Pengembang KasKU</p>
              <p className="font-money mt-0.5 text-xs font-semibold text-emerald-800">
                {DEVELOPER_EMAIL}
              </p>
            </div>
            <div className="no-print flex flex-wrap gap-2">
              <a
                href={`mailto:${DEVELOPER_EMAIL}?subject=Kebijakan%20Privasi%20KasKU`}
                className="inline-flex min-h-10 items-center gap-1.5 rounded-xl bg-emerald-700 px-4 text-xs font-bold text-white shadow-xs transition hover:bg-emerald-800"
              >
                <Mail className="h-3.5 w-3.5" />
                Kirim Email
              </a>
              <button
                type="button"
                onClick={() =>
                  void copyValue(
                    DEVELOPER_EMAIL,
                    'email',
                    'Email pengembang berhasil disalin.'
                  )
                }
                className="glass-pill inline-flex min-h-10 items-center gap-1.5 rounded-xl px-3.5 text-xs font-bold text-slate-800"
              >
                {copiedKey === 'email' ? (
                  <>
                    <Check className="h-3.5 w-3.5 text-emerald-700" />
                    Tersalin
                  </>
                ) : (
                  <>
                    <Copy className="h-3.5 w-3.5" />
                    Salin Email
                  </>
                )}
              </button>
            </div>
          </div>
        </article>
      </div>
    </div>
  );
}
