# Modernisierungsprotokoll

## Phase 1 · Ausgangsstand 34f6e5232

- Dauerhafte Projektregeln in AGENTS.md festgehalten.
- Architektur, Abhängigkeiten und Funktionsbereiche in [Projektanalyse](PROJECT_ANALYSIS.md) erfasst.
- [Quellen und Suche](SOURCE_ANALYSIS.md) mit externem Parserstand 4d1e521aef untersucht.
- [Fehlerregister](KNOWN_ISSUES.md), [Performance-Audit](PERFORMANCE_AUDIT.md), [Design-Audit](DESIGN_AUDIT.md), [Komfortideen](FEATURE_IDEAS.md) und [Roadmap](DEVELOPMENT_ROADMAP.md) erstellt.
- Statische Quell- und Ressourcenprüfung, Vergleich deutscher String-Schlüssel und Prüfung des Parserzugriffs. JitPack-POM durch Proxy blockiert, öffentliches Quellarchiv lesbar.
- Keine Änderungen an App, Daten, Abhängigkeiten oder Workflows. Keine Kompilierung, Unit-Tests, Lint, Paketierung, Geräte- oder Anbieter-Livetests in Phase 1. Keine Folgephase begonnen.

## Phase 2 · Datensicherheit und Stabilität

- Gemeinsame Positivliste für Export und Import, gerätegebundene Einstellungen erhalten, rohen Android-Präferenztransfer geschlossen.
- ZIP- und Typprüfung, selektive Wiederherstellung mit Room-Transaktion, überprüften Präferenz-Commits und Bereichsmeldungen ergänzt.
- HTTP-429-Zeitberechnung und Schutz gegen wiederholtes Anfragen desselben Hosts umgesetzt. Download-, Mirror- und Bildproxy-Fehlerpfade geprüft.
- Globalen TLS-Bypass einschließlich Einstellungsoption und Fehlerdialog entfernt. Debug-Anfragen enthalten keine cURL-Dumps mehr.
- Blockierende Kategorieabfrage aus dem Listendialog entfernt. Initiale Auswahl vom Benutzerwechsel getrennt.
- JVM-Regressionstests und separate Android-Prüfungen ergänzt. Keine Änderung an Schema, Parser-Pin, Signierung, Identität, Logo oder Abhängigkeiten. Keine Phase 3.
- Siehe [Backup-Sicherheit](BACKUP_SECURITY.md) und [Prüfprotokoll](TEST_REPORT_PHASE_02.md).

## Phase 3 · Globale Suche und Quellenverwaltung

- Lokale Bereiche starten parallel zu höchstens vier Quellenabfragen. Ein Filterwechsel bricht die alte Suche ab. Die Erweiterung auf geeignete deaktivierte Quellen ist auch bei null Treffern einmalig verfügbar, außer im Pin-Modus.
- Leere Ergebnisse, nicht unterstützte Sucharten und Fehler werden getrennt dargestellt. Favoriten werden vor dem SQL-Limit dedupliziert.
- Pin-Undo ändert nur zuvor geänderte Pins. Externe Pins zählen mit. Recycling löst keine Aktivierung aus.
- Quellenvorschläge ab zwei Zeichen, exakte Namen zuerst. Domainvorschläge prüfen namensnahe Kandidaten gegen die konfigurierte Domain und bekannte Mirrors, ohne Anbieteranfragen.
