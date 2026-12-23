# Zuhause: Einrichtung in 5 Schritten

Diese Anleitung bringt die App auf eine eigene Internetadresse, verbindet sie mit einer gemeinsamen Datenbank und installiert sie auf eurem Handy. Plane etwa 30 bis 45 Minuten ein. Am einfachsten geht es an einem Computer.

Du brauchst: ein GitHub-Konto (hast du), ein Google-Konto für Firebase und einen Computer.

---

## Schritt 1: App ins Internet stellen (GitHub Pages)

1. Entpacke die ZIP-Datei auf deinem Computer. Es entsteht ein Ordner mit den Dateien `index.html`, `sync.js`, `sw.js` und weiteren sowie einem Ordner `icons`.
2. Gehe auf github.com und klicke oben rechts auf **+ → New repository**.
3. Name: `zuhause`. Wähle **Public** (öffentlich). Klicke **Create repository**. Die App enthält keine Passwörter, öffentlich ist hier unbedenklich.
4. Klicke auf der neuen Seite auf **uploading an existing file**.
5. Ziehe **alle Dateien und den Ordner `icons` aus dem entpackten Ordner** in das Fenster (nicht die ZIP-Datei selbst). Klicke unten auf **Commit changes**.
6. Gehe auf **Settings → Pages**. Bei „Source“ wähle **Deploy from a branch**, Branch **main**, Ordner **/ (root)**, dann **Save**.
7. Nach ein bis zwei Minuten steht oben auf dieser Seite die Adresse deiner App, etwa `https://DEIN-NAME.github.io/zuhause/`. Öffne sie. Die App läuft jetzt schon, aber nur lokal auf dem Gerät.

## Schritt 2: Firebase-Projekt anlegen

1. Gehe auf console.firebase.google.com und melde dich mit deinem Google-Konto an.
2. Klicke **Projekt erstellen**, nenne es zum Beispiel `zuhause`. Google Analytics kannst du ausschalten. Klicke **Projekt erstellen**.
3. Links im Menü: **Build → Authentication → Los geht's**. Wähle **E-Mail/Passwort**, schalte den ersten Schalter auf **Aktivieren** und speichere.
4. Links: **Build → Firestore Database → Datenbank erstellen**. Standort: **europe-west6 (Zürich)**. Wähle **Im Produktionsmodus starten** und erstelle sie.
5. Klicke oben links auf das Zahnrad **→ Projekteinstellungen**. Scrolle zu „Meine Apps“ und klicke auf das Web-Symbol **`</>`**. Gib einen Namen ein (zum Beispiel `zuhause`), Hosting brauchst du nicht. Klicke **App registrieren**.
6. Es erscheint ein Code mit `const firebaseConfig = { ... }`. Behalte diese Seite offen.

## Schritt 3: Firebase mit der App verbinden

1. Gehe auf GitHub in dein Repository `zuhause` und öffne die Datei `firebase-config.js`.
2. Klicke auf das **Stift-Symbol** (Edit). Lösche die Zeile `window.ZH_FIREBASE = null;` und schreibe stattdessen:

```
window.ZH_FIREBASE = {
  apiKey: "...",
  authDomain: "...",
  projectId: "...",
  storageBucket: "...",
  messagingSenderId: "...",
  appId: "..."
};
```

   Die Werte kopierst du 1:1 aus dem Firebase-Code von Schritt 2.6.
3. Klicke **Commit changes**. Warte eine Minute und lade die App neu. Du siehst jetzt das Anmeldefenster.

## Schritt 4: Konten anlegen und Zugriff festlegen

1. Öffne die App und wähle **Konto erstellen**. Gib deinen Namen, deine E-Mail und ein Passwort ein.
2. Die App meldet „Kein Zugriff“. Das ist richtig, denn die Regeln sind noch gesperrt.
3. Gehe in der App auf **⚙️ → Konto** und tippe bei der Konto-ID auf **Kopieren**. Schicke sie dir selbst oder notiere sie.
4. Schicke deiner Frau den Link zur App. Sie erstellt auf die gleiche Weise ihr Konto und schickt dir ihre Konto-ID.
5. Gehe in Firebase auf **Firestore Database → Regeln** und ersetze den ganzen Text durch den Inhalt der Datei `firestore.rules` aus dem Ordner. Tausche die beiden Platzhalter gegen eure Konto-IDs aus. Klicke **Veröffentlichen**.
6. Lade die App auf beiden Handys neu. Oben steht jetzt „Gemeinsam synchronisiert“.

Wenn die Anmeldung mit der Meldung zur Domain scheitert: In Firebase unter **Authentication → Einstellungen → Autorisierte Domains** deine Adresse `DEIN-NAME.github.io` hinzufügen.

## Schritt 5: Als App installieren

- **iPhone:** In Safari die App-Adresse öffnen, auf **Teilen** tippen, dann **Zum Home-Bildschirm**.
- **Android:** In Chrome die Adresse öffnen, Menü **⋮**, dann **App installieren** (oder **Zum Startbildschirm hinzufügen**).

Die App hat dann ein eigenes Icon, startet im Vollbild und zeigt auch ohne Internet die letzten Daten an.

---

## Optional: Anmeldung mit Google

1. In Firebase: **Sicherheit → Authentication → Anmeldemethode → Neuen Anbieter hinzufügen → Google**. Aktivieren, eine Support-E-Mail wählen und speichern.
2. Unter **Authentication → Einstellungen → Autorisierte Domains** deine Adresse `DEIN-NAME.github.io` hinzufügen, falls sie noch nicht dasteht.
3. In der App erscheint oben der Knopf „Mit Google anmelden“. E-Mail und Passwort funktionieren weiterhin.

Hinweis: In einer auf dem Startbildschirm installierten App klappt die Google-Anmeldung vor allem auf dem iPhone nicht immer. Dann melde dich mit E-Mail und Passwort an.

## Rezept-Assistent einrichten (optional)

1. Gehe auf console.anthropic.com und melde dich an. Das ist ein eigenes Konto, getrennt von deinem Chat-Konto bei Claude.
2. Lade dort ein kleines Guthaben auf und erstelle unter **API Keys** einen neuen Schlüssel. Die Nutzung wird nach Verbrauch abgerechnet.
3. Trage den Schlüssel in der App unter **⚙️ → Rezept-Assistent** ein. Er bleibt nur auf diesem Gerät. Deine Frau trägt ihren eigenen Schlüssel ein oder du gibst ihr denselben.
4. Setze in der Anthropic-Konsole ein monatliches Ausgabenlimit, damit nichts aus dem Ruder läuft.

Wichtig: Ein Schlüssel auf einem Handy ist sicher genug für eine Familie, aber nicht für eine öffentliche App. Gib den Schlüssel niemandem weiter und lösche ihn bei Verdacht sofort in der Konsole.

### Ohne API-Schlüssel: mit dem kostenlosen Claude

Im Tab **Rezepte** gibt es den Bereich „Ohne API-Schlüssel: mit kostenlosem Claude“. Du schreibst deinen Wunsch ins Feld, tippst auf **In Claude öffnen**, kopierst in Claude die Antwort und fügst sie in der App ein. Die Zutaten setzt du dann wie gewohnt mit einem Tipp auf die Einkaufsliste. Das funktioniert mit dem kostenlosen Claude-Konto, es gelten aber dessen Nutzungslimits.

## Daten aus der alten Claude-Version übernehmen

1. Öffne die alte App in Claude, gehe auf **⚙️ → Sicherung kopieren**.
2. Öffne die neue App, gehe auf **⚙️ → Sicherung einlesen**, füge den Text ein und tippe **Einlesen**.
3. Alle übernommenen To-dos gehören danach dir.

## Gut zu wissen

- **Kosten:** GitHub Pages und der kostenlose Firebase-Tarif reichen für zwei Personen. Nur der Rezept-Assistent kostet nach Verbrauch.
- **Push-Nachrichten:** Gibt es in dieser Version nicht. Erinnerungen erscheinen oben in der App, sobald du sie öffnest.
- **Updates:** Wenn ich dir neue Dateien gebe, lädst du sie im Repository wieder hoch und ersetzt die alten. Danach die App einmal schliessen und neu öffnen.
- **Passwort vergessen:** Im Anmeldefenster auf „Passwort vergessen?“ tippen, Firebase schickt eine E-Mail.

## Rezept-Assistent mit Google Gemini (kostenlos)

1. Öffne aistudio.google.com/apikey und melde dich mit einem Google-Konto an.
2. Tippe auf „Create API key“ und kopiere den Schlüssel.
3. In der App: Einstellungen → Rezept-Assistent → „Google Gemini“ wählen → Schlüssel einfügen → Speichern.

Es gelten Gratis-Limits von Google (pro Minute und pro Tag). Beim kostenlosen Tarif kann Google die Eingaben zur Produktverbesserung nutzen. Alternativ lässt sich Claude mit eigenem Schlüssel wählen (die App nutzt dann das günstige Modell Haiku).
