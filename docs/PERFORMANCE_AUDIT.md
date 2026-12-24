# Performance-Audit

Statische Kostenanalyse. Keine gemessenen Startzeiten, Speicherlecks, ANRs oder Akkuwerte. Priorität und Risiko siehe [Register](KNOWN_ISSUES.md).

## Kritischer Pfad

- **Suche (09–12, 16).** SearchViewModel wartet auf drei lokale Gruppen, darunter zweimal Int.MAX_VALUE. In HistoryDao und FavouritesDao erschwert ein führendes % die Indexsuche. Mit synthetischen 100, 1.000 und 10.000 Werken EXPLAIN QUERY PLAN, gelesene Zeilen und Zeit bis zum Start der ersten Remote-Anfrage vergleichen. Zuerst Anzeige begrenzen und „Mehr“ erhalten. FTS erst bei gemessenem Bedarf und mit verlustfreier Migration erwägen.
- **CPU und RecyclerView (05, 12).** sortBy berechnet Distanzen im Vergleich wiederholt. Pro Werk einmal auswerten. Flow.append kopiert bisherige Gruppen bei jedem Update, über n Gruppen insgesamt quadratisch viele Referenzen. SearchResultsAD teilt einen RecycledViewPool, setzt aber beim Binden alle Einträge mit notifyDataSetChanged zurück. Mit 4/40/200 Fake-Quellen Bindungen, Allokationen und erste sichtbare Gruppe vergleichen. Kleine Updates bündeln, erste Gruppe sofort liefern. Auswahl und horizontale Position bewahren.
- **Netz (03, 04, 12).** Vier gleichzeitige Aufrufe begrenzen Last, nicht die Zahl wartender Jobs. TAG lädt Optionen zusätzlich zum lokalen Bestand. Leere Listen können bei mehreren Mirrors zusätzliche Versuche unter Mutex auslösen. Zähler für echte Anfragen, Cachetreffer und Abbrüche je anonymisierter Quelle. Keine automatische Wiederholung bei Zugriffssperren. Bei schnellen Suchwechseln nur die letzte Generation anzeigen.
- **UI (09).** runBlocking im Bindungsweg ist konkreter als bloße Vorkommen in Worker- oder Authenticator-Kontexten. Mit verzögerter Kategorie Antwortzeit und versehentliche Sortierschreibvorgänge prüfen.

## Reader, Speicher und Energie

- **13.** PageLoader begrenzt die Queue, schaltet Vorladen bei Energiesparen und wenig RAM ab und verwendet Tasks für laufende Seiten. Überschneidungen vor onIdle mit Fake-Loader prüfen. Sichtbare Seiten vorziehen, bei Richtungswechsel veraltete Aufträge verwerfen. Verhältnis benutzter zu geladener Bytes messen.
- **P2 Messauftrag.** PageViewModel, EdgeDetector, RegionBitmapDecoder und SubsamplingScaleImageView mit sehr langen Webtoons, Doppelseiten, AVIF und lokalem CBZ vergleichen. Peak-Heap, Dekodierzeit und erneute Crop-Berechnungen nach Rotation prüfen. Keine pauschale Qualitätsreduktion. Nach zehn Reader-Wechseln auf gehaltene Activity-, View- und Bitmap-Referenzen prüfen. Kein Leak allein aus einer langlebigen Coroutine ableitbar.
- **P2 Messauftrag.** BaseApp.attachBaseContext initialisiert ACRA, onCreate richtet unter anderem Lebenszyklus, Datenbankbeobachtung und WorkScheduleManager ein. Ausgelagerte Jobs getrennt vom Main Thread messen. Kaltstart mit leerem und großem Bestand vergleichen, nur nachgewiesen nicht benötigte Arbeit verschieben.
- **P2 Messauftrag.** TrackWorker, SuggestionsWorker und DownloadWorker begrenzen intern Parallelität, können aber zeitgleich Ressourcen beanspruchen. Zeitfenster, Constraints, Retry-After und Abbruch bei Netzwerkwechsel prüfen. Interaktive Seiten gegen Hintergrundlast priorisieren. Kapitelbenachrichtigungen dürfen nicht doppelt erscheinen.

Spätere Messungen auf bereits autorisiertem Testbestand mit gleicher Datenmenge, Cachezustand und Netzsimulation wiederholen. Median und p95, Spitzenheap, Frames über Budget und Requests pro Aktion dokumentieren. Keine Nutzer-URLs oder Titel aufzeichnen.
