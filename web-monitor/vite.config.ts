import { createHash } from 'node:crypto';
import {
  copyFileSync,
  existsSync,
  mkdirSync,
  readFileSync,
  rmSync,
  statSync,
  writeFileSync,
} from 'node:fs';
import { resolve } from 'node:path';
import { defineConfig, type Plugin } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';

function createBuildVersion(): string {
  const iso = new Date().toISOString();
  return iso.replace(/[-:]/g, '').replace('T', '-').slice(0, 15);
}

const buildVersion = createBuildVersion();

function formatBytesToMb(bytes: number): string {
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

function readExternalApkUrl(): string {
  const envUrl = (process.env.VITE_APK_DOWNLOAD_URL || '').trim();
  if (envUrl) return envUrl;
  const urlFile = resolve(__dirname, 'apk-download-url.txt');
  if (!existsSync(urlFile)) return '';
  const line = readFileSync(urlFile, 'utf8')
    .split(/\r?\n/)
    .map((l) => l.trim())
    .find((l) => l.length > 0 && !l.startsWith('#'));
  return line || '';
}

function kaskuVersionStampPlugin(version: string): Plugin {
  return {
    name: 'kasku-version-stamp',
    closeBundle() {
      const distDir = resolve(__dirname, 'dist');
      const versionPath = resolve(distDir, 'version.json');
      writeFileSync(
        versionPath,
        JSON.stringify({ version, builtAt: new Date().toISOString() }, null, 2),
        'utf8'
      );

      const swPath = resolve(distDir, 'sw.js');
      if (existsSync(swPath)) {
        const swContent = readFileSync(swPath, 'utf8').replace(
          /__KASKU_BUILD_VERSION__/g,
          version
        );
        writeFileSync(swPath, swContent, 'utf8');
      }

      // Compute APK metadata & SHA-256; omit binary .apk when building for Firebase Spark plan
      const downloadsDir = resolve(distDir, 'downloads');
      mkdirSync(downloadsDir, { recursive: true });
      const targetApk = resolve(downloadsDir, 'KasKU.apk');
      const isSparkHosting = process.env.SPARK_HOSTING === '1';
      const externalApkUrl = readExternalApkUrl();
      const apkCandidates = [
        resolve(__dirname, '../.build-outputs/app-debug.apk'),
        resolve(__dirname, '../app/build/outputs/apk/release/app-release.apk'),
        resolve(__dirname, '../app/build/outputs/apk/debug/app-debug.apk'),
        resolve(__dirname, 'public/downloads/KasKU.apk'),
      ]
        .filter((candidate) => existsSync(candidate))
        .map((candidate) => ({ path: candidate, mtimeMs: statSync(candidate).mtimeMs }))
        .sort((a, b) => b.mtimeMs - a.mtimeMs);
      const sourceApk = apkCandidates[0]?.path;

      let sizeBytes = 0;
      let sizeLabel = '';
      let sha256 = '';
      if (sourceApk) {
        const stats = statSync(sourceApk);
        sizeBytes = stats.size;
        sizeLabel = sizeBytes > 0 ? formatBytesToMb(sizeBytes) : '';
        sha256 =
          sizeBytes > 0
            ? createHash('sha256').update(readFileSync(sourceApk)).digest('hex')
            : '';
      }

      const canHostLocalApk = Boolean(sourceApk && sizeBytes > 0 && !isSparkHosting);
      if (canHostLocalApk && sourceApk) {
        if (sourceApk !== targetApk) {
          copyFileSync(sourceApk, targetApk);
        }
      } else if (existsSync(targetApk)) {
        rmSync(targetApk, { force: true });
      }

      const hasExternalUrl = externalApkUrl.startsWith('http://') || externalApkUrl.startsWith('https://');
      const apkMeta: Record<string, unknown> = {
        available: hasExternalUrl || canHostLocalApk,
        fileName: 'KasKU.apk',
        downloadUrl: hasExternalUrl
          ? externalApkUrl
          : canHostLocalApk
          ? '/downloads/KasKU.apk'
          : '',
        isExternalUrl: hasExternalUrl,
        hostingRestriction: !hasExternalUrl && isSparkHosting ? 'firebase-spark' : '',
        sizeBytes,
        sizeLabel,
        sha256,
        versionName: '1.0',
        packageId: 'com.aistudio.kaskelas.mvrqzk',
        builtAt: new Date().toISOString(),
      };

      writeFileSync(
        resolve(downloadsDir, 'apk-meta.json'),
        JSON.stringify(apkMeta, null, 2),
        'utf8'
      );
    },
  };
}

export default defineConfig({
  base: '/',
  define: {
    __APP_BUILD_VERSION__: JSON.stringify(buildVersion),
  },
  plugins: [react(), tailwindcss(), kaskuVersionStampPlugin(buildVersion)],
  build: {
    outDir: 'dist',
    emptyOutDir: true,
  },
});
