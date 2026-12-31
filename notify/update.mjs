// Meldet eine neue Android-App: Version nach config/app (Hinweis in der App) und eine Nachricht an die Android-Handys.
// Aufruf im Workflow «Android-Release» (Branch download) mit VERSION, zum Beispiel 1.36.
import admin from 'firebase-admin';
import webpush from 'web-push';

const { FIREBASE_SERVICE_ACCOUNT, VAPID_PUBLIC_KEY, VAPID_PRIVATE_KEY, VERSION } = process.env;
const v = Number(/^1\.(\d+)$/.exec((VERSION || '').trim())?.[1]);
if (!v) { console.error('VERSION fehlt oder ist ungültig.'); process.exit(1); }
admin.initializeApp({ credential: admin.credential.cert(JSON.parse(FIREBASE_SERVICE_ACCOUNT)) });
const db = admin.firestore();
await db.doc('config/app').set({ v, ts: Date.now() });

webpush.setVapidDetails('mailto:noreply@example.com', VAPID_PUBLIC_KEY, VAPID_PRIVATE_KEY);
const msg = JSON.stringify({ title: 'Neue Version der Android-App', body: `Version 1.${v} ist da. Antippen und herunterladen.`, tag: 'update', url: './#einkauf' });
let sent = 0;
for (const d of (await db.collection('push').get()).docs) {
  const sub = d.data().sub;
  if (!sub || !/googleapis\.com$/.test(new URL(sub.endpoint).hostname)) continue; // iPhone braucht keine Android-App
  try { await webpush.sendNotification(sub, msg, { TTL: 3 * 86400 }); sent++; }
  catch (e) { console.log('Senden fehlgeschlagen', e.statusCode || e.message); }
}
console.log(`Version 1.${v} gemeldet, ${sent} Nachricht(en).`);
