// Reine Logik: entscheidet, wer welche Nachricht bekommt. Ohne Netz, damit sie testbar ist.
export function zurich(now) {
  const f = new Intl.DateTimeFormat('en-CA', { timeZone: 'Europe/Zurich', year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', hourCycle: 'h23' });
  const p = Object.fromEntries(f.formatToParts(now).map(x => [x.type, x.value]));
  return { day: `${p.year}-${p.month}-${p.day}`, hour: +p.hour };
}

const cut = (s, n) => (s.length > n ? s.slice(0, n - 1) + '…' : s);

// todos: Liste, subs: Array von Konto-IDs mit Abo, names: {id: Name}, meta: {lastRun, dueDay}
export function plan(todos, subs, names, meta, now) {
  const out = {}; // uid -> [{title, body, tag}]
  const add = (uid, m) => { if (subs.includes(uid)) (out[uid] = out[uid] || []).push(m); };
  const open = todos.filter(t => !t.done && !t.archived);
  const z = zurich(now);

  // 1) Neu zugewiesen
  for (const t of open) {
    const at = t.nts || t.ts || 0;
    if (!t.by || at <= (meta.lastRun || 0)) continue;
    const who = names[t.by] || 'Dein Partner';
    const to = t.shared ? subs.filter(u => u !== t.by) : (t.owner && t.owner !== t.by ? [t.owner] : []);
    for (const u of to) add(u, { title: t.shared ? `${who}: für Alle` : `${who} hat dir etwas zugewiesen`, body: cut(t.text || '', 120), tag: 'a-' + t.id });
  }

  // 2) Übersicht um 8 und um 12 Uhr: fällig, überfällig und offen ohne Datum
  const SLOTS = [8, 12];
  let done = meta.dueDay === z.day ? (meta.dueDone || [8]) : [];
  const pending = SLOTS.filter(h => z.hour >= h && !done.includes(h));
  if (pending.length) {
    done = [...new Set([...done, ...SLOTS.filter(h => z.hour >= h)])];
    for (const u of subs) {
      const mine = open.filter(t => (t.owner === u || t.shared) && (!t.due || t.due <= z.day))
        .sort((p, q) => (p.due || '9999').localeCompare(q.due || '9999'));
      if (!mine.length) continue;
      const late = mine.filter(t => t.due && t.due < z.day).length;
      const list = mine.slice(0, 3).map(t => t.text).join(', ') + (mine.length > 3 ? ` +${mine.length - 3}` : '');
      add(u, { title: mine.length === 1 ? '1 To-do offen' : `${mine.length} To-dos offen`, body: cut(list + (late ? ` (${late} überfällig)` : ''), 140), tag: 'due-' + z.day + '-' + z.hour });
    }
  }
  return { out, dueDay: z.day, dueDone: done };
}
