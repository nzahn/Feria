# Feria — Lokale Urlaubs- & Abwesenheitsverwaltung

**Feria** ist eine eigenständige, lokale Desktop-Anwendung (Windows & macOS) für die Urlaubs-, Krankheits- und Abwesenheitsverwaltung kleiner und mittelständischer Unternehmen im DACH-Raum (Handwerk, Lager, Dienstleistung, Büro).

Alle Daten werden **100 % lokal** in einer einzelnen SQLite-Datenbank gespeichert — keine Cloud, kein Server, keine Telemetrie.

**Projektseite:** [nzahn.github.io/Feria](https://nzahn.github.io/Feria/) · **Dokumentation:** [GitHub Wiki](https://github.com/nzahn/Feria/wiki) · **Downloads:** [Releases](https://github.com/nzahn/Feria/releases/latest)

---

## Funktionsumfang

- **Fluent Design 2 Oberfläche:** Moderne Windows-11-/Desktop-Oberfläche (Hell, Dunkel, Systemstandard) auf Deutsch & Englisch.
- **Team-Kalender-Matrix:** Monats-, Quartals- und Jahresansicht mit Drag-to-Select, Rechtsklick-Kontextmenü, Brückentagen, Wochenenden, regionalen Feiertagen und Urlaubssperren.
- **Deutsches Arbeitsrecht (BUrlG & EFZG):**
  - Alle **16 deutschen Bundesländer** + bundeseinheitliche Feiertage & optionale Halbtage (24.12. / 31.12.).
  - **§ 3 BUrlG:** Gesetzliche Mindesturlaubs-Prüfung nach Wochenarbeitstagen (inkl. Teilzeit & 6-Tage-Woche).
  - **§ 5 Abs. 1 & 2 BUrlG:** Pro-Rata-Berechnung nach vollen Monaten inkl. Aufrundung ab `0,5` Tagen.
  - **§ 7 Abs. 3 BUrlG:** Übertrag, Verfallswarnung (31.03.) und druckfertiger **Resturlaubs-Hinweisbrief (PDF)**.
  - **§ 9 BUrlG:** *Krankheit im Urlaub* mit automatischem Split & Urlaubsgutschrift bei AU.
  - **§ 3 & § 5 EFZG / § 167 Abs. 2 SGB IX:** Warnungen bei fehlender AU (> 3 Kalendertage), 6-Wochen-Lohnfortzahlungsgrenze (42 Tage) und BEM-Hinweis.
  - **Unterjähriger Teilzeitwechsel:** Etappenberechnung nach EuGH/BAG.
- **Exporte & Migration:**
  - Flexibler **Excel-Import-Assistent (`.xlsx`)** mit Spaltenzuordnung, speicherbaren Vorlagen und Testlauf.
  - **DATEV / Steuerbüro CSV**, **Urlaubsrückstellungen nach HGB (`.xlsx`)**, **Monats-/Jahresberichte (`.xlsx`)**, **PDF-Mitarbeiternachweis**, **CSV** und **Outlook / Apple Kalender (`.ics`)**.
- **Datensicherheit:** SQLite WAL-Modus, konsistente Online-Backups (`VACUUM INTO`), Integritätsprüfung vor Wiederherstellung, automatische Sicherung beim Beenden, Cloud-Ordner-Warnung und vollständiges Änderungsprotokoll.

---

## Tastenkürzel (Windows `Strg` / macOS `⌘`)

| Tastenkürzel | Funktion |
|---|---|
| `Strg + 1..6` | Zwischen Übersicht, Matrix, Abwesenheiten, Mitarbeitende, Feiertage, Berichte wechseln |
| `Strg + ,` | Einstellungen öffnen |
| `Strg + N` | Neue Abwesenheit (bzw. neue Person unter *Mitarbeitende*) |
| `Strg + F` / `Strg + K` | Suchfeld fokussieren |
| `Strg + T` | In der Matrix zu *Heute* springen |
| `Alt + ←` / `Alt + →` | In der Matrix Monat/Quartal blättern |
| `Strg + S` | Datenbank sichern (`VACUUM INTO`) |
| `Strg + R` / `F5` | Ansicht aktualisieren |
| `F1` | Tastenkürzel-Übersicht anzeigen |

---

## Entwicklung & Packaging

Voraussetzung: **JDK 21**

```bash
# App lokal starten
./gradlew run

# Tests & SQLDelight-Migrationsprüfung ausführen
./gradlew check

# macOS-Installer (.dmg) bauen
./gradlew packageDmg

# Windows-Installer (.msi) bauen (auf Windows)
./gradlew packageMsi
```

Automatisierte macOS- (`arm64` & `x64`) und Windows-Builds sind über GitHub Actions in [.github/workflows/build.yml](.github/workflows/build.yml) eingerichtet.
