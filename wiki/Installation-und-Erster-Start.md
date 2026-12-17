# Installation und erster Start

Feria läuft lokal als native Desktop-App unter **Windows 10/11** und **macOS** (Apple Silicon & Intel). Es wird keine separate Java-Installation benötigt – die Laufzeitumgebung ist bereits im Installer enthalten.

---

## 1. Download

Laden Sie die aktuelle Version von den **[GitHub Releases](https://github.com/nzahn/Feria/releases/latest)** herunter:

| Betriebssystem | Datei | Hinweise |
|---|---|---|
| **Windows (64-Bit)** | `Feria-<Version>.msi` | Standard-Windows-Installer |
| **macOS (Apple Silicon M1–M4)** | `Feria-<Version>-arm64.dmg` | Für moderne Macs mit M-Chip |
| **macOS (Intel)** | `Feria-<Version>-x64.dmg` | Für ältere Intel-Macs |

---

## 2. Installation

### Windows (`.msi`)
1. Doppelklicken Sie auf die heruntergeladene `.msi`-Datei.
2. **Hinweis zu Windows SmartScreen:** Da Feria als kostenloses Open-Source-Projekt derzeit ohne kostenpflichtiges Code-Signing-Zertifikat ausgeliefert wird, zeigt Windows beim ersten Start ggf. *"Der Computer wurde durch Windows geschützt"*.  
   Klicken Sie auf **Weitere Informationen** → **Trotzdem ausführen**.
3. Folgen Sie dem Installationsassistenten. Danach finden Sie **Feria** im Startmenü.

### macOS (`.dmg`)
1. Öffnen Sie die `.dmg`-Datei und ziehen Sie **Feria** in den Ordner **Programme** (`Applications`).
2. **Hinweis zu macOS Gatekeeper:** Beim ersten Start kann macOS melden, dass der Entwickler nicht verifiziert ist.  
   Klicken Sie mit der **rechten Maustaste** auf *Feria* → **Öffnen** → **Öffnen** (oder erlauben Sie die App unter *Systemeinstellungen → Datenschutz & Sicherheit*).

---

## 3. Ersteinrichtung in 2 Minuten

Wenn Sie Feria zum ersten Mal öffnen, begleitet Sie auf der **Übersicht** eine kompakte Schnellstart-Checkliste:

1. **Firmenname & Bundesland festlegen** (*Einstellungen*):  
   Tragen Sie Ihren Firmennamen ein (erscheint in Berichten, PDF-Nachweisen und im Fenstertitel) und wählen Sie Ihr Standard-Bundesland (z. B. *Bayern*, *NRW*, *Baden-Württemberg*).
2. **Feiertage laden** (*Feiertage*):  
   Wählen Sie oben das gewünschte Bundesland und klicken Sie auf **Vorlage anwenden**. Optional können Sie **24.12. & 31.12. als Halbtage** aktivieren.
3. **Mitarbeitende anlegen oder aus Excel importieren**:  
   - **Manuell:** Unter *Mitarbeitende → + Mitarbeitende(n) anlegen* (Name, Abteilung, Eintrittsdatum, Arbeitstage Mo–So, Wochenstunden, Bundesland).
   - **Aus bestehender Excel-Liste:** Unter *Berichte → Excel importieren (.xlsx)* können Sie vorhandene Tabellen direkt übernehmen.
4. **Erste Abwesenheit eintragen**:  
   Drücken Sie `Strg+N` (macOS: `⌘+N`) oder ziehen Sie in der **Matrix** einfach mit der Maus über die gewünschten Tage eines Mitarbeiters.

---

## 4. Sprache und Design

Unter **Einstellungen** können Sie jederzeit umstellen:
- **Sprache:** Deutsch oder Englisch
- **Design:** Systemstandard, Hell oder Dunkel (Windows 11 Fluent Design 2 / Mica)
- **Standard-Arbeitswoche:** z. B. Mo–Fr (5 Tage) oder Mo–Sa (6 Tage)
- **Mindestbesetzung / Überlappungswarnung:** Ab wie vielen gleichzeitig abwesenden Mitarbeitenden derselben Abteilung eine Warnung erscheint.
