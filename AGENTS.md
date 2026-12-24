# KotaManga – dauerhafte Projektregeln

- KotaManga ist ein Fork von Kotatsu unter GPLv3. Lizenz- und Urheberhinweise beibehalten.
- Pro Aufgabe einen eigenen Branch auf Basis von `devel` und einen Pull Request gegen `devel` verwenden.
- Nur ändern, was zur jeweiligen Aufgabe gehört.
- Zum Abschluss auflisten, was geändert und getestet wurde und was offen bleibt.
- Aufgaben, Planung, Befunde und Antworten auf Deutsch. Vor Änderungen einschlägige AGENTS.md lesen und bestehende Anweisungen erhalten. Nur die beauftragte Phase ausführen. Phase 1 umfasst ausschließlich Analyse und Dokumentation.
- Bestehende native Android-App in Kotlin schrittweise weiterentwickeln. Keine Web-App, Demo oder Neuentwicklung ohne ausdrücklichen Auftrag. Moderne Android-Standards verwenden. Kotlin mit XML-Layouts beibehalten. Kein Umstieg auf Jetpack Compose. Mindestversion 23 soweit technisch sinnvoll erhalten.
- Funktionsumfang und alle Nutzerdaten erhalten, insbesondere Favoriten, Kategorien, Downloads, Fortschritt, Einstellungen, Verlauf, Lesezeichen und alte Backups. Keine destruktiven Datenbankmigrationen. Bei späteren Speicheränderungen Migration und Wiederherstellung mit Kopien synthetischer Bestände prüfen.
- App-Name, Logo, Paket, Application ID und Signierung vorerst unverändert lassen. Keine KI-Übersetzung. Lizenztexte und Urheberangaben erhalten.
- Keine APK, AAB oder Releases erzeugen. Keine Paketierungs-, Installations-, Veröffentlichungs- oder Deployment-Workflows auslösen, auch nicht aus automatischen Startanleitungen. Vor Gradle-Ausführung den Aufgabengraph prüfen. Nur statische Analyse, Lint, reine Kompilierung und Unit-Tests ohne Paketierung zulässig.
- Keine Platzhalter oder erfundenen Ergebnisse. Ausgeführte, blockierte und offene Prüfungen unterscheiden. Probleme mit Beleg, Priorität P0–P3, Auswirkung, Aufwand, Risiko und Prüfmethode dokumentieren.
- Anbieterbedingungen, Inhaltsfilter und Zugriffsbeschränkungen respektieren. Keine Sperren umgehen, keine vertraulichen Such-, Konto- oder Lesedaten in Diagnosen aufnehmen. App und externe Parser getrennt untersuchen.
