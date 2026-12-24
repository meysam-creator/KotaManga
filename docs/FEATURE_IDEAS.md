# Komfortfunktionen nach Nutzen

| Priorität | Erweiterung und vorhandene Basis | Akzeptanzkriterium |
|---|---|---|
| P1 | Suchbericht direkt neben „Mehr“ aus SearchViewModel | „8 geprüft, 2 nicht erreichbar“ statt irreführender Leere. Nur zulässige Quellen erneut abfragen. Keine Suchhistorie im Inkognitomodus erzeugen. |
| P1 | Treffer über weitere Aliase in SearchV2Helper erklären | Zweiter Alternativtitel ist auffindbar, Haupttitel bleibt sichtbar. Keine automatische Zusammenlegung verschiedener Übersetzungen. |
| P2 | Pro Werk optionale Abweichungen für Zoom, Zuschnitt und Scrolltempo zusätzlich zu Modus und Farbfilter | Manga in umgekehrter Leserichtung und langer Manhwa behalten getrennte Werte. Zurücksetzen erbt wieder globale Vorgaben. |
| P2 | Vorsichtiger Zuschnitt auf Basis von EdgeDetector mit Vorher-Nachher-Vorschau | Sprechblasen und Webtoon-Abstände bleiben erhalten. Originaldateien bleiben unverändert. |
| P2 | Vorladen nach Richtung, Lesetempo und Netzbudget | Bei schnellem Zurückblättern aktuelle Seite zuerst laden. Stromsparmodus, RAM-Grenzen und abgeschaltetes Vorladen respektieren. |
| P2 | Kapitelübergang mit nächstem Titel, Offline-Status und Rücksprung | Bei fehlendem Download bleibt das letzte gelesene Bild erreichbar. Kein Fortschritt für eine noch ungeladene Seite. |
| P2 | Seitenvorschau mit Lesezeichen und Rückkehr zur Ausgangsposition | Vorschau allein verändert den Verlauf nicht. Nur sichtbare Miniaturen laden. |
| P3 | Optionales Radialmenü aus bestehenden TapAction-Befehlen | Nur in frei belegter Zone, spiegelbar, per TalkBack gleichwertiges Listenmenü. |
| P3 | ScrollTimer um werkbezogene Geschwindigkeitsstufen ergänzen | Nach Berührung pausieren und nachvollziehbar fortsetzen. Keine parallele Timer-Implementierung. |

Keine neue Hauptnavigation für diese Ideen. Erst die zugehörigen Fehler beheben und dann jeweils eine Änderung anhand eines alltäglichen Lesewegs bewerten.
