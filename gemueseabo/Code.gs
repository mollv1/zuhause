/* Gemüseabo für die Zuhause-App (Google Apps Script)
   Läuft im eigenen Postfach, das nur die Abo-Mails bekommt. Stündlich: neuste Abo-Mail suchen,
   bekannte Gemüsenamen herauslesen, nur diese Namen in die App eintragen. Der Mailtext verlässt das Postfach nicht.
   Das Programm meldet sich mit einem eigenen Konto an, das nur abo/aktuell schreiben und nichts lesen darf.
   Einrichten: oben «einrichten» wählen, «Ausführen» tippen, den Text aus dem Protokoll in die Firebase-Regeln kopieren. */
var API_KEY = 'AIzaSyDPDxSlSycUm-yE0tQI-KQb7XiEHXReHUE'; // öffentlich, steht auch in firebase-config.js
var PROJEKT = 'zuhause-e400f';
var TAGE = 8;      // so alt darf die Mail höchstens sein
var MINDESTENS = 2; // Mails mit weniger Gemüse zählen nicht als Abo-Mail

/* Name in der App: Schreibweisen ohne Umlaute, zwei Wörter zusammengeschrieben, «=» davor: nur als ganzes Wort */
var GEMUESE = {
  'Tomaten': 'tomate', 'Gurken': 'gurke', 'Rüebli': 'ruebli rubli rueebli karotte mohre moehre',
  'Kartoffeln': 'kartoffel hardopfel herdopfel', 'Süsskartoffeln': 'susskartoffel suesskartoffel batate',
  'Zwiebeln': 'zwiebel schalotte', 'Frühlingszwiebeln': 'fruhlingszwiebel fruehlingszwiebel bundzwiebel',
  'Knoblauch': 'knoblauch', 'Peperoni': 'peperoni paprika', 'Chili': 'chili chilli peperoncini',
  'Zucchetti': 'zucchetti zucchini', 'Auberginen': 'aubergine', 'Broccoli': 'broccoli brokkoli',
  'Blumenkohl': 'blumenkohl romanesco', 'Fenchel': 'fenchel', 'Sellerie': 'sellerie', 'Lauch': 'lauch',
  'Spinat': 'spinat', 'Mangold': 'mangold krautstiel', 'Kohlrabi': 'kohlrabi kohlrabe',
  'Rotkohl': 'rotkohl rotkabis blaukraut kabisrot roterkabis', 'Weisskohl': 'weisskohl weisskabis kabisweiss kabis spitzkohl spitzkabis',
  'Wirz': 'wirz wirsing', 'Rosenkohl': 'rosenkohl', 'Federkohl': 'federkohl grunkohl gruenkohl cavolonero schwarzkohl palmkohl =kale',
  'Chinakohl': 'chinakohl', 'Pak Choi': 'pakchoi pakchoy', 'Randen': '=rande rotebete rotebeete',
  'Radieschen': 'radieschen radiesli =radies', 'Rettich': 'rettich', 'Meerrettich': 'meerrettich',
  'Kohlrüben': 'kabisrube kabisruebe kohlrube kohlruebe bodenkohlrabi chourave', 'Pastinaken': 'pastinake',
  'Petersilienwurzel': 'petersilienwurzel peterliwurzel peterliwurz', 'Schwarzwurzeln': 'schwarzwurzel', 'Topinambur': 'topinambur',
  'Kürbis': 'kurbis kuerbis butternuss butternut hokkaido potimarron', 'Mais': 'mais zuckermais', 'Erbsen': 'erbse kefe',
  'Bohnen': 'bohne', 'Spargel': 'spargel', 'Champignons': 'champignon', 'Pilze': 'pilz seitling shiitake',
  'Kopfsalat': 'kopfsalat', 'Eisbergsalat': 'eisbergsalat', 'Nüsslisalat': 'nusslisalat nuesslisalat feldsalat =nussler =nuessler',
  'Rucola': 'rucola', 'Lattich': 'lattich', 'Chicorée': 'chicoree brusseler bruesseler', 'Zuckerhut': 'zuckerhut',
  'Radicchio': 'radicchio cicorino treviso ciccorosso', 'Endivie': 'endivie', 'Salat': 'schnittsalat blattsalat eichblattsalat batavia asiasalat pflucksalat pfluecksalat babyleafsalat',
  'Peterli': 'petersilie peterli', 'Schnittlauch': 'schnittlauch', 'Bärlauch': 'barlauch baerlauch', 'Basilikum': 'basilikum', 'Rhabarber': 'rhabarber',
  'Ingwer': 'ingwer', 'Äpfel': 'apfel aepfel', 'Birnen': 'birne'
};

function gemueseAus(text) {
  var keys = [];
  Object.keys(GEMUESE).forEach(function (n) {
    GEMUESE[n].split(' ').forEach(function (k) { keys.push({ n: n, k: k, r: new RegExp(k.replace('=', '^') + '(n|en|e|er|s)?$') }); });
  });
  keys.sort(function (a, b) { return b.k.length - a.k.length; }); // das längste Wort gewinnt: Süsskartoffel vor Kartoffel
  var w = String(text).toLowerCase().replace(/https?:\S+/g, ' ').replace(/ß/g, 'ss').normalize('NFD').replace(/[\u0300-\u036f]/g, '')
    .split(/[^a-z]+/).filter(Boolean), out = [];
  function finde(x, ganz) {
    for (var i = 0; i < keys.length; i++) {
      var m = keys[i].r.exec(x);
      if (m && (!ganz || m.index === 0)) return keys[i].n;
    }
    return '';
  }
  for (var i = 0; i < w.length; i++) {
    /* zwei Wörter zuerst: «Kabis rot» ist nicht «Kabis» */
    var paar = i + 1 < w.length ? finde(w[i] + w[i + 1], true) : '', n = paar || finde(w[i], false);
    if (!paar && /^(sirup|punsch|saft|suppe|chips)$/.test(w[i + 1] || '')) n = '';
    if (paar) i++;
    if (n && out.indexOf(n) < 0) out.push(n);
  }
  return out;
}

function neusteAboMail() {
  var alle = [];
  GmailApp.search('newer_than:' + TAGE + 'd', 0, 30).forEach(function (t) {
    t.getMessages().forEach(function (m) { alle.push(m); });
  });
  /* Die Rechnung zählt das Gemüse vom ganzen Monat auf */
  alle = alle.filter(function (m) { return !/rechnung|mahnung/i.test(m.getSubject()); });
  alle.sort(function (a, b) { return b.getDate() - a.getDate(); });
  for (var i = 0; i < alle.length; i++) {
    var g = gemueseAus(alle[i].getPlainBody());
    if (g.length >= MINDESTENS) return { id: alle[i].getId(), at: alle[i].getDate().getTime(), items: g };
  }
  return null;
}

function anfrage(url, opt) {
  opt.muteHttpExceptions = true; opt.contentType = 'application/json';
  var r = UrlFetchApp.fetch(url, opt), c = r.getResponseCode();
  if (c >= 300) throw new Error('Antwort ' + c + ': ' + r.getContentText().slice(0, 300));
  return JSON.parse(r.getContentText());
}

function konto(art, mail, pw) {
  return anfrage('https://identitytoolkit.googleapis.com/v1/accounts:' + art + '?key=' + API_KEY,
    { method: 'post', payload: JSON.stringify({ email: mail, password: pw, returnSecureToken: true }) });
}

/* Läuft stündlich */
function abholen() {
  var p = PropertiesService.getScriptProperties(), m = neusteAboMail();
  if (!m) { console.log('Keine Abo-Mail gefunden.'); return; }
  if (p.getProperty('letzte') === m.id) { console.log('Schon eingetragen: ' + m.items.join(', ')); return; }
  var tok = konto('signInWithPassword', p.getProperty('mail'), p.getProperty('pw')).idToken;
  anfrage('https://firestore.googleapis.com/v1/projects/' + PROJEKT + '/databases/(default)/documents/abo/aktuell', {
    method: 'patch', headers: { Authorization: 'Bearer ' + tok },
    payload: JSON.stringify({ fields: {
      items: { arrayValue: { values: m.items.map(function (x) { return { stringValue: x }; }) } },
      at: { integerValue: String(m.at) }, ts: { integerValue: String(Date.now()) }
    } })
  });
  p.setProperty('letzte', m.id);
  console.log('Eingetragen: ' + m.items.join(', '));
}

/* Einmal von Hand ausführen. Nochmals ausführen schadet nicht. */
function einrichten() {
  var p = PropertiesService.getScriptProperties();
  GmailApp.search('newer_than:1d', 0, 1); // fragt die Erlaubnis gleich mit ab
  if (!p.getProperty('uid')) {
    var mail = 'gemueseabo-' + Utilities.getUuid().slice(0, 8) + '@example.com', pw = Utilities.getUuid() + Utilities.getUuid();
    var uid = konto('signUp', mail, pw).localId;
    p.setProperties({ mail: mail, pw: pw, uid: uid });
  }
  ScriptApp.getProjectTriggers().forEach(function (t) { ScriptApp.deleteTrigger(t); });
  ScriptApp.newTrigger('abholen').timeBased().everyHours(1).create();
  console.log(regel(p.getProperty('uid')));
}

function regel(uid) {
  return [
    '    // Gemüseabo: darf nur die Gemüseliste schreiben, nichts lesen',
    '    match /abo/aktuell {',
    "      allow create, update: if request.auth != null && request.auth.uid == '" + uid + "'",
    "        && request.resource.data.keys().hasOnly(['items', 'at', 'ts'])",
    '        && request.resource.data.items is list && request.resource.data.items.size() <= 60;',
    '    }'
  ].join('\n');
}
