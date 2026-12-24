# Priorisiertes Fehlerregister

P0 kritisch, P1 hoch, P2 mittel, P3 optional. P0 bezieht sich auf den Verlust lokaler Schutzwerte beim Einstellungsimport. „Belegt“ bezeichnet einen Codepfad, keine gemessene Häufigkeit. Aufwand S lokal, M mehrere Komponenten, L übergreifend. Risiko bezeichnet das Änderungsrisiko. Klassen liegen unter app/src/main/kotlin/org/koitharu/kotatsu, soweit nicht anders angegeben.

## Zehn wichtigste Befunde

| ID | Priorität und Beleg | Ursache und Auswirkung | Korrektur und Prüfung | Aufwand / Risiko |
|---|---|---|---|---|
| 18 | P0 belegt, backups/data/BackupRepository.kt dumpSettings und restoreBackup, core/prefs/AppSettings.kt Z. 648 | Export entfernt App-Passwort, Proxy-Login und -Passwort sowie Inkognito. Import von SETTINGS ruft upsertAll mit clear() auf. Vorhandene lokale Werte fehlen danach, Passwort fällt auf null und Inkognito auf false. Kein Nachweis eines Schadens auf einem realen Gerät. | Bis zur Korrektur SETTINGS beim manuellen Import auf eingerichteten Geräten auslassen. Nur freigegebene Schlüssel übernehmen, lokale Schutzwerte auch gegen fremde Archivwerte bewahren. Alte, unvollständige und manipulierte Testarchive mit synthetischen Einstellungen prüfen. | M / hoch |
| 01 | P1 belegt, explore/data/MangaSourcesRepository.kt, setIsPinned Z. 281–285 | Undo ruft setSourcesEnabledImpl statt der Pin-Funktion auf. In SourcesManageViewModel.setPinned kann Anheften und Rückgängigmachen eine aktive Quelle deaktivieren und den Pin belassen. ExploreViewModel verwirft den Handle. | Frühere Pin-Werte pro Quelle wiederherstellen. Beide Richtungen und gemischte Zustände prüfen, enabled muss gleich bleiben. | S / mittel |
| 02 | P1 belegt, search/ui/multi/SearchViewModel.kt, list | Ohne Gruppen entsteht EmptyState mit actionStringRes 0. EmptyStateListAD und TextView.setTextAndVisible verstecken die Aktion trotz vorhandenem SearchActivity.onEmptyActionClick. Der Footer fehlt gerade bei null Treffern. Im Pin-Modus kann ein wirkungsloser Footer erscheinen. | Erweiterung anhand tatsächlich zulässiger weiterer Quellen anbieten. Null Treffer, alle aktiv, nur Pins und bereits erweitert testen. | S / gering |
| 03 | P1 belegt, SearchViewModel.searchSource und list | hideEmpty entfernt Fehlergruppen. null steht außerdem für mehrere nicht ausgeführte oder leere Suchpfade. Nutzer sehen unter Umständen „nichts gefunden“ bei Ausfällen. | Status pro Quelle getrennt führen, Fehlerzahl sichtbar lassen, geschützte Inhalte nicht verraten. Mit leerer Antwort, Timeout, 403 und Filterwechsel testen. | M / mittel |
| 04 | P1 belegt, core/network/RateLimitInterceptor.kt Z. 25 und externe TooManyRequestExceptions.kt | Retry-After als HTTP-Datum wird zu Epoch-Millisekunden. Parser addiert diese zu Instant.now(). DownloadWorker kann die Wartezeit als zu groß verwerfen. Ungültiges Datum kann beim Parsen werfen. | Relative Dauer gegen injizierte Uhr berechnen, sichere Grenzen und Fallback. Sekunden, Zukunft, Vergangenheit, ungültigen Header und fehlenden Wert testen. | S / mittel |
| 05 | P1 belegt, search/domain/SearchV2Helper.kt, matches und sortByRelevance | altTitle ist nur der erste Alias. TITLE verwirft passende spätere Namen, SIMPLE stuft sie zu niedrig ein. | Beste Distanz über alle Titel einmal berechnen. Zweiten Alias, leere Menge, Grenzwert 0,2 und Unicode prüfen. | M / mittel |
| 06 | P1 belegt, explore/data/MangaSourcesRepository.kt, getEnabledSources/getPinnedSources | Externe Provider erscheinen als angeheftet, die Pin-Abfrage löst nur Parsernamen auf. Im Pin-Modus verschwinden diese Provider. | Gemeinsames Modell für wirksame Pins. Installieren, Entfernen und Inhaltsvorgaben mit Fake-Provider prüfen. | M / mittel |
| 07 | P1 bedingtes Sicherheitsrisiko, core/network/NetworkModule.kt Z. 76, SSLUtils.kt, res/xml/network_security_config.xml | Optionaler SSL-Bypass akzeptiert Zertifikate und Hostnamen ungeprüft, Standard aus. Klartext und Nutzer-CAs sind allgemein erlaubt. Keine Aussage über tatsächlich abgefangene Daten. | Sensible Clients strikt trennen, unsichere Altquellen inventarisieren, Vertrauen begrenzen. Testserver mit falschem Host, Nutzer-CA und HTTP prüfen. | L / hoch |
| 09 | P2 belegt, list/ui/config/ListConfigBottomSheet.kt Z. 70 und ListConfigViewModel.kt Z. 108 | Beim Aufbau der Ansicht wartet runBlocking auf die Kategorie. Verzögerung bei langsamer DB möglich. | Sortierung asynchron bereitstellen, Spinner bis dahin vor Schreibzugriff schützen. Verzögertes Repository und Rotation testen. | M / mittel |
| 10 | P2 belegt, favourites/data/FavouritesDao.kt, searchByTitle/Author/Tag | Primärschlüssel aus Manga und Kategorie, Join ohne DISTINCT. Mehrfachzuordnung kann denselben Manga mehrmals liefern. EntityMapping.toMangaList bildet nur ab. | Vor LIMIT per EXISTS oder eindeutiger ID auswählen. Zwei Kategorien, gelöschte Zuordnung und gleichnamige Werke verschiedener Quellen testen. | S / mittel |

## Weitere Befunde und Prüfaufträge

| ID | Priorität, Ort und Ursache | Maßnahme und Nachweis | Aufwand / Risiko |
|---|---|---|---|
| 08 | P1 Umgebung, settings.gradle und app/build.gradle. Cloud-Proxy verweigert JitPack (403). Parser, WorkInspector, KizzyRPC, disk-lru-cache und Subsampling-View im vorherigen Auflösungsversuch betroffen. Kein Beleg für gelöschte Pakete. | Freigabe prüfen, anschließend nur Abhängigkeitsauflösung und erlaubte Kompilierungsprüfung. Artefaktversionen verifizieren. | S / gering |
| 11 | P2 belegt, search/domain/MangaSearchRepository.getQuerySuggestion begrenzt nur die Anfangskapazität, liest aber den Cursor bis zum Ende. | Iteration bei limit beenden. 0, 3 und 100 Einträge bei Limit 3 prüfen. | S / gering |
| 12 | P2 Risiko, SearchViewModel.doSearch, SearchResultsAD und Flow.append. Serielle lokale Volltreffer vor Netzwerk, Listenkopien und vollständige Adapteraktualisierung. | Siehe Performance-Audit. Zeit bis erste Gruppe und Bindings zählen. | M / mittel |
| 13 | P2 Risiko, reader/domain/PageLoader.prefetch/onIdle. Queue prüft laufende Tasks, aber keine bereits wartenden IDs. LongSparseArray wird nicht durchgehend unter demselben Lock gelesen. | Eindeutige Queue und konsistente Synchronisation. Überlappende Fenster und direkten Abruf unter Last prüfen. | M / hoch |
| 14 | P2 Hypothese, externer MadaraParser.parseMangaList. Unbekanntes Markup kann wie null Treffer aussehen. Kein bestätigter Toonily-Ausfall. | Positive und negative HTML-Fixtures sowie erlaubter Live-Abgleich gemäß Quellenanalyse. | M / hoch |
| 15 | P2 belegt, res/values-de/strings.xml. 233 von 879 übersetzbaren Basis-Strings fehlen im direkten Namensvergleich, etwa access_denied_403. | Zuerst Fehler und Sicherungsdialoge übersetzen. Platzhalter und Fallback auf Deutsch prüfen. | M / gering |
| 16 | P2 Risiko, remotelist/ui/RemoteListViewModel.loadList. Deduplizierter Offset und Abbruch ohne Zuwachs können Folgeseiten verdecken. | Rohfortschritt und sichtbare IDs getrennt testen, etwa A/B, B/C, C, D. Endlosschleifen begrenzen. | M / mittel |
| 17 | P3 Lücke, core/parser/external, getRelatedMangaImpl liefert leer. | Nur bei verfügbarer Provider-Fähigkeit ergänzen. Provider mit und ohne Unterstützung testen. | M / mittel |

## Status nach Phase 2 (ersetzt die Ausgangsbewertung)

| ID | Status | Stand |
|---|---|---|
| 18 | Implementiert, Test ausstehend | Positivliste und Import ohne clear() für App-Einstellungen. Geräteprüfung mit echten Preferences und Room offen. |
| 04 | Behoben und getestet | Relative Retry-After-Dauer, Host-Sperre getestet. Download-Pause am Gerät offen. |
| 07 | Teilweise behoben | Bypass entfernt. Systemvertrauen, zusätzliche Zertifikate und Klartext für Altquellen bleiben. |
| 08 | Behoben und getestet | Alle fünf JitPack-Artefakte im Debug-Klassenpfad aufgelöst. |
| 09 | Implementiert, Test ausstehend | Asynchroner Kategorieabruf. Geräteprüfung der Spinner-Auswahl steht aus. |

Alle übrigen Befunde bleiben offen. Prüfumfang siehe [Testbericht](TEST_REPORT_PHASE_02.md).
