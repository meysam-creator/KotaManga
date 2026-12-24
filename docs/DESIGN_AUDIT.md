# Design und Reader

Quellprüfung von XML und Kotlin. Keine Sichtprüfung auf Geräten. Die folgenden Empfehlungen sind P2-Prüfaufträge, soweit nicht anders angegeben.

## Designsystem

res/values/themes.xml basiert auf Theme.Material3.DayNight.NoActionBar. core/prefs/ColorScheme.kt kennt elf Varianten. MONET nutzt verfügbare dynamische Systemfarben (Material You), sonst die Standardpalette. AMOLED ist separat konfigurierbar. Expressive ist bereits als Test-Overlay für unter anderem Dialoge, App-Bars und Suche integriert. Kein Nachweis einer einheitlichen Expressive-Darstellung aller Widgets. BaseActivity aktiviert Edge-to-Edge. Statusleiste, Tastatur, Gestenbereich und Bottom Sheets gemeinsam prüfen.

Textrollen für Werktitel, Kapitel und Metadaten vereinheitlichen. Bei 200 % Schrift und langen deutschen Titeln müssen Quelle und primäre Aktion erreichbar bleiben. Farbe nie als einziges Statusmerkmal nutzen. Ziele mindestens 48 dp, Fokusreihenfolge und TalkBack-Ansagen für Icon-Aktionen, Slider und Fortschritt prüfen. Seitenanimationen inklusive NoAnimPageTransformer bei abgeschalteter Systemanimation vergleichen. Kontrast für helle, dunkle, dynamische und schwarze Hintergründe prüfen.

59 qualifizierte strings.xml-Dateien. Der Vergleich der Namen übersetzbarer string-Elemente der Basisdatei mit values-de/strings.xml weist 233 fehlende Namen aus. Das ist keine Abdeckungsquote für Plurale, regionale Ressourcen oder tatsächlich sichtbare Texte. Platzhalter, RTL und deutsche Fehlertexte separat testen.

## Bildschirme

| Bereich und Einstieg | Bestand | Nächster Prüfpunkt |
|---|---|---|
| Willkommen und Start, MainActivity | Quellenwahl, konfigurierbare Ziele, letzte Lektüre | Ersteinrichtung ohne aktive Quelle verständlich machen, Fortsetzen nach Neustart prüfen |
| Entdecken, ExploreViewModel | Quellen, Pins, Schnellzugriffe | Aktiv, angeheftet und extern eindeutig unterscheiden, Undo prüfen (P1) |
| Katalog und Quellenverwaltung | Sprachfilter, Sortierung, Quellenkonfiguration | Aktiven Filter und Zahl ausgeschlossener Quellen zeigen, keine gesperrten Namen offenlegen |
| Suche und Vorschläge | Gruppierte horizontale Listen, Verlauf, „Mehr“ | Fehlerstatus und Erweiterung auch bei null Treffern (P1), Fokus beim Nachladen halten |
| Einzelquelle und Filter | RemoteListViewModel, FilterCoordinator, Paging | Suchbegriff, Sortierung und Reset zusammenhalten, Fehler beim Nachladen inline darstellen |
| Bibliothek und Kategorien | Kategorien, Gruppierung, Listenmodi, Konfigurationssheet | Mehrfachzuordnung sichtbar machen, Sortierauswahl ohne UI-Wartezeit |
| Details und Kapitel | Cover, Kapitel, verwandte Werke, Scrobbling | Fortsetzen priorisieren, gelesen und offline getrennt markieren, Scrollposition erhalten |
| Verlauf und Lesezeichen | Verlaufsliste, AllBookmarks, werkbezogene Markierungen | Kapitel und Seite eindeutig nennen, Inkognito-Hinweis vor Aktionen |
| Lokale Dateien und Downloads | Verzeichnisse, Import, DownloadsViewModel | Fehlende Berechtigung, Speicherplatz und Netzwerkpause unterscheidbar machen |
| Feed und Updates | Zähler, Aktualisierungen, Tracking | Neue Kapitel vom Prüffehler trennen, Benachrichtigung zum richtigen Werk prüfen |
| Empfehlungen und Statistik | Taggewichtung, Filter, Zeitraum, Kategorien | Leere Daten erklären, Werte zusätzlich als Text, keine versteckten Inhalte |
| Backup und Wiederherstellung | Abschnittsauswahl und Fortschritt | Vor Auswirkungen auf Geräteeinstellungen schützen (P0), Teilerfolg je Abschnitt melden |
| Synchronisation und Konten | Hostdialog, Anmeldung, externe Dienste | Zielhost, Umfang und letzten erfolgreichen Austausch verständlich anzeigen |
| Einstellungen und Schutz | Suche, Darstellung, Reader, Netzwerk, Sperre | Folgen unsicherer Optionen erklären, sensible Werte nie als Zusammenfassung anzeigen |
| Browser und Bildansicht | WebView und Bildbetrachter | Aktuelle Domain, Rückweg und interaktive Anmeldung klar kennzeichnen |
| Reader und Seitenwahl | Vollbild, Seitenleiste bzw. Bedienelemente, Vorschau, Farbfilter | Bedienelemente mit einer Hand und Tastatur erreichbar halten, lange Bilder und Falz prüfen |

layout-w600dp-land umfasst neun Varianten, darunter Hauptansicht, Details, Reader, Statistik und Einstellungen. Das deckt weder alle Hochformat-Tablets noch schmale Mehrfenster ab. ReaderActivity berücksichtigt HALF_OPENED und FLAT für optionale Doppelseiten. Falzrichtung, tatsächliche Trennung und verfügbare Breite zusätzlich prüfen. Bei Rotation und Falten dieselbe inhaltliche Seite halten.

## Reader im Detail

- ReaderMode speichert STANDARD 1, WEBTOON 2, REVERSED 3 und VERTICAL 4. IDs erhalten. Pager für horizontales Blättern, umgekehrte Reihenfolge für Manga, vertikale Einzelseiten und kontinuierliche Webtoon-Liste getrennt behandeln. DoubleReaderFragment und ReversedDoubleReaderFragment ergänzen die horizontalen Modi. DetectReaderModeUseCase berücksichtigt gespeicherten Modus, Vorgabe und Bildproportionen.
- ReaderControlDelegate und TapGridDispatcher verarbeiten Tippen, langes Drücken, konfigurierbare Zonen, Lautstärke- und Navigationstasten. TapAction umfasst voriges/nächstes Bild und Kapitel, UI und Menü. Wischen, Zoom, Scrollen, Seitenregler und Ausrichtung dürfen sich mit Systemgesten nicht blockieren. ScrollTimer unterstützt automatisches Lesen und Interaktionspausen bereits.
- ReaderSettings bündelt Zoom, Hintergrund, Nummern, Bitmap-Konfiguration, Optimierung und getrennten Zuschnitt für Standard/Webtoon. Producer beobachtet werkbezogene Farbfilter. PageViewModel und EdgeDetector berechnen Bildgrenzen. PageLoader bietet Vorschau, Cache und Vorladen. Für Webtoons weiße Erzählabstände erhalten, bei Doppelseiten Text am Innenrand prüfen.
- ChaptersLoader verwaltet vorheriges und nächstes Kapitel, ReaderViewModel verbindet Fortschritt, Lesezeichen und Seitenexport. Bei fehlgeschlagenem Übergang bisherige Position behalten. Seitenvorschau und Lesezeichen als Navigation weiterentwickeln. Ein optionales Radialmenü darf bestehende Langdruckaktionen nicht überschreiben.
