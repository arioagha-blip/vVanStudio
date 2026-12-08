/**
 * Untuk hosting statis di luar Firebase Hosting (misalnya Netlify, Cloudflare Pages, Vercel, atau GitHub Pages).
 * Salin file ini menjadi `firebase-config.js` di folder `web-monitor/public/` sebelum build/deploy,
 * lalu isi `apiKey` dan `appId` dari Firebase Console -> Project Settings -> Your apps (</>).
 *
 * Alternatif tanpa mengedit file: isi Environment Variables di dashboard Netlify/Cloudflare/Vercel:
 *   VITE_FIREBASE_API_KEY=...
 *   VITE_FIREBASE_APP_ID=...
 * lalu Trigger deploy.
 *
 * Catatan: Saat di-deploy ke Firebase Hosting (`firebase deploy --only hosting`),
 * KasKU Portal otomatis memuat `/__/firebase/init.json` tanpa memerlukan file ini.
 */
window.KASKU_FIREBASE_CONFIG = {
  apiKey: "",
  authDomain: "gen-lang-client-0505445186.firebaseapp.com",
  projectId: "gen-lang-client-0505445186",
  storageBucket: "gen-lang-client-0505445186.firebasestorage.app",
  messagingSenderId: "611636169558",
  appId: ""
};
