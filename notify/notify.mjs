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

const [pushSnap, todoSnap, memSnap] = await Promise.all([db.collection('push').get(), db.collection('todos').get(), db.collection('members').get()]);
const subDocs = {};
pushSnap.forEach(d => { if (d.data().sub) subDocs[d.id] = d.data().sub; });
const names = {};
memSnap.forEach(d => { if (d.data().name) names[d.id] = d.data().name; });
const todos = todoSnap.docs.map(d => d.data());

const { out, dueDay, dueDone } = plan(todos, Object.keys(subDocs), names, meta, new Date());

let sent = 0;
for (const [uid, msgs] of Object.entries(out)) {
  for (const m of msgs.slice(0, 5)) {
    try {
      await webpush.sendNotification(subDocs[uid], JSON.stringify({ ...m, url: './#todos' }), { TTL: 6 * 3600 });
      sent++;
    } catch (e) {
      console.log('Senden fehlgeschlagen', uid, e.statusCode || e.message);
      if (e.statusCode === 404 || e.statusCode === 410) { await db.doc('push/' + uid).delete(); break; }
    }
  }
}
await metaRef.set({ lastRun: started, dueDay, dueDone });
console.log(`Fertig: ${sent} Nachricht(en), ${Object.keys(subDocs).length} Gerät(e).`);
