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
4. Schicke deiner Mitbewohnerin oder deinem Mitbewohner den Link zur App. Dort das Konto auf die gleiche Weise erstellen und dir die Konto-ID schicken.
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

## Rezepte aus der Claude-App

Lass dir in der Claude-App ein Rezept geben und bitte um einen Link für die Zuhause-App. Tippe auf den Link: Das Rezept wird im Tab **Rezepte** für alle im Haushalt gespeichert. Du klappst es auf, wählst die Zutaten und setzt sie auf die Einkaufsliste. Hast du den Link nur kopiert, füge ihn im Tab Rezepte ins Feld ein.

Format des Links: `https://DEIN-NAME.github.io/zuhause/#rezept=Titel|Portionen|Zutat:Menge;Zutat:Menge|Schritt~Schritt`

## Daten aus der alten Claude-Version übernehmen

1. Öffne die alte App in Claude, gehe auf **⚙️ → Sicherung kopieren**.
2. Öffne die neue App, gehe auf **⚙️ → Sicherung einlesen**, füge den Text ein und tippe **Einlesen**.
3. Alle übernommenen To-dos gehören danach dir.

## Gut zu wissen

- **Kosten:** GitHub Pages und der kostenlose Firebase-Tarif reichen für zwei Personen. Nur der Rezept-Assistent kostet nach Verbrauch.
- **Push-Nachrichten:** Gibt es in dieser Version nicht. Erinnerungen erscheinen oben in der App, sobald du sie öffnest.
- **Updates:** Wenn ich dir neue Dateien gebe, lädst du sie im Repository wieder hoch und ersetzt die alten. Danach die App einmal schliessen und neu öffnen.
- **Passwort vergessen:** Im Anmeldefenster auf „Passwort vergessen?“ tippen, Firebase schickt eine E-Mail.

## Benachrichtigungen (Push)

Die App kann Nachrichten schicken: um 8 und 12 Uhr eine Übersicht offener To-dos (fällig, überfällig und ohne Datum) und wenn dir jemand ein To-do zuweist. Ein GitHub-Zeitplan (alle 15 Minuten) schickt sie. Das kostet nichts.

1. Firebase-Konsole > Projekteinstellungen > Dienstkonten > **Neuen privaten Schlüssel generieren**. Es lädt eine JSON-Datei herunter. Gib sie niemandem.
2. GitHub > Repository `zuhause` > Settings > Secrets and variables > Actions > **New repository secret**. Lege drei Geheimnisse an:
   - `FIREBASE_SERVICE_ACCOUNT`: der ganze Inhalt der JSON-Datei
   - `VAPID_PUBLIC_KEY`: der öffentliche Schlüssel (Wert siehe Chat)
   - `VAPID_PRIVATE_KEY`: der private Schlüssel (Wert siehe Chat)
3. GitHub > Actions > **Benachrichtigungen** > Run workflow (erster Test). Der erste Lauf meldet nichts Altes.
4. In der App: Einstellungen > Benachrichtigungen > **Einschalten**. Beide Handys machen das einzeln.

Hinweise: GitHub schaltet Zeitpläne ab, wenn das Repository 60 Tage lang keine Änderung hatte. Der Workflow macht deshalb alle 30 Tage selbst eine leere Änderung, du musst nichts tun. Die Zeiten sind ungefähr, Verspätungen von einigen Minuten sind normal.

### Sofort-Benachrichtigung bei neuen Zuweisungen

Ohne diesen Schritt kommt die Nachricht erst mit dem nächsten Zeitplan, und bei «Jetzt einkaufen» kommt keine. Mit einem GitHub-Token startet die App den Versand selbst, die Nachricht kommt dann meist innert einer Minute.

1. GitHub > Profilbild > Settings > Developer settings > Personal access tokens > **Fine-grained tokens** > **Generate new token**.
2. Repository access: **Only select repositories** > `zuhause`. Permissions > Repository permissions: nur **Actions: Read and write**. Sonst nichts.
3. Token kopieren und in der App unter Einstellungen > Benachrichtigungen einfügen, dann **Speichern**. Einmal genügt für beide Handys.

Die Android-App nutzt den Token auch, um die Übersicht um 8 und 12 Uhr zu starten, falls GitHub seinen Zeitplan nicht einhält. Dafür muss auf dem Handy ein verbundenes Widget liegen.

Der Token liegt nur in eurer Firebase-Datenbank. Schreibe ihn nie in eine Datei im Repository. Ist er abgelaufen, erstelle einen neuen und füge ihn gleich ein.

## Android-App mit Widget

Der Ordner `android` enthält eine kleine Hülle, die diese Web-App im Vollbild öffnet, und zwei Widgets, eines für die Einkaufslisten und eines für offene To-dos. Mehrere Listen erscheinen als Tabs. Ein Tipp auf einen Eintrag hakt ihn ab, er verschwindet sofort. «Rückgängig» steht danach etwa eine Minute lang oben. Änderungen an der Web-App erscheinen darin von selbst. Eine neue APK braucht es nur, wenn sich der Ordner `android` ändert.

1. APK auf dem Android-Handy öffnen und installieren (Android fragt nach der Erlaubnis für «Unbekannte Apps»).
2. App öffnen, anmelden, dann Einstellungen > Widget > **Widget verbinden**.
3. Widgets auf den Startbildschirm legen. Sie aktualisieren sich von selbst: beim Benutzen des Handys alle paar Minuten und nach dem Verlassen der App.

Damit oben keine Adresszeile erscheint, muss `https://mollv1.github.io/.well-known/assetlinks.json` den Fingerabdruck der App enthalten (Repository `mollv1.github.io`).

Der Workflow **Android-App** baut die APK ohne Signatur. Der Signaturschlüssel liegt nicht auf GitHub.

Auf dem iPhone bleibt es bei der Web-App.
