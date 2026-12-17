# Excel-Import, DATEV und Exporte

Alle Im- und Exporte finden Sie zentral unter **Berichte** (Tastenkürzel `Strg+6` / `⌘+6`).

---

## 1. Bestehende Excel-Dateien importieren (`.xlsx`)

Wenn Sie bisher eine Excel-Liste geführt haben, müssen Sie Mitarbeitende und Abwesenheiten nicht abtippen:

1. Klicken Sie unter **Berichte** oben rechts auf **Excel importieren (.xlsx)**.
2. Wählen Sie Ihre `.xlsx`-Datei und das gewünschte Tabellenblatt.
3. **Spalten zuordnen:** Ordnen Sie Ihre Excel-Spalten den Feria-Feldern zu (z. B. Personalnummer, Vorname, Nachname, Abteilung, Von, Bis, Art).
4. **Vorlage speichern:** Speichern Sie die Zuordnung als benannte Vorlage, wenn Sie regelmäßig gleich aufgebaute Listen importieren.
5. **Trockenlauf (Dry-Run):** Feria prüft alle Zeilen vorab und listet gültige sowie fehlerhafte/übersprungene Zeilen genau auf.
6. Erst nach Ihrer Bestätigung werden die Daten in einer einzigen sicheren Datenbank-Transaktion übernommen.

---

## 2. DATEV / Steuerbüro Fehlzeiten-Export (CSV)

Für die monatliche Lohnabrechnung exportiert Feria eine fertige CSV-Datei (Semikolon-getrennt, UTF-8) mit den gängigen DATEV-LODAS-Fehlzeitenschlüsseln, Kalendertagen und AU-Status:

| Feria Abwesenheitsart | DATEV-Schlüssel | Bedeutung |
|---|---|---|
| Urlaub | `U` | Erholungsurlaub |
| Krankheit | `KR` | Arbeitsunfähigkeit / Krankheit (inkl. AU-Kennzeichen) |
| Überstundenabbau | `UEB` | Freizeitausgleich / Überstundenabbau |
| Unbezahlter Urlaub | `UNB` | Unbezahlte Freistellung |
| Sonderurlaub | `SU` | Bezahlter Sonderurlaub |
| Elternzeit | `EZ` | Elternzeit |

Klicken Sie unter **Berichte → Steuerbüro, Kalender & Arbeitsrecht** einfach auf **DATEV (<Monat>)** und schicken Sie die Datei direkt an Ihr Steuerbüro.

---

## 3. Urlaubsrückstellungen nach HGB (`.xlsx`)

Zum Jahresabschluss benötigt die Buchhaltung bzw. das Steuerbüro die offenen Urlaubstage und -stunden zum Stichtag:
- Klicken Sie auf **Urlaubsrückstellungen nach HGB (.xlsx)**.
- Feria erstellt eine formatierte Excel-Tabelle mit allen aktiven Mitarbeitenden, offenem Resturlaub in Tagen, anteiligen Arbeitsstunden (berechnet aus Wochenstunden und Arbeitstagen) sowie der Gesamtsumme.

---

## 4. Weitere Berichte & Nachweise

| Bericht | Format | Einsatzzweck |
|---|---|---|
| **Monatsübersicht** | `.xlsx` | Farbige Team-Matrix für einen Monat mit Legende, Abteilungen und Summen |
| **Jahresübersicht** | `.xlsx` | Alle Mitarbeitenden mit Anspruch, Übertrag, Verbraucht, Geplant, Rest und Krankheitstagen |
| **Mitarbeiternachweis** | `.pdf` oder `.xlsx` | Druckfertiger Einzelnachweis (DIN A4) für einen Mitarbeiter inkl. Konto und chronologischer Liste |
| **Resturlaubs-Hinweisbrief (§ 7 Abs. 3 BUrlG)** | `.pdf` | Rechtssicheres DIN-A4-Schreiben über Resturlaub & Verfallsdatum zum Aushändigen |
| **Rohdaten-Export** | `.csv` | Vollständige Abwesenheitsliste zur freien Weiterverarbeitung |

---

## 5. Kalender-Export für Outlook, Teams & Apple Kalender (`.ics`)

Über **Outlook / Apple Kalender-Export (.ics)** exportieren Sie wahlweise:
- **Ganzes Team:** Alle genehmigten/geplanten Abwesenheiten des Teams für den gemeinsamen Team-Kalender.
- **Einzelperson:** Die Abwesenheiten des aktuell ausgewählten Mitarbeiters.

Die erzeugte Standard-iCalendar-Datei (RFC 5545) lässt sich per Doppelklick direkt in Microsoft Outlook, Apple Kalender, Thunderbird oder Google Kalender importieren.
