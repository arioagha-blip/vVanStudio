import { useEffect, useMemo, useRef, useState, type ChangeEvent } from 'react';
import {
  AlertTriangle,
  ArrowLeft,
  Check,
  CheckCircle2,
  Copy,
  Download,
  ExternalLink,
  FileCheck2,
  Laptop,
  Loader2,
  Monitor,
  PlusSquare,
  RefreshCw,
  Share,
  ShieldAlert,
  ShieldCheck,
  Smartphone,
  Sparkles,
  X,
} from 'lucide-react';
import {
  computeSha256Hex,
  detectDeviceEnvironment,
  formatBytesReadable,
  normalizeSha256,
  shortSha256,
  type ApkDownloadMeta,
  type DevicePlatform,
} from '../lib/apkVerification';
import { THEME_PALETTES, type ThemeId } from '../types/kasku';

interface DownloadPageProps {
  themeId: ThemeId;
  canNativeInstall: boolean;
  onTriggerNativeInstall: () => void;
  onOpenInstallGuide: () => void;
  onGoHome: () => void;
  onToast: (message: string, isError?: boolean) => void;
}

type VerificationPhase = 'idle' | 'downloading' | 'hashing' | 'verified' | 'mismatch' | 'error';

interface VerificationState {
  phase: VerificationPhase;
  progressPercent: number;
  loadedBytes: number;
  totalBytes: number;
  expectedSha256: string;
  actualSha256: string;
  errorMessage: string | null;
  checkedFileName?: string | null;
}

const CANONICAL_DOWNLOAD_URL = 'https://gen-lang-client-0505445186.web.app/download';

const INITIAL_VERIFICATION_STATE: VerificationState = {
  phase: 'idle',
  progressPercent: 0,
  loadedBytes: 0,
  totalBytes: 0,
  expectedSha256: '',
  actualSha256: '',
  errorMessage: null,
  checkedFileName: null,
};

function triggerBlobDownload(blobUrl: string, fileName: string) {
  const link = document.createElement('a');
  link.href = blobUrl;
  link.download = fileName;
  link.rel = 'noopener';
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
}

export function DownloadPage({
  themeId,
  canNativeInstall,
  onTriggerNativeInstall,
  onOpenInstallGuide,
  onGoHome,
  onToast,
}: DownloadPageProps) {
  const palette = THEME_PALETTES[themeId];
  const device = useMemo(() => detectDeviceEnvironment(), []);
  const [selectedPlatform, setSelectedPlatform] = useState<DevicePlatform>(device.platform);
  const [apkMeta, setApkMeta] = useState<ApkDownloadMeta | null>(null);
  const [loadingMeta, setLoadingMeta] = useState(true);
  const [copiedLink, setCopiedLink] = useState(false);
  const [copiedSha, setCopiedSha] = useState(false);
  const [verification, setVerification] = useState<VerificationState>(INITIAL_VERIFICATION_STATE);

  const abortRef = useRef<AbortController | null>(null);
  const verifiedBlobUrlRef = useRef<string | null>(null);
  const localFileInputRef = useRef<HTMLInputElement | null>(null);

  useEffect(() => {
    let active = true;
    fetch(`/downloads/apk-meta.json?t=${Date.now()}`, { cache: 'no-store' })
      .then((res) => (res.ok ? res.json() : null))
      .then((data: ApkDownloadMeta | null) => {
        if (!active) return;
        setApkMeta(data);
        setLoadingMeta(false);
      })
      .catch(() => {
        if (!active) return;
        setApkMeta(null);
        setLoadingMeta(false);
      });

    return () => {
      active = false;
      abortRef.current?.abort();
      if (verifiedBlobUrlRef.current) {
        URL.revokeObjectURL(verifiedBlobUrlRef.current);
        verifiedBlobUrlRef.current = null;
      }
    };
  }, []);

  const shareUrl =
    typeof window !== 'undefined' && window.location.origin.startsWith('http')
      ? `${window.location.origin}/download`
      : CANONICAL_DOWNLOAD_URL;

  const expectedSha256 = normalizeSha256(apkMeta?.sha256);
  const apkAvailable = Boolean(apkMeta?.available && apkMeta?.downloadUrl);
  const isSparkRestricted = apkMeta?.hostingRestriction === 'firebase-spark';
  const isBusy = verification.phase === 'downloading' || verification.phase === 'hashing';

  const handleCopyDownloadLink = async (customToast?: string) => {
    try {
      await navigator.clipboard.writeText(shareUrl);
      setCopiedLink(true);
      onToast(customToast || 'Tautan halaman unduhan berhasil disalin.');
      window.setTimeout(() => setCopiedLink(false), 2200);
    } catch {
      onToast('Gagal menyalin tautan secara otomatis.', true);
    }
  };

  const handleCopySha256 = async () => {
    const hashToCopy = verification.actualSha256 || expectedSha256;
    if (!hashToCopy) return;
    try {
      await navigator.clipboard.writeText(hashToCopy);
      setCopiedSha(true);
      onToast('Checksum SHA-256 resmi berhasil disalin.');
      window.setTimeout(() => setCopiedSha(false), 2200);
    } catch {
      onToast('Gagal menyalin checksum SHA-256.', true);
    }
  };

  const handleCancelDownload = () => {
    abortRef.current?.abort();
    abortRef.current = null;
    setVerification(INITIAL_VERIFICATION_STATE);
    onToast('Proses unduhan & verifikasi dibatalkan.');
  };

  const handleVerifyLocalFile = async (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;

    if (!expectedSha256) {
      setVerification({
        ...INITIAL_VERIFICATION_STATE,
        phase: 'error',
        errorMessage: 'Checksum SHA-256 resmi belum tersedia di apk-meta.json.',
      });
      return;
    }

    if (verifiedBlobUrlRef.current) {
      URL.revokeObjectURL(verifiedBlobUrlRef.current);
      verifiedBlobUrlRef.current = null;
    }

    setVerification({
      phase: 'hashing',
      progressPercent: 100,
      loadedBytes: file.size,
      totalBytes: file.size,
      expectedSha256,
      actualSha256: '',
      errorMessage: null,
      checkedFileName: file.name,
    });

    try {
      const buffer = await file.arrayBuffer();
      const actualSha256 = await computeSha256Hex(buffer);

      if (actualSha256 !== expectedSha256) {
        setVerification({
          phase: 'mismatch',
          progressPercent: 100,
          loadedBytes: file.size,
          totalBytes: file.size,
          expectedSha256,
          actualSha256,
          errorMessage: `File "${file.name}" tidak cocok dengan SHA-256 resmi KasKU.apk. Jangan pasang file ini.`,
          checkedFileName: file.name,
        });
        onToast('Validasi SHA-256 gagal! File tidak sesuai checksum resmi.', true);
        return;
      }

      setVerification({
        phase: 'verified',
        progressPercent: 100,
        loadedBytes: file.size,
        totalBytes: file.size,
        expectedSha256,
        actualSha256,
        errorMessage: null,
        checkedFileName: file.name,
      });
      onToast(`File "${file.name}" terverifikasi asli sesuai SHA-256 resmi!`);
    } catch (err) {
      const message =
        err instanceof Error ? err.message : 'Gagal menghitung hash SHA-256 file lokal.';
      setVerification({
        ...INITIAL_VERIFICATION_STATE,
        phase: 'error',
        expectedSha256,
        errorMessage: message,
      });
      onToast(message, true);
    }
  };

  const handleVerifiedApkDownload = async () => {
    if (!apkMeta || !apkAvailable) {
      onToast('File APK belum tersedia untuk diunduh langsung dari host ini.', true);
      return;
    }

    if (verification.phase === 'verified' && verifiedBlobUrlRef.current) {
      triggerBlobDownload(verifiedBlobUrlRef.current, apkMeta.fileName || 'KasKU.apk');
      onToast('Menyimpan ulang KasKU.apk yang sudah terverifikasi SHA-256.');
      return;
    }

    if (!expectedSha256) {
      setVerification({
        ...INITIAL_VERIFICATION_STATE,
        phase: 'error',
        errorMessage:
          'Checksum SHA-256 resmi belum tercatat di apk-meta.json. Simpan file diblokir demi keamanan.',
      });
      onToast('Checksum SHA-256 resmi tidak ditemukan di apk-meta.json.', true);
      return;
    }

    if (typeof window === 'undefined' || !window.crypto?.subtle) {
      setVerification({
        ...INITIAL_VERIFICATION_STATE,
        phase: 'error',
        expectedSha256,
        errorMessage:
          'Fitur verifikasi SHA-256 browser hanya aktif melalui HTTPS. Buka link resmi berawalan https://.',
      });
      onToast('Web Crypto SHA-256 membutuhkan koneksi HTTPS.', true);
      return;
    }

    abortRef.current?.abort();
    const controller = new AbortController();
    abortRef.current = controller;

    if (verifiedBlobUrlRef.current) {
      URL.revokeObjectURL(verifiedBlobUrlRef.current);
      verifiedBlobUrlRef.current = null;
    }

    const fallbackTotal = apkMeta.sizeBytes > 0 ? apkMeta.sizeBytes : 0;
    setVerification({
      phase: 'downloading',
      progressPercent: 0,
      loadedBytes: 0,
      totalBytes: fallbackTotal,
      expectedSha256,
      actualSha256: '',
      errorMessage: null,
      checkedFileName: apkMeta.fileName || 'KasKU.apk',
    });

    try {
      const targetUrl = apkMeta.downloadUrl;
      const separator = targetUrl.includes('?') ? '&' : '?';
      const response = await fetch(`${targetUrl}${separator}v=${Date.now()}`, {
        cache: 'no-store',
        signal: controller.signal,
      });

      if (!response.ok) {
        throw new Error(`Server mengembalikan status HTTP ${response.status}.`);
      }

      const contentType = (response.headers.get('content-type') || '').toLowerCase();
      if (contentType.includes('text/html')) {
        throw new Error(
          'File KasKU.apk tidak tersedia pada server hosting ini (server mengembalikan halaman HTML).'
        );
      }

      const headerLength = Number(response.headers.get('content-length') || 0);
      const totalBytes = headerLength > 0 ? headerLength : fallbackTotal;

      let buffer: ArrayBuffer;
      const reader = response.body?.getReader();

      if (reader) {
        const chunks: Uint8Array[] = [];
        let loadedBytes = 0;

        while (true) {
          const { done, value } = await reader.read();
          if (done) break;
          if (value && value.byteLength > 0) {
            chunks.push(value);
            loadedBytes += value.byteLength;
            const progressPercent =
              totalBytes > 0 ? Math.min(99, Math.round((loadedBytes / totalBytes) * 100)) : 0;
            setVerification((prev) => ({
              ...prev,
              phase: 'downloading',
              loadedBytes,
              totalBytes,
              progressPercent,
            }));
          }
        }

        const merged = new Uint8Array(loadedBytes);
        let offset = 0;
        for (const chunk of chunks) {
          merged.set(chunk, offset);
          offset += chunk.byteLength;
        }
        buffer = merged.buffer;
      } else {
        buffer = await response.arrayBuffer();
      }

      setVerification((prev) => ({
        ...prev,
        phase: 'hashing',
        loadedBytes: buffer.byteLength,
        totalBytes: totalBytes || buffer.byteLength,
        progressPercent: 100,
      }));

      const actualSha256 = await computeSha256Hex(buffer);

      if (actualSha256 !== expectedSha256) {
        setVerification({
          phase: 'mismatch',
          progressPercent: 100,
          loadedBytes: buffer.byteLength,
          totalBytes: totalBytes || buffer.byteLength,
          expectedSha256,
          actualSha256,
          errorMessage:
            'Checksum file yang diunduh berbeda dengan SHA-256 resmi. File otomatis ditolak dan tidak disimpan.',
          checkedFileName: apkMeta.fileName || 'KasKU.apk',
        });
        onToast('Validasi SHA-256 gagal! File diblokir demi keamanan.', true);
        return;
      }

      const blob = new Blob([buffer], { type: 'application/vnd.android.package-archive' });
      const blobUrl = URL.createObjectURL(blob);
      verifiedBlobUrlRef.current = blobUrl;

      setVerification({
        phase: 'verified',
        progressPercent: 100,
        loadedBytes: buffer.byteLength,
        totalBytes: totalBytes || buffer.byteLength,
        expectedSha256,
        actualSha256,
        errorMessage: null,
        checkedFileName: apkMeta.fileName || 'KasKU.apk',
      });

      triggerBlobDownload(blobUrl, apkMeta.fileName || 'KasKU.apk');
      onToast('SHA-256 terverifikasi cocok! Menyimpan KasKU.apk ke perangkat Anda...');
    } catch (err) {
      if (err instanceof DOMException && err.name === 'AbortError') {
        return;
      }
      const message =
        apkMeta.isExternalUrl
          ? 'Tautan eksternal membatasi verifikasi otomatis (CORS). Unduh lewat link langsung di bawah lalu cek file-nya dengan verifikator SHA-256.'
          : err instanceof Error
          ? err.message
          : 'Terjadi gangguan jaringan saat mengunduh atau memeriksa file APK.';
      setVerification({
        ...INITIAL_VERIFICATION_STATE,
        phase: 'error',
        expectedSha256,
        errorMessage: message,
      });
      onToast(message, true);
    } finally {
      abortRef.current = null;
    }
  };

  const renderIosSection = (isPrimaryHero: boolean) => (
    <section
      key="ios-section"
      className={
        isPrimaryHero
          ? `glass-hero relative overflow-hidden rounded-3xl bg-gradient-to-br p-6 text-white sm:p-8 ${palette.heroGradient}`
          : 'glass-card rounded-3xl p-5 sm:p-6'
      }
    >
      {isPrimaryHero && (
        <div
          aria-hidden="true"
          className="pointer-events-none absolute -top-12 -right-12 h-44 w-44 rounded-full bg-white/15 blur-2xl"
        />
      )}

      <div className="relative flex flex-wrap items-start justify-between gap-3">
        <div className="flex items-center gap-3">
          <div
            className={`flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl p-1.5 shadow-md ${
              isPrimaryHero ? 'bg-white/95' : 'bg-emerald-50 border border-emerald-100'
            }`}
          >
            <img
              src="/icons/apple-touch-icon-180.png"
              alt="Ikon KasKU iOS"
              className="h-full w-full rounded-xl object-contain"
            />
          </div>
          <div>
            <div className="flex flex-wrap items-center gap-1.5">
              <span
                className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                  isPrimaryHero
                    ? 'bg-white/20 text-white backdrop-blur-sm'
                    : 'bg-emerald-100 text-emerald-800'
                }`}
              >
                <Smartphone className="h-3 w-3" />
                Khusus iPhone &amp; iPad (iOS)
              </span>
              {device.isStandalone && device.platform === 'ios' && (
                <span
                  className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                    isPrimaryHero
                      ? 'bg-emerald-300/25 text-white'
                      : 'bg-emerald-600 text-white'
                  }`}
                >
                  <CheckCircle2 className="h-3 w-3" />
                  Sudah Terpasang
                </span>
              )}
            </div>
            <h2
              className={`mt-1 font-extrabold tracking-tight ${
                isPrimaryHero ? 'text-2xl text-white sm:text-3xl' : 'text-lg text-slate-900'
              }`}
            >
              Pasang KasKU di iPhone &amp; iPad (Safari PWA)
            </h2>
          </div>
        </div>
      </div>

      <p
        className={`relative mt-3 text-xs leading-relaxed sm:text-sm ${
          isPrimaryHero ? 'text-emerald-50/95' : 'text-slate-600'
        }`}
      >
        Pengguna iOS tidak perlu mengunduh file APK atau menunggu App Store. Pasang langsung lewat{' '}
        <strong>Safari</strong> menjadi aplikasi layar penuh dengan sinkronisasi cloud &amp; QRIS real-time.
      </p>

      {(device.isInAppBrowser || (device.platform === 'ios' && !device.isSafari)) && (
        <div
          className={`relative mt-4 flex flex-col gap-2.5 rounded-2xl p-3.5 text-xs sm:flex-row sm:items-center sm:justify-between ${
            isPrimaryHero
              ? 'border border-amber-200/45 bg-amber-500/20 text-white backdrop-blur-sm'
              : 'border border-amber-200 bg-amber-50/90 text-amber-950'
          }`}
        >
          <div className="flex items-start gap-2">
            <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
            <div>
              <p className="font-bold">
                {device.isInAppBrowser
                  ? 'Anda membuka dari browser dalam aplikasi (WA/IG/TikTok)'
                  : 'Anda sedang tidak memakai Safari'}
              </p>
              <p className={isPrimaryHero ? 'text-amber-50/90' : 'text-amber-900'}>
                Untuk memunculkan tombol <strong>Tambahkan ke Layar Utama</strong>, salin tautan ini lalu buka di aplikasi <strong>Safari</strong>.
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={() =>
              void handleCopyDownloadLink('Link disalin! Buka aplikasi Safari lalu tempel tautannya.')
            }
            className={`inline-flex min-h-11 shrink-0 items-center justify-center gap-1.5 rounded-xl px-3.5 text-xs font-extrabold shadow-sm ${
              isPrimaryHero
                ? 'bg-white text-emerald-900 hover:bg-emerald-50'
                : 'bg-amber-700 text-white hover:bg-amber-800'
            }`}
          >
            <Copy className="h-3.5 w-3.5" />
            Salin Link ke Safari
          </button>
        </div>
      )}

      <div className="relative mt-4 grid gap-2.5 sm:grid-cols-3">
        <div
          className={`rounded-2xl p-3.5 ${
            isPrimaryHero ? 'glass-hero-tile text-white' : 'glass-card-subtle text-slate-800'
          }`}
        >
          <div className="flex items-center gap-1.5 text-xs font-extrabold">
            <Share className="h-4 w-4 shrink-0" />
            1. Ketuk Bagikan
          </div>
          <p
            className={`mt-1 text-[11px] leading-snug ${
              isPrimaryHero ? 'text-emerald-50/90' : 'text-slate-600'
            }`}
          >
            Di Safari, ketuk ikon kotak panah atas pada bilah menu bawah (atau atas di iPad).
          </p>
        </div>

        <div
          className={`rounded-2xl p-3.5 ${
            isPrimaryHero ? 'glass-hero-tile text-white' : 'glass-card-subtle text-slate-800'
          }`}
        >
          <div className="flex items-center gap-1.5 text-xs font-extrabold">
            <PlusSquare className="h-4 w-4 shrink-0" />
            2. Layar Utama
          </div>
          <p
            className={`mt-1 text-[11px] leading-snug ${
              isPrimaryHero ? 'text-emerald-50/90' : 'text-slate-600'
            }`}
          >
            Pilih menu <strong>Tambahkan ke Layar Utama</strong> (<em>Add to Home Screen</em>), lalu ketuk <strong>Tambah</strong>.
          </p>
        </div>

        <div
          className={`rounded-2xl p-3.5 ${
            isPrimaryHero ? 'glass-hero-tile text-white' : 'glass-card-subtle text-slate-800'
          }`}
        >
          <div className="flex items-center gap-1.5 text-xs font-extrabold">
            <Sparkles className="h-4 w-4 shrink-0" />
            3. Buka KasKU
          </div>
          <p
            className={`mt-1 text-[11px] leading-snug ${
              isPrimaryHero ? 'text-emerald-50/90' : 'text-slate-600'
            }`}
          >
            Ikon KasKU muncul di Home Screen dan langsung berjalan penuh layaknya aplikasi native.
          </p>
        </div>
      </div>

      <div className="relative mt-5 flex flex-col gap-2.5 sm:flex-row">
        <button
          type="button"
          onClick={onGoHome}
          className={
            isPrimaryHero
              ? 'inline-flex min-h-12 flex-1 items-center justify-center gap-2 rounded-2xl bg-white px-5 text-sm font-extrabold text-emerald-900 shadow-lg transition hover:bg-emerald-50'
              : `inline-flex min-h-12 flex-1 items-center justify-center gap-2 rounded-2xl border border-white/25 px-5 text-sm font-bold text-white shadow-md transition ${palette.buttonBg}`
          }
        >
          <ExternalLink className="h-4 w-4" />
          Buka Aplikasi Web KasKU
        </button>

        <button
          type="button"
          onClick={onOpenInstallGuide}
          className={
            isPrimaryHero
              ? 'glass-hero-tile inline-flex min-h-12 items-center justify-center gap-2 rounded-2xl px-4 text-xs font-bold text-white transition hover:bg-white/25'
              : 'glass-pill inline-flex min-h-12 items-center justify-center gap-2 rounded-2xl px-4 text-xs font-bold text-slate-800'
          }
        >
          <Smartphone className="h-4 w-4" />
          Panduan Lengkap &amp; Versi
        </button>
      </div>

      <p
        className={`relative mt-3 text-[11px] ${
          isPrimaryHero ? 'text-emerald-100/90' : 'text-slate-500'
        }`}
      >
        Catatan iOS: File installer <code>.apk</code> hanya berjalan di Android. Di iPhone/iPad, Safari PWA adalah jalur resmi Apple agar KasKU terpasang aman tanpa sideloading.
      </p>
    </section>
  );

  const renderAndroidSection = (isPrimaryHero: boolean) => (
    <section
      key="android-section"
      className={
        isPrimaryHero
          ? `glass-hero relative overflow-hidden rounded-3xl bg-gradient-to-br p-6 text-white sm:p-8 ${palette.heroGradient}`
          : 'glass-card rounded-3xl p-5 sm:p-6'
      }
    >
      {isPrimaryHero && (
        <div
          aria-hidden="true"
          className="pointer-events-none absolute -top-12 -right-12 h-44 w-44 rounded-full bg-white/15 blur-2xl"
        />
      )}

      <div className="relative flex items-center gap-3">
        <div
          className={`flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl p-1.5 shadow-md ${
            isPrimaryHero ? 'bg-white/95' : 'bg-emerald-50 border border-emerald-100'
          }`}
        >
          <img
            src="/icons/icon-192.png"
            alt="Ikon Aplikasi KasKU"
            className="h-full w-full rounded-xl object-contain"
          />
        </div>
        <div>
          <span
            className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
              isPrimaryHero
                ? 'bg-white/20 text-white backdrop-blur-sm'
                : 'bg-emerald-100 text-emerald-800'
            }`}
          >
            <ShieldCheck className="h-3 w-3" />
            Android • Aplikasi Web PWA &amp; Validasi SHA-256 APK
          </span>
          <h2
            className={`mt-1 font-extrabold tracking-tight ${
              isPrimaryHero ? 'text-2xl text-white sm:text-3xl' : 'text-lg text-slate-900'
            }`}
          >
            Pasang &amp; Verifikasi KasKU Android
          </h2>
        </div>
      </div>

      <p
        className={`relative mt-3 text-xs leading-relaxed sm:text-sm ${
          isPrimaryHero ? 'text-emerald-50/95' : 'text-slate-600'
        }`}
      >
        {apkAvailable
          ? 'Browser otomatis memverifikasi checksum SHA-256 terhadap data resmi di server sebelum file KasKU.apk disimpan ke HP Anda.'
          : 'Pasang KasKU langsung lewat Chrome Android (PWA), atau verifikasi keaslian file KasKU.apk yang Anda terima terhadap checksum SHA-256 resmi di bawah.'}
      </p>

      <div className="relative mt-4 flex flex-wrap gap-2 text-[11px] font-semibold">
        <span
          className={`rounded-full px-3 py-1 ${
            isPrimaryHero ? 'glass-hero-tile text-white' : 'glass-card-subtle text-slate-800'
          }`}
        >
          Versi {apkMeta?.versionName || '1.0'}
        </span>
        <span
          className={`font-money rounded-full px-3 py-1 ${
            isPrimaryHero ? 'glass-hero-tile text-white' : 'glass-card-subtle text-slate-800'
          }`}
        >
          {apkMeta?.packageId || 'com.aistudio.kaskelas.mvrqzk'}
        </span>
        {apkMeta?.sizeLabel && (
          <span
            className={`font-money rounded-full px-3 py-1 ${
              isPrimaryHero ? 'glass-hero-tile text-white' : 'glass-card-subtle text-slate-800'
            }`}
          >
            {apkMeta.sizeLabel}
          </span>
        )}
        {apkMeta?.buildType === 'release' && (
          <span
            className={`inline-flex items-center gap-1 rounded-full px-3 py-1 ${
              isPrimaryHero
                ? 'bg-emerald-300/30 text-white'
                : 'bg-emerald-100 text-emerald-900'
            }`}
          >
            <ShieldCheck className="h-3 w-3" />
            Release Signed
          </span>
        )}
        {expectedSha256 && (
          <span
            className={`inline-flex items-center gap-1 rounded-full px-3 py-1 ${
              isPrimaryHero
                ? 'bg-emerald-300/25 text-white'
                : 'bg-emerald-100 text-emerald-900'
            }`}
          >
            <ShieldCheck className="h-3 w-3" />
            SHA-256 Resmi Aktif
          </span>
        )}
      </div>

      {/* Official SHA-256 Checksum Preview */}
      {expectedSha256 && (
        <div
          className={`relative mt-4 rounded-2xl p-3.5 ${
            isPrimaryHero ? 'glass-hero-tile text-white' : 'glass-card-subtle text-slate-800'
          }`}
        >
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span className="text-[11px] font-bold uppercase tracking-wider opacity-90">
              Checksum SHA-256 Resmi (apk-meta.json)
            </span>
            <button
              type="button"
              onClick={() => void handleCopySha256()}
              className={`inline-flex min-h-8 items-center gap-1 rounded-lg px-2.5 text-[11px] font-bold transition ${
                isPrimaryHero
                  ? 'bg-white/20 text-white hover:bg-white/30'
                  : 'bg-white text-emerald-800 border border-emerald-200 hover:bg-emerald-50'
              }`}
            >
              {copiedSha ? <Check className="h-3 w-3" /> : <Copy className="h-3 w-3" />}
              {copiedSha ? 'SHA-256 Tersalin' : 'Salin SHA-256'}
            </button>
          </div>
          <p className="font-money mt-1.5 break-all text-[11px] leading-relaxed opacity-95">
            {expectedSha256}
          </p>
        </div>
      )}

      {/* Active Download & Hash Progress Box */}
      {isBusy && (
        <div
          role="status"
          className={`relative mt-4 rounded-2xl p-4 ${
            isPrimaryHero
              ? 'bg-white/18 text-white border border-white/30 backdrop-blur-sm'
              : 'bg-sky-50/90 text-slate-900 border border-sky-200'
          }`}
        >
          <div className="flex items-center justify-between gap-3">
            <div className="flex items-center gap-2 text-xs font-bold">
              <Loader2 className="h-4 w-4 animate-spin shrink-0" />
              <span>
                {verification.phase === 'downloading'
                  ? `Mengunduh KasKU.apk... ${
                      verification.totalBytes > 0 ? `${verification.progressPercent}%` : ''
                    }`
                  : 'Memverifikasi integritas SHA-256 di browser...'}
              </span>
            </div>
            <button
              type="button"
              onClick={handleCancelDownload}
              className={`inline-flex min-h-8 items-center gap-1 rounded-lg px-2.5 text-[11px] font-bold ${
                isPrimaryHero
                  ? 'bg-white/20 text-white hover:bg-white/30'
                  : 'bg-white text-slate-700 border border-slate-200 hover:bg-slate-100'
              }`}
            >
              <X className="h-3 w-3" />
              Batalkan
            </button>
          </div>

          <div
            className={`mt-2.5 h-2.5 w-full overflow-hidden rounded-full ${
              isPrimaryHero ? 'bg-white/25' : 'bg-sky-200/80'
            }`}
          >
            <div
              className={`h-full rounded-full transition-all duration-150 ${
                isPrimaryHero ? 'bg-white' : 'bg-emerald-600'
              }`}
              style={{
                width:
                  verification.phase === 'hashing'
                    ? '100%'
                    : `${Math.max(4, verification.progressPercent)}%`,
              }}
            />
          </div>

          <p className="font-money mt-1.5 text-[11px] opacity-90">
            {formatBytesReadable(verification.loadedBytes)}
            {verification.totalBytes > 0
              ? ` / ${formatBytesReadable(verification.totalBytes)}`
              : ''}
          </p>
        </div>
      )}

      {/* Verification Success Banner */}
      {verification.phase === 'verified' && (
        <div
          role="status"
          className={`relative mt-4 rounded-2xl p-4 text-xs ${
            isPrimaryHero
              ? 'border border-emerald-200/60 bg-emerald-950/35 text-white backdrop-blur-sm'
              : 'border border-emerald-200 bg-emerald-50/90 text-emerald-950'
          }`}
        >
          <div className="flex items-start gap-2.5">
            <CheckCircle2 className="mt-0.5 h-4.5 w-4.5 shrink-0 text-emerald-300" />
            <div className="min-w-0 flex-1">
              <p className="font-extrabold">
                Terverifikasi SHA-256 ✓ ({verification.checkedFileName || 'KasKU.apk'}) asli &amp; siap dipasang
              </p>
              <p className="font-money mt-1 text-[11px] opacity-90">
                SHA-256: {shortSha256(verification.actualSha256)}
              </p>
            </div>
          </div>
        </div>
      )}

      {/* Verification Mismatch or Error Banner */}
      {(verification.phase === 'mismatch' || verification.phase === 'error') && (
        <div
          role="alert"
          className="relative mt-4 rounded-2xl border border-rose-300 bg-rose-50/95 p-4 text-xs text-rose-950 shadow-sm"
        >
          <div className="flex items-start gap-2.5">
            <ShieldAlert className="mt-0.5 h-4.5 w-4.5 shrink-0 text-rose-700" />
            <div className="min-w-0 flex-1 space-y-1.5">
              <p className="font-extrabold text-rose-900">
                {verification.phase === 'mismatch'
                  ? 'Validasi SHA-256 Gagal! File Tidak Cocok'
                  : 'Gagal Memproses Unduhan Terverifikasi'}
              </p>
              <p className="leading-relaxed text-rose-800">{verification.errorMessage}</p>
              {verification.phase === 'mismatch' && (
                <div className="font-money space-y-1 rounded-xl bg-white/80 p-2.5 text-[10px] text-rose-900">
                  <p className="break-all">
                    <strong>Resmi:</strong> {verification.expectedSha256}
                  </p>
                  <p className="break-all">
                    <strong>Diperiksa:</strong> {verification.actualSha256}
                  </p>
                </div>
              )}
              {apkAvailable && apkMeta?.isExternalUrl && (
                <a
                  href={apkMeta.downloadUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex min-h-10 items-center gap-1.5 rounded-xl bg-rose-700 px-3.5 text-xs font-bold text-white hover:bg-rose-800"
                >
                  <ExternalLink className="h-3.5 w-3.5" />
                  Buka Tautan Unduhan Eksternal
                </a>
              )}
            </div>
          </div>
        </div>
      )}

      {/* Hidden input for local APK verification */}
      <input
        ref={localFileInputRef}
        type="file"
        accept=".apk,application/vnd.android.package-archive"
        className="hidden"
        onChange={(e) => void handleVerifyLocalFile(e)}
      />

      {/* Primary Action Buttons */}
      <div className="relative mt-5 flex flex-col gap-2.5 sm:flex-row">
        {apkAvailable ? (
          <button
            type="button"
            disabled={isBusy}
            onClick={() => void handleVerifiedApkDownload()}
            className={
              isPrimaryHero
                ? 'inline-flex min-h-12 flex-1 items-center justify-center gap-2 rounded-2xl bg-white px-5 text-sm font-extrabold text-emerald-900 shadow-lg transition hover:bg-emerald-50 disabled:opacity-65'
                : `inline-flex min-h-12 flex-1 items-center justify-center gap-2 rounded-2xl border border-white/25 px-5 text-sm font-extrabold text-white shadow-md transition disabled:opacity-65 ${palette.buttonBg}`
            }
          >
            {isBusy ? (
              <>
                <Loader2 className="h-4.5 w-4.5 animate-spin" />
                {verification.phase === 'downloading'
                  ? 'Mengunduh & Menyiapkan Cek SHA-256...'
                  : 'Memverifikasi SHA-256...'}
              </>
            ) : verification.phase === 'verified' && verifiedBlobUrlRef.current ? (
              <>
                <CheckCircle2 className="h-4.5 w-4.5" />
                Simpan Ulang APK Terverifikasi ({apkMeta?.sizeLabel || 'APK'})
              </>
            ) : verification.phase === 'mismatch' || verification.phase === 'error' ? (
              <>
                <RefreshCw className="h-4.5 w-4.5" />
                Coba Unduh &amp; Verifikasi Ulang
              </>
            ) : (
              <>
                <Download className="h-4.5 w-4.5" />
                Unduh &amp; Verifikasi APK ({apkMeta?.sizeLabel || 'Android'})
              </>
            )}
          </button>
        ) : (
          <button
            type="button"
            disabled={loadingMeta}
            onClick={canNativeInstall ? onTriggerNativeInstall : onOpenInstallGuide}
            className={
              isPrimaryHero
                ? 'inline-flex min-h-12 flex-1 items-center justify-center gap-2 rounded-2xl bg-white px-5 text-sm font-extrabold text-emerald-900 shadow-lg transition hover:bg-emerald-50'
                : `inline-flex min-h-12 flex-1 items-center justify-center gap-2 rounded-2xl border border-white/25 px-5 text-sm font-extrabold text-white shadow-md transition ${palette.buttonBg}`
            }
          >
            <Download className="h-4.5 w-4.5" />
            {loadingMeta
              ? 'Memeriksa rilis APK...'
              : canNativeInstall
              ? 'Pasang KasKU di Android (PWA)'
              : 'Pasang KasKU Web App di Android'}
          </button>
        )}

        {expectedSha256 && (
          <button
            type="button"
            disabled={isBusy}
            onClick={() => localFileInputRef.current?.click()}
            className={
              isPrimaryHero
                ? 'glass-hero-tile inline-flex min-h-12 items-center justify-center gap-2 rounded-2xl px-4 text-xs font-bold text-white transition hover:bg-white/25'
                : 'glass-pill inline-flex min-h-12 items-center justify-center gap-2 rounded-2xl px-4 text-xs font-bold text-slate-800'
            }
          >
            <FileCheck2 className="h-4 w-4" />
            Cek File .apk dari HP
          </button>
        )}
      </div>

      {!apkAvailable && !loadingMeta && isSparkRestricted && (
        <p
          className={`relative mt-3 text-[11px] leading-relaxed ${
            isPrimaryHero ? 'text-emerald-100/90' : 'text-slate-500'
          }`}
        >
          Info host: Paket gratis Firebase Hosting (Spark) tidak mengizinkan penyimpanan file <code>.apk</code> langsung di server. Anda tetap dapat memasang PWA Android di atas atau memverifikasi checksum file <code>KasKU.apk</code> yang dibagikan lewat WhatsApp/Drive.
        </p>
      )}
    </section>
  );

  const renderDesktopSection = (isPrimaryHero: boolean) => (
    <section
      key="desktop-section"
      className={
        isPrimaryHero
          ? `glass-hero relative overflow-hidden rounded-3xl bg-gradient-to-br p-6 text-white sm:p-8 ${palette.heroGradient}`
          : 'glass-card rounded-3xl p-5 sm:p-6'
      }
    >
      {isPrimaryHero && (
        <div
          aria-hidden="true"
          className="pointer-events-none absolute -top-12 -right-12 h-44 w-44 rounded-full bg-white/15 blur-2xl"
        />
      )}

      <div className="relative flex flex-col gap-4">
        <div className="flex items-start justify-between gap-3">
          <div>
            <span
              className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                isPrimaryHero
                  ? 'bg-white/20 text-white backdrop-blur-sm'
                  : 'bg-sky-100 text-sky-800'
              }`}
            >
              <Monitor className="h-3 w-3" />
              Windows 10/11 &amp; macOS
            </span>
            <h2
              className={`mt-1.5 font-extrabold tracking-tight ${
                isPrimaryHero ? 'text-2xl text-white sm:text-3xl' : 'text-base text-slate-900'
              }`}
            >
              Pasang KasKU di Komputer (Windows &amp; macOS)
            </h2>
            <p
              className={`mt-1.5 text-xs sm:text-sm ${
                isPrimaryHero ? 'text-emerald-50/95' : 'text-slate-600'
              }`}
            >
              Berjalan sebagai aplikasi desktop mandiri (PWA) dengan sinkronisasi cloud real-time, cetak laporan PDF/Excel, dan konfirmasi iuran QRIS.
            </p>
          </div>
        </div>

        <div className="flex flex-col gap-2.5 sm:flex-row">
          {canNativeInstall ? (
            <button
              type="button"
              onClick={onTriggerNativeInstall}
              className={
                isPrimaryHero
                  ? 'inline-flex min-h-12 flex-1 items-center justify-center gap-2 rounded-2xl bg-white px-5 text-sm font-extrabold text-emerald-900 shadow-lg transition hover:bg-emerald-50'
                  : `inline-flex min-h-12 flex-1 items-center justify-center gap-2 rounded-2xl border border-white/25 px-5 text-sm font-bold text-white shadow-md transition ${palette.buttonBg}`
              }
            >
              <Download className="h-4 w-4" />
              Pasang Aplikasi Desktop Sekarang
            </button>
          ) : (
            <button
              type="button"
              onClick={onOpenInstallGuide}
              className={
                isPrimaryHero
                  ? 'inline-flex min-h-12 flex-1 items-center justify-center gap-2 rounded-2xl bg-white px-5 text-sm font-extrabold text-emerald-900 shadow-lg transition hover:bg-emerald-50'
                  : `inline-flex min-h-12 flex-1 items-center justify-center gap-2 rounded-2xl border border-white/25 px-5 text-sm font-bold text-white shadow-md transition ${palette.buttonBg}`
              }
            >
              <Laptop className="h-4 w-4" />
              Panduan Pasang Windows / Mac
            </button>
          )}

          <button
            type="button"
            onClick={onGoHome}
            className={
              isPrimaryHero
                ? 'glass-hero-tile inline-flex min-h-12 items-center justify-center gap-2 rounded-2xl px-4 text-xs font-bold text-white transition hover:bg-white/25'
                : 'glass-pill inline-flex min-h-12 items-center justify-center gap-2 rounded-2xl px-4 text-xs font-bold text-slate-800'
            }
          >
            <ExternalLink className="h-4 w-4" />
            Buka Versi Web
          </button>
        </div>

        <div className="grid gap-2.5 pt-1 sm:grid-cols-2">
          <div
            className={`rounded-2xl p-3 ${
              isPrimaryHero ? 'glass-hero-tile text-white' : 'glass-card-subtle text-slate-800'
            }`}
          >
            <div className="flex items-center gap-1.5 text-xs font-bold">
              <Monitor className="h-3.5 w-3.5" />
              Windows 10/11 (Edge / Chrome)
            </div>
            <p
              className={`mt-1 text-[11px] leading-snug ${
                isPrimaryHero ? 'text-emerald-50/90' : 'text-slate-600'
              }`}
            >
              Klik ikon <strong>Install (+)</strong> di sebelah kanan bilah alamat browser.
            </p>
          </div>
          <div
            className={`rounded-2xl p-3 ${
              isPrimaryHero ? 'glass-hero-tile text-white' : 'glass-card-subtle text-slate-800'
            }`}
          >
            <div className="flex items-center gap-1.5 text-xs font-bold">
              <Laptop className="h-3.5 w-3.5" />
              macOS (Safari / Chrome)
            </div>
            <p
              className={`mt-1 text-[11px] leading-snug ${
                isPrimaryHero ? 'text-emerald-50/90' : 'text-slate-600'
              }`}
            >
              Di Safari buka menu <strong>File → Add to Dock</strong> untuk ikon langsung di Dock.
            </p>
          </div>
        </div>
      </div>
    </section>
  );

  const orderedSections =
    selectedPlatform === 'ios'
      ? [renderIosSection(true), renderAndroidSection(false), renderDesktopSection(false)]
      : selectedPlatform === 'desktop'
      ? [renderDesktopSection(true), renderAndroidSection(false), renderIosSection(false)]
      : [renderAndroidSection(true), renderIosSection(false), renderDesktopSection(false)];

  return (
    <div className="mx-auto max-w-2xl space-y-5 px-4 pt-6 sm:px-6">
      {/* Top action bar */}
      <div className="flex flex-wrap items-center justify-between gap-2.5">
        <button
          type="button"
          onClick={onGoHome}
          className="glass-pill inline-flex min-h-11 items-center gap-2 rounded-2xl px-4 text-xs font-bold text-slate-800"
        >
          <ArrowLeft className="h-4 w-4" />
          Beranda KasKU
        </button>

        <button
          type="button"
          onClick={() => void handleCopyDownloadLink()}
          className="glass-pill inline-flex min-h-11 items-center gap-2 rounded-2xl px-4 text-xs font-bold text-emerald-800"
        >
          {copiedLink ? (
            <>
              <Check className="h-4 w-4" />
              Link Tersalin
            </>
          ) : (
            <>
              <Copy className="h-4 w-4" />
              Salin Link Download
            </>
          )}
        </button>
      </div>

      {/* Automatic Device Priority Switcher */}
      <div className="glass-card-subtle flex flex-col gap-2.5 rounded-2xl p-3 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex items-center gap-2 text-xs font-bold text-slate-700">
          <Sparkles className="h-3.5 w-3.5 shrink-0 text-emerald-700" />
          <span>
            Perangkat terdeteksi:{' '}
            <strong className="text-slate-950">{device.label}</strong>
          </span>
        </div>

        <div
          className="flex flex-wrap gap-1.5"
          role="tablist"
          aria-label="Prioritas perangkat unduhan"
        >
          {(
            [
              { id: 'ios', label: 'iPhone / iPad' },
              { id: 'android', label: 'Android' },
              { id: 'desktop', label: 'Windows / Mac' },
            ] as const
          ).map((item) => {
            const active = selectedPlatform === item.id;
            return (
              <button
                key={item.id}
                type="button"
                role="tab"
                aria-selected={active}
                onClick={() => setSelectedPlatform(item.id)}
                className={`min-h-9 rounded-xl px-3 text-[11px] font-bold transition ${
                  active
                    ? 'bg-emerald-700 text-white shadow-sm'
                    : 'bg-white/75 text-slate-700 hover:bg-white'
                }`}
              >
                {item.label}
              </button>
            );
          })}
        </div>
      </div>

      {/* Prioritized Platform Cards */}
      {orderedSections}
    </div>
  );
}
