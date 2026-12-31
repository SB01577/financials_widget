# Android Financials Widget – Fortschritt

Dieses Dokument ist das persistente Gedächtnis des Projekts. Jede Session liest es zuerst und aktualisiert es am Ende.

## Entscheidungen
- Datenquelle: `SB01577/SP500-VIX-delta-dailyjob`, Pfad `sp500_vix_tagesdaten.csv`, Branch `main`.
- CSV-Format: `Datum,Uhrzeit,Kurs S&P500,VIX S&P500`, Datum `dd-MM-yyyy`, Uhrzeit `HH:mm`, Punkt als Dezimaltrenner, ca. 10 Jahre.
- Repo ist jetzt **öffentlich**: Abruf per `https://raw.githubusercontent.com/SB01577/SP500-VIX-delta-dailyjob/main/sp500_vix_tagesdaten.csv`, kein Token nötig.
- Zeilenreihenfolge in der CSV ist nicht garantiert (aktuell neueste zuerst). Der Parser sortiert immer nach Zeitstempel (Datum + Uhrzeit). Uhrzeiten variieren (22:00, 04:30, 02:55).
- Stack: Kotlin, Gradle (Kotlin DSL), Jetpack Glance, WorkManager, Compose-Activity mit eigenem Canvas-Chart.
- Zeitfenster-Buttons: 1M, 3M, 6M, 1J, Max, Y+, Y−, Reset.
- Ort: Unterordner `android/`.

## Meilensteine (je ein Session-Block)
- [x] M0 Projektgerüst: Gradle, Manifest, CI-Workflow für Debug-APK (CI grün)
- [x] M1 Datenschicht: CSV-Parser, Datenmodell, Unit-Tests (CI grün: Unit-Tests + assembleDebug)
- [~] M2 Sync: raw-URL-Abruf, Cache, tägliche WorkManager-Aufgabe (geschrieben, CI offen)
- [ ] M3 Chart-Renderer: Bitmap mit zwei Y-Achsen, Zeitfenster, Y-Zoom, Unit-Tests der Zoom-Mathematik
- [ ] M4 Glance-Widget: Bitmap, Buttons, Zustand, Tap öffnet Activity
- [ ] M5 Detail-Activity: Pinch-Zoom X und Y, Pan, Crosshair
- [ ] M6 Feinschliff: Fehlerzustände, Dark Mode, README mit Installationsanleitung

## Session-Log
- Session 1: Planung, CSV-Format geprüft, dieses Dokument angelegt.
- Session 2 (M0): Gerüst angelegt (AGP 8.7.3, Kotlin 2.0.21, Gradle 8.10.2, compileSdk 35, minSdk 26, Compose BOM 2024.10.01, Glance 1.1.1, WorkManager 2.9.1). Workflow `.github/workflows/android.yml`. Lokal ist kein Build möglich: `dl.google.com` ist in der Agent-Umgebung gesperrt und es gibt nur JDK 27. Verifikation erfolgt nur über GitHub Actions. Nächster Schritt: CI-Lauf prüfen (`gh run list`), dann M0 abhaken und M1 starten.
- Session 2 (M1): CsvParser (STRICT-Datumsparsing, sortiert aufsteigend, Duplikate: letzte Zeile gewinnt, defekte Zeilen werden übersprungen). CI-Lauf 52856010559 hing >10 min auf 'queued' (evtl. Actions/Runner-Problem im Repo).
- Session 2 (M2): MarketRepository (Cache atomar via .tmp, ungültiger Download überschreibt Cache nie), SyncWorker (täglich, Netzwerk-Constraint, retry bei Fehler), MainActivity mit Jetzt-aktualisieren-Button. TODO M6: Anzeige der Datenpunkte aktualisiert sich erst nach erneutem Öffnen (Worker ist asynchron). CI grün für M0/M1.
