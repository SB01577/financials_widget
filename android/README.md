# Financials Widget (Android)

Homescreen-Widget und App für den S&P 500 (linke Achse) und den VIX (rechte Achse) über die Zeit.
Die Daten kommen aus der CSV in [SB01577/SP500-VIX-delta-dailyjob](https://github.com/SB01577/SP500-VIX-delta-dailyjob).

## Funktionen
- **Widget:** Chart mit Zeitfenster-Buttons (1M, 3M, 6M, 1J, Max), Y-Zoom (Y+, Y-) und Reset. Ein Tap auf den Chart öffnet die Detailansicht.
- **Detailansicht:** Pinch-Zoom (horizontaler Fingerabstand zoomt die Zeit, vertikaler Fingerabstand die Y-Achsen), Verschieben mit einem Finger, Tippen zeigt die Werte.
- **Aktualisierung:** einmal täglich im Hintergrund, zusätzlich über „Jetzt aktualisieren“ in der App.

## APK bauen und installieren
1. Der Workflow `Android` (`.github/workflows/android.yml`) baut bei jedem Push die Debug-APK.
2. Lade unter Actions → Lauf → Artifacts `financials-widget-debug` herunter und entpacke die ZIP-Datei.
3. Installiere `app-debug.apk` auf dem Handy (Installation aus unbekannten Quellen erlauben).
4. Öffne die App einmal, dann das Widget über das Widget-Menü des Homescreens hinzufügen.

Lokal: `cd android && ./gradlew assembleDebug` (JDK 17 und Android SDK nötig).

## Entwicklung
Der Projektstand und die Entscheidungen stehen in [`PROGRESS.md`](PROGRESS.md).
