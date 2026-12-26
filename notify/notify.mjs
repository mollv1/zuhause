import admin from 'firebase-admin';
import webpush from 'web-push';
import { plan } from './logic.mjs';

const { FIREBASE_SERVICE_ACCOUNT, VAPID_PUBLIC_KEY, VAPID_PRIVATE_KEY } = process.env;
if (!FIREBASE_SERVICE_ACCOUNT || !VAPID_PUBLIC_KEY || !VAPID_PRIVATE_KEY) {
  console.error('Es fehlen Geheimnisse (FIREBASE_SERVICE_ACCOUNT, VAPID_PUBLIC_KEY, VAPID_PRIVATE_KEY).');
  process.exit(1);
}
admin.initializeApp({ credential: admin.credential.cert(JSON.parse(FIREBASE_SERVICE_ACCOUNT)) });
const db = admin.firestore();
webpush.setVapidDetails('mailto:noreply@example.com', VAPID_PUBLIC_KEY, VAPID_PRIVATE_KEY);

const started = Date.now();
const metaRef = db.doc('meta/notify');
const metaSnap = await metaRef.get();
const meta = metaSnap.exists ? metaSnap.data() : { lastRun: started, dueDay: null }; // erster Lauf: nichts Altes melden

const [pushSnap, todoSnap, memSnap, tripSnap] = await Promise.all([db.collection('push').get(), db.collection('todos').get(), db.collection('members').get(), db.collection('trips').get()]);
const subDocs = {};
pushSnap.forEach(d => { if (d.data().sub) subDocs[d.id] = d.data().sub; });
const names = {};
memSnap.forEach(d => { if (d.data().name) names[d.id] = d.data().name; });
const todos = todoSnap.docs.map(d => d.data());

const test = process.env.TEST === 'true';
const { out, dueDay, dueDone } = test
  ? { out: Object.fromEntries(Object.keys(subDocs).map(u => [u, [{ title: 'Test', body: 'Die Benachrichtigungen funktionieren.', tag: 'test' }]])) }
  : plan(todos, Object.keys(subDocs), names, meta, new Date(), tripSnap.docs.map(d => d.data()));

let sent = 0;
for (const [uid, msgs] of Object.entries(out)) {
  for (const m of msgs.slice(0, 5)) {
    try {
      await webpush.sendNotification(subDocs[uid], JSON.stringify({ url: './#todos', ...m }), { TTL: 6 * 3600 });
      sent++;
    } catch (e) {
      console.log('Senden fehlgeschlagen', uid, e.statusCode || e.message);
      if (e.statusCode === 404 || e.statusCode === 410) { await db.doc('push/' + uid).delete(); break; }
    }
  }
}
if (!test) {
  // Kam gar nichts an, etwa weil ein Handy neu angemeldet werden muss, bleibt die Übersicht offen
  const lost = sent === 0 && Object.keys(out).length > 0;
  await metaRef.set(lost ? { ...meta, lastRun: meta.lastRun || started } : { lastRun: started, dueDay, dueDone });
}
console.log(`Fertig: ${sent} Nachricht(en), ${Object.keys(subDocs).length} Gerät(e).`);
