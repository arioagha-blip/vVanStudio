export function formatRupiah(amount: number | undefined | null): string {
  const num = Number(amount || 0);
  const abs = Math.abs(Math.round(num));
  const formatted = new Intl.NumberFormat('id-ID').format(abs);
  return `${num < 0 ? '-Rp ' : 'Rp '}${formatted}`;
}

export function formatTimestampLabel(ts: unknown): string {
  if (!ts) return 'Baru saja';
  if (typeof ts === 'string') return ts;
  let millis: number | null = null;
  if (typeof ts === 'object' && ts !== null) {
    const record = ts as { seconds?: number; toMillis?: () => number };
    if (typeof record.toMillis === 'function') {
      millis = record.toMillis();
    } else if (typeof record.seconds === 'number') {
      millis = record.seconds * 1000;
    }
  }
  if (!millis) return 'Baru saja';
  return new Intl.DateTimeFormat('id-ID', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  }).format(new Date(millis));
}

export function timestampSeconds(ts: unknown): number {
  if (!ts || typeof ts !== 'object') return 0;
  const record = ts as { seconds?: number; toMillis?: () => number };
  if (typeof record.seconds === 'number') return record.seconds;
  if (typeof record.toMillis === 'function') return Math.floor(record.toMillis() / 1000);
  return 0;
}

export function normalizeClassCode(raw: string): string {
  const str = String(raw || '').trim();
  const match = str.match(/[?&](?:kode|code)=([A-Za-z0-9]+)/i);
  const candidate = match ? match[1] : str;
  return candidate.toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 16);
}

export function safeImageDataUrl(rawValue: unknown): string {
  if (typeof rawValue !== 'string') return '';
  let raw = rawValue.trim();
  if (!raw) return '';
  let mime = 'image/jpeg';
  const dataUriMatch = raw.match(/^data:(image\/(?:jpeg|jpg|png|webp));base64,([A-Za-z0-9+/=\s]+)$/i);
  if (dataUriMatch) {
    mime = dataUriMatch[1].toLowerCase() === 'image/jpg' ? 'image/jpeg' : dataUriMatch[1].toLowerCase();
    raw = dataUriMatch[2];
  }
  const clean = raw.replace(/\s+/g, '');
  if (clean.length < 10 || clean.length > 400000) return '';
  if (!/^[A-Za-z0-9+/=]+$/.test(clean)) return '';
  return `data:${mime};base64,${clean}`;
}

export async function compressImageFileToBase64(file: File, maxBase64Chars = 330000): Promise<string> {
  const imageUrl = URL.createObjectURL(file);
  try {
    const img = await new Promise<HTMLImageElement>((resolve, reject) => {
      const el = new Image();
      el.onload = () => resolve(el);
      el.onerror = () => reject(new Error('Gagal membaca gambar bukti transfer.'));
      el.src = imageUrl;
    });

    const maxDim = 1080;
    const scale = Math.min(1, maxDim / Math.max(img.width, img.height));
    const width = Math.max(1, Math.round(img.width * scale));
    const height = Math.max(1, Math.round(img.height * scale));

    const canvas = document.createElement('canvas');
    canvas.width = width;
    canvas.height = height;
    const ctx = canvas.getContext('2d');
    if (!ctx) throw new Error('Browser tidak mendukung pemrosesan gambar.');
    ctx.drawImage(img, 0, 0, width, height);

    let quality = 0.82;
    let base64 = '';
    while (quality >= 0.35) {
      const dataUrl = canvas.toDataURL('image/jpeg', quality);
      base64 = dataUrl.split(',')[1] || '';
      if (base64.length <= maxBase64Chars) {
        return base64;
      }
      quality -= 0.12;
    }

    if (base64.length > maxBase64Chars) {
      throw new Error('Ukuran gambar masih terlalu besar (>350KB). Pilih gambar yang lebih kecil.');
    }
    return base64;
  } finally {
    URL.revokeObjectURL(imageUrl);
  }
}

export function downloadBase64Image(rawBase64: string, filename: string): boolean {
  const safeUrl = safeImageDataUrl(rawBase64);
  if (!safeUrl) return false;
  const link = document.createElement('a');
  link.href = safeUrl;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  return true;
}

export function createFirestoreDocId(prefix: string): string {
  const randomPart =
    typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function'
      ? crypto.randomUUID().replace(/-/g, '').slice(0, 14)
      : `${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 10)}`;
  return `${prefix}_${randomPart}`.replace(/[^a-zA-Z0-9_-]/g, '');
}
