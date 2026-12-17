# Datensicherung und Wiederherstellung

Feria speichert alle Daten lokal in einer einzelnen **SQLite-Datenbankdatei** (`feria.db`).

---

## 1. Wo liegen meine Daten?

| Betriebssystem | Standard-Speicherort |
|---|---|
| **Windows** | `%APPDATA%\Feria\feria.db` (z. B. `C:\Users\<Name>\AppData\Roaming\Feria\feria.db`) |
| **macOS** | `~/Library/Application Support/Feria/feria.db` |

Sie können den Ordner jederzeit direkt aus Feria heraus öffnen:  
**Berichte → DB-Ordner öffnen** (oder in den **Einstellungen**).

Unter **Einstellungen** können Sie bei Bedarf auch eine andere `.db`-Datei auswählen oder erstellen (z. B. für mehrere Mandanten/Firmen).

---

## 2. Sicherung erstellen (Hot Backup)

Feria nutzt SQLite im **WAL-Modus** (`Write-Ahead Logging`), damit die App schnell und absturzsicher bleibt.  
**Wichtig:** Kopieren Sie die Live-Datei `feria.db` niemals manuell im Explorer/Finder, während Feria geöffnet ist, da dabei die zugehörigen `.db-wal`-Dateien fehlen könnten.

Nutzen Sie stattdessen immer die integrierte Sicherung:
- Tastenkürzel **`Strg+S`** (macOS: **`⌘+S`**) oder **Berichte → DB sichern**.
- Feria führt intern `VACUUM INTO` aus und erzeugt eine **100 % konsistente, eigenständige Einzeldatei** (z. B. `feria-backup-2026-12-17.db`), die Sie problemlos auf einen USB-Stick, ein NAS oder in ein Archiv kopieren können.

### Automatische Sicherung beim Beenden
Unter **Einstellungen** können Sie **Auto-Backup beim Beenden** aktivieren und festlegen, wie viele Sicherungen automatisch aufbewahrt werden sollen (z. B. die letzten 5 oder 10 Stände).

---

## 3. Sicherung wiederherstellen

Falls Sie zu einem älteren Stand zurückkehren oder auf einen neuen PC umziehen möchten:

1. Öffnen Sie **Berichte → DB wiederherstellen** und wählen Sie Ihre Sicherungsdatei (`.db`).
2. **Integritätsprüfung:** Feria prüft die gewählte Datei vorab mit `PRAGMA integrity_check`, um beschädigte Dateien auszuschließen.
3. **Automatische Sicherheitskopie:** Bevor die aktuelle Datenbank überschrieben wird, legt Feria automatisch eine mit Zeitstempel versehene Sicherheitskopie Ihres bisherigen Stands an.
4. Danach wird die Datenbank sauber neu geladen.

---

## 4. Hinweis zu Cloud-Ordnern (OneDrive, iCloud, Dropbox) & Netzlaufwerken

Feria zeigt eine Warnung an, wenn die **aktive** Datenbankdatei direkt in einem Cloud-Sync-Ordner (OneDrive, iCloud Drive, Dropbox, Google Drive) oder auf einem Netzlaufwerk liegt.

**Warum?**  
SQLite-WAL-Dateien können beschädigt werden, wenn ein Cloud-Sync-Dienst oder zwei PCs gleichzeitig auf dieselbe geöffnete Datenbank zugreifen.

**Empfohlene Praxis:**
- Lassen Sie die **aktive Datenbank** lokal im Standard-Ordner (`%APPDATA%\Feria\`).
- Speichern Sie Ihre **regelmäßigen Backups** (`Strg+S`) gezielt in Ihrem OneDrive/NAS-Backup-Ordner oder auf einem USB-Stick. So sind Ihre Daten doppelt geschützt – ohne jedes Korruptionsrisiko.
