#!/usr/bin/env bash
set -euo pipefail

echo "=================================================="
echo "  KasKU — Bangun & Terbitkan ke Hosting Gratis"
echo "  (Netlify / Cloudflare Pages — APK + Web Lengkap)"
echo "=================================================="

if [ ! -d "web-monitor" ]; then
  FOUND_DIR="$(find . -maxdepth 3 -name "web-monitor" -type d -print -quit | xargs -r dirname || true)"
  if [ -n "${FOUND_DIR}" ] && [ -d "${FOUND_DIR}/web-monitor" ]; then
    cd "${FOUND_DIR}"
  else
    echo "Folder web-monitor tidak ditemukan."
    exit 1
  fi
fi

if [ ! -d "web-monitor/node_modules" ]; then
  echo "1/3 Menginstal paket website..."
  npm --prefix web-monitor install --no-audit --no-fund
else
  echo "1/3 Paket website sudah siap."
fi

echo "2/3 Membangun website + KasKU.apk + SHA-256 + aturan SPA..."
npm --prefix web-monitor run build

TARGET="${1:-netlify}"
if [ "${TARGET}" = "cloudflare" ]; then
  echo "3/3 Menerbitkan ke Cloudflare Pages..."
  npx --yes wrangler pages deploy web-monitor/dist --project-name kasku-portal
else
  echo "3/3 Menerbitkan ke Netlify..."
  npx --yes netlify-cli deploy --prod --dir=web-monitor/dist
fi
