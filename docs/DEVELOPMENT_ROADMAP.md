# Empfohlene Reihenfolge

Nur Phase 1 ist beauftragt. Jede spätere Phase startet erst nach ausdrücklichem Auftrag. Die dauerhaft geltenden Grenzen stehen in [AGENTS.md](../AGENTS.md).

1. **Bestandsaufnahme.** Abgeschlossen als statische Analyse. [Fehlerregister](KNOWN_ISSUES.md) trennt Befunde, Umgebungsprobleme und Hypothesen.
2. **Datenschutz und Prüfbarkeit.** Zuerst 18 mit synthetischen Altarchiven absichern, lokale Schutzwerte bewahren. 07 mit getrennten Vertrauensgrenzen behandeln. Parallel 08 durch zulässige Artefaktauflösung klären. Abnahme durch unveränderte Schutzwerte, nachvollziehbare Teilimporte und aufgelöste Abhängigkeiten. Keine echten Konten verwenden.
3. **Quellen und Suche.** Regressionstests für 01–06 und 10–11. Zuerst Pin-Undo und Nulltreffer, danach Statusmodell, Aliasabgleich und 429. Fake-Quellen für Abbruch, Pagination (16), Inhaltsvorgaben und Duplikate. Bei gleichem Bestand dürfen aktivierte Quellen und Fortschritte nicht verändert werden.
4. **Toonily gezielt abgrenzen.** [Prüfplan](SOURCE_ANALYSIS.md) mit App und festgelegtem Parser. Erst bei belegtem Parserfehler externen Fix vorbereiten. Andere Madara-Quellen, gespeicherte IDs, Details, Kapitel und Seiten gegen Fixtures vergleichen. Kein pauschales Versionsupdate.
5. **Geschwindigkeit und Energie.** Fälle 09, 12 und 13 nach [Messplan](PERFORMANCE_AUDIT.md). Vorher-Nachher-Vergleich bei gleicher Trefferzahl und gleichem Lesestand. Nur nachgewiesene Engpässe optimieren.
6. **Oberfläche und Lokalisierung.** Fehlerzustände, deutsche Texte, große Schrift, Tastatur, TalkBack, Edge-to-Edge, Tablet und Falz nach [Design-Audit](DESIGN_AUDIT.md). Bestehende Themes und XML schrittweise weiterentwickeln.
7. **Lesekomfort.** [Ideen](FEATURE_IDEAS.md) einzeln bewerten. Werkbezogene Vorgaben und sichere Kapitelwechsel vor optionalen Menüs. Für jedes neue persistente Feld Rückwärtskompatibilität und Wiederherstellung nachweisen.

Für alle späteren Schritte gelten keine Paketierung, keine Releases und keine destruktiven Migrationen. Ungeprüfte Gerätefälle als offen führen. Bei unerwarteten Datenänderungen stoppen und die Ursache an Testkopien isolieren.

## Stand nach der Umsetzung von Phase 2

Die ursprüngliche Reihenfolge oben bleibt als Planung erhalten. Phase 2 ist im Produktionscode umgesetzt. Die Abnahme auf einem Android-Testgerät für Backup-Agent, Room-Rollback, Dateiberechtigungen, SSL und Spinner-Lifecycle steht noch aus. Keine Paketierung und keine Installation im Rahmen dieser Phase.

Phase 3 wurde nicht begonnen. Bei gesondertem Auftrag sind Pin-Undo (01), Erweiterung bei null Treffern (02), sichtbare Fehlergruppen (03), Aliasabgleich (05), externe Pins (06), Mehrfachkategorien (10), Vorschlagslimit (11) und Paging (16) die nächsten Aufgaben. Befund 04 bleibt nur für die Integration der Download-Pause und anschließende Geräteprüfung relevant. Anbieter-Livetests gehören weiterhin in die separate Quellenphase.
