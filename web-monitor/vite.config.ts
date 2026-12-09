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

function readProjectFirebaseDefaults(): Record<string, string> {
  const googleServicesPath = resolve(__dirname, '../app/google-services.json');
  if (!existsSync(googleServicesPath)) return {};
  try {
    const parsed = JSON.parse(readFileSync(googleServicesPath, 'utf8')) as {
      project_info?: {
        project_number?: string;
        project_id?: string;
        storage_bucket?: string;
      };
      client?: Array<{
        api_key?: Array<{ current_key?: string }>;
      }>;
    };
    const projectId = parsed.project_info?.project_id?.trim() || '';
    const storageBucket = parsed.project_info?.storage_bucket?.trim() || '';
    const messagingSenderId = parsed.project_info?.project_number?.trim() || '';
    const apiKey =
      parsed.client?.find((c) => c.api_key?.[0]?.current_key)?.api_key?.[0]?.current_key?.trim() ||
      '';
    if (!projectId) return {};
    return {
      ...(apiKey ? { apiKey } : {}),
      authDomain: `${projectId}.firebaseapp.com`,
      projectId,
      ...(storageBucket ? { storageBucket } : {}),
      ...(messagingSenderId ? { messagingSenderId } : {}),
    };
  } catch {
    return {};
  }
}

const defaultFirebaseConfig = readProjectFirebaseDefaults();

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

      const releaseGradleApk = resolve(__dirname, '../app/build/outputs/apk/release/app-release.apk');
      const publicApk = resolve(__dirname, 'public/downloads/KasKU.apk');
      const releaseMarkerPath = resolve(__dirname, 'public/downloads/release-marker.json');
      let publicIsRelease = false;
      if (existsSync(releaseMarkerPath)) {
        try {
          const marker = JSON.parse(readFileSync(releaseMarkerPath, 'utf8')) as { buildType?: string };
          publicIsRelease = marker.buildType === 'release';
        } catch {
          publicIsRelease = false;
        }
      }

      let sourceApk: string | undefined;
      let buildType: 'release' | 'debug' = 'debug';
      if (existsSync(releaseGradleApk)) {
        sourceApk = releaseGradleApk;
        buildType = 'release';
      } else if (existsSync(publicApk) && publicIsRelease) {
        sourceApk = publicApk;
        buildType = 'release';
      } else {
        const debugCandidates = [
          resolve(__dirname, '../.build-outputs/app-debug.apk'),
          resolve(__dirname, '../app/build/outputs/apk/debug/app-debug.apk'),
          publicApk,
        ]
          .filter((candidate) => existsSync(candidate))
          .map((candidate) => ({ path: candidate, mtimeMs: statSync(candidate).mtimeMs }))
          .sort((a, b) => b.mtimeMs - a.mtimeMs);
        sourceApk = debugCandidates[0]?.path;
        buildType = 'debug';
      }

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
        buildType,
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

      // Ensure direct sub-route entrypoints exist even if host ignores rewrite rules
      const builtIndexPath = resolve(distDir, 'index.html');
      if (existsSync(builtIndexPath)) {
        const builtIndexHtml = readFileSync(builtIndexPath, 'utf8');
        for (const subRoute of ['privasi', 'privacy-policy', 'download', 'unduh']) {
          const subDir = resolve(distDir, subRoute);
          mkdirSync(subDir, { recursive: true });
          writeFileSync(resolve(subDir, 'index.html'), builtIndexHtml, 'utf8');
        }
        writeFileSync(resolve(distDir, '404.html'), builtIndexHtml, 'utf8');
      }
    },
  };
}

export default defineConfig({
  base: '/',
  define: {
    __APP_BUILD_VERSION__: JSON.stringify(buildVersion),
    __KASKU_DEFAULT_FIREBASE_CONFIG__: JSON.stringify(defaultFirebaseConfig),
  },
  plugins: [react(), tailwindcss(), kaskuVersionStampPlugin(buildVersion)],
  build: {
    outDir: 'dist',
    emptyOutDir: true,
  },
});
