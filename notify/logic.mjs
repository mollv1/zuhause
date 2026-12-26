// Reine Logik: entscheidet, wer welche Nachricht bekommt. Ohne Netz, damit sie testbar ist.
export function zurich(now) {
  const f = new Intl.DateTimeFormat('en-CA', { timeZone: 'Europe/Zurich', year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', hourCycle: 'h23' });
  const p = Object.fromEntries(f.formatToParts(now).map(x => [x.type, x.value]));
  return { day: `${p.year}-${p.month}-${p.day}`, hour: +p.hour };
}

const cut = (s, n) => (s.length > n ? s.slice(0, n - 1) + '…' : s);

const dayNo = d => Date.parse(d + 'T00:00:00Z') / 864e5;
// Fälligkeit in Worten: heute, morgen, am Freitag, am 14.1., überfällig seit gestern
export function dueText(due, today) {
  const n = dayNo(due) - dayNo(today), date = `${+due.slice(8, 10)}.${+due.slice(5, 7)}.`;
  if (n < 0) return n === -1 ? 'überfällig seit gestern' : `überfällig seit ${date}`;
  if (n === 0) return 'heute fällig';
  if (n === 1) return 'morgen fällig';
  if (n < 7) return `fällig am ${new Intl.DateTimeFormat('de-CH', { weekday: 'long', timeZone: 'UTC' }).format(new Date(due + 'T00:00:00Z'))}`;
  return `fällig am ${date}`;
}

// todos: Liste, subs: Array von Konto-IDs mit Abo, names: {id: Name}, meta: {lastRun, dueDay}
export function plan(todos, subs, names, meta, now, trips = []) {
  const out = {}; // uid -> [{title, body, tag}]
  const add = (uid, m) => { if (subs.includes(uid)) (out[uid] = out[uid] || []).push(m); };
  const open = todos.filter(t => !t.done && !t.archived);
  const z = zurich(now);

  // 0) Jemand ist am Einkaufen. Nach 45 Minuten nützt die Nachricht nichts mehr
  for (const t of trips) {
    if (!t.by || !(t.ts > (meta.lastRun || 0)) || now - t.ts > 45 * 60e3) continue;
    const m = { title: `${names[t.by] || 'Dein Partner'} ist am Einkaufen`, body: (t.store ? `Bei ${cut(t.store, 40)}. ` : '') + 'Fehlt noch etwas? Setz es auf die Liste.', tag: 'e-' + t.by, url: './#einkauf' };
    for (const u of subs) if (u !== t.by) add(u, m);
  }

  // 1) Neu zugewiesen
  for (const t of open) {
    const at = t.nts || t.ts || 0;
    if (!t.by || at <= (meta.lastRun || 0)) continue;
    const who = names[t.by] || 'Dein Partner';
    const to = t.shared ? subs.filter(u => u !== t.by) : (t.owner && t.owner !== t.by ? [t.owner] : []);
    const info = [t.shared ? `Von ${who} für euch beide` : `Von ${who} für dich`];
    if (t.due) info.push(dueText(t.due, z.day));
    if (t.prio === 1) info.push('wichtig');
    for (const u of to) add(u, { title: cut(t.text || 'Neues To-do', 80), body: info.join(' · '), tag: 'a-' + t.id });
  }

  // 2) Übersicht um 8 und um 12 Uhr: fällig, überfällig und offen ohne Datum
  const SLOTS = [8, 12];
  let done = meta.dueDay === z.day ? (meta.dueDone || [8]) : [];
  const pending = SLOTS.filter(h => z.hour >= h && !done.includes(h));
  if (pending.length) {
    done = [...new Set([...done, ...SLOTS.filter(h => z.hour >= h)])];
    for (const u of subs) {
      const mine = open.filter(t => (t.owner === u || t.shared) && (!t.due || t.due <= z.day))
        .sort((p, q) => (p.due || '9999').localeCompare(q.due || '9999') || (p.prio || 2) - (q.prio || 2));
      if (!mine.length) continue;
      const late = mine.filter(t => t.due && t.due < z.day).length;
      const lines = mine.slice(0, 4).map(t => '• ' + cut(t.text || '', 50) + (t.due ? ` (${dueText(t.due, z.day)})` : ''));
      if (mine.length > 4) lines.push(`und ${mine.length - 4} ${mine.length === 5 ? "weiteres" : "weitere"}`);
      add(u, { title: (mine.length === 1 ? '1 To-do offen' : `${mine.length} To-dos offen`) + (late ? `, ${late} überfällig` : ''), body: lines.join('\n'), tag: 'due-' + z.day + '-' + z.hour });
    }
  }
  return { out, dueDay: z.day, dueDone: done };
}
