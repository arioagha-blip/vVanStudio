/**
 * Opsional untuk hosting statis di luar Firebase Hosting (misalnya GitHub Pages, Netlify, atau Vercel).
 * Salin file ini menjadi `firebase-config.js` di folder `public/` (tidak perlu di-commit jika private),
 * lalu isi nilai Firebase Web App Config dari Firebase Console -> Project Settings.
 *
 * Catatan: Saat di-deploy ke Firebase Hosting (`firebase deploy --only hosting`),
 * KasKU Portal otomatis memuat `/__/firebase/init.json` tanpa memerlukan file ini.
 */
window.KASKU_FIREBASE_CONFIG = {
  apiKey: "",
  authDomain: "gen-lang-client-0505445186.firebaseapp.com",
  projectId: "gen-lang-client-0505445186",
  storageBucket: "gen-lang-client-0505445186.firebasestorage.app",
  messagingSenderId: "",
  appId: ""
};
