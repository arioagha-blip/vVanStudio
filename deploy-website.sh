#!/usr/bin/env bash
set -euo pipefail

echo "============================================"
echo "  KasKU — Bangun & Terbitkan Website"
echo "============================================"

if [ ! -f "firebase.json" ] || [ ! -d "web-monitor" ]; then
  FOUND_DIR="$(find . -maxdepth 3 -name "firebase.json" -print -quit | xargs -r dirname || true)"
  if [ -n "${FOUND_DIR}" ] && [ -d "${FOUND_DIR}/web-monitor" ]; then
    cd "${FOUND_DIR}"
  else
    echo "Folder project KasKU (firebase.json & web-monitor) tidak ditemukan di direktori ini."
    exit 1
  fi
fi

SPARK_MODE=1
if [ "${1:-}" = "--blaze" ]; then
  SPARK_MODE=0
fi

if [ ! -d "web-monitor/node_modules" ]; then
  echo "1/4 Menginstal paket website..."
  npm --prefix web-monitor install --no-audit --no-fund
else
  echo "1/4 Paket website sudah siap."
fi

echo "2/4 Membangun website + checksum SHA-256..."
SPARK_HOSTING="${SPARK_MODE}" npm --prefix web-monitor run build

if command -v firebase >/dev/null 2>&1; then
  FIREBASE_CMD=(firebase)
else
  FIREBASE_CMD=(npx --yes firebase-tools)
fi

echo "3/4 Memeriksa login akun Google Firebase..."
if ! "${FIREBASE_CMD[@]}" login:list 2>/dev/null | grep -q "@"; then
  echo "Silakan login sekali menggunakan akun Google pemilik project (arioagha@gmail.com)..."
  if [ -n "${CLOUD_SHELL:-}" ]; then
    "${FIREBASE_CMD[@]}" login --no-localhost
  else
    "${FIREBASE_CMD[@]}" login
  fi
fi

echo "4/4 Menerbitkan ke Firebase Hosting (gen-lang-client-0505445186)..."
"${FIREBASE_CMD[@]}" deploy --only hosting --project gen-lang-client-0505445186

echo ""
echo "Selesai! Website aktif di:"
echo "  - Halaman utama : https://gen-lang-client-0505445186.web.app"
echo "  - Halaman unduh : https://gen-lang-client-0505445186.web.app/download"
