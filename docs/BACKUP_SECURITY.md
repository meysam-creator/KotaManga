# Backup-Sicherheit · Phase 2

## Welche Daten das Gerät verlassen

Manuelle, periodische und Android-Sicherungen verwenden BackupRepository.createBackup. Die App erzeugt weiterhin ein ZIP mit JSON-Arrays. **Das Archiv ist nicht verschlüsselt.** Titel, gespeicherte Filter, URLs, Verlauf, Kommentare, Statistiken und externe Zuordnungen sind persönliche Daten. Nur vertrauenswürdige Ziele nutzen. Telegram bleibt eine separate, vom Benutzer konfigurierte Übertragung. Keine Bilddateien im Metadatenbackup.

BackupPreferences definiert positive Listen nach Typ. Übertragbar sind unter anderem Darstellung, Listenmodus, Rastergrößen, Reader-Oberfläche, Webtoon-Optionen, Sortierung, Farbanpassungen, Sprache und Navigationsauswahl. Der Import prüft die tatsächlichen JSON-Typen und überführt Arrays in String-Mengen. Der Editor schreibt ausschließlich die geprüften Schlüssel. Weder ein fehlender noch ein fremder Schlüssel ist ein Löschbefehl.

**Lokal bleiben** App-Passwort und PIN-Modus, Biometrie, Inkognito einschließlich Inhaltsautomatik, Inhaltsbeschränkungen, Bildschirmaufnahme-Regel, Proxy einschließlich Adresse und Login, DNS, SSL-Ausnahmen, Discord-Token, Telegram-Ziel, Konten, Cookies, freigegebene Ordner, periodische Aufträge und weitere nicht explizit freigegebene Einstellungen. Neue Schlüssel bleiben automatisch lokal. Alte Archive können sensible Werte enthalten, die beim Import ignoriert werden. Bereits exportierte Kopien werden nicht nachträglich bereinigt. Bei früherer Weitergabe an Dritte Zugangsdaten prüfen.

Das separate Reader-Raster ist eine vollständige Belegung. Fehlende Zonen bedeuten dort deaktivierte Aktionen. Deshalb ersetzt nur ein initialisiertes Raster mit gültigen Aktionsnamen die alte Belegung. Ein nicht gewähltes Raster bleibt unberührt. Unbekannte Zonen werden übersprungen.

AppBackupAgent überträgt nur die selbst erzeugte ZIP-Datei. Der vorherige zusätzliche Android-Export aller SharedPreferences entfällt. Alte rohe Dateien werden beim Systemrestore nicht eingespielt. Somit müssen Konten und gerätegebundene Einstellungen auf neuen Geräten erneut eingerichtet werden. Für Cloud-Backups ab Android 12 ist die Verschlüsselungsfähigkeit des Systems Voraussetzung.

## Ablauf der Wiederherstellung

1. BackupArchive legt vorübergehend eine lokale Datei an, damit ZipFile auch das zentrale ZIP-Verzeichnis prüfen kann. Die Datei wird im finally-Block zur Löschung vorgesehen. Grenzen sind 128 Einträge, 32 MiB komprimiert und 32 MiB für die Summe der ausgewählten entpackten Abschnitte einschließlich Index. Lesefehler, ungültiges UTF-8, abweichende CRC, doppelte bekannte Abschnitte und leere Archive führen zum Abbruch. Die Vorschau liest alle bekannten Bereiche. Sehr große Archive können diese Grenzen überschreiten.
2. Ein Index mit App-Kennung, positiver App-Version und Erstellungszeit ist erforderlich. Die App-Version ist kein Schema. Ein fehlendes format_version entspricht Version 1. Andere explizite Formatversionen werden abgelehnt. Unbekannte Bereiche und zusätzliche Modellfelder bleiben kompatibel.
3. RestorePlan dekodiert die ausgewählten Abschnitte vor Schreibzugriffen. Primärschlüssel dürfen innerhalb eines Bereichs nicht doppelt vorkommen. Enthaltene Manga-IDs müssen zu ihren Verweisen passen. Bei manueller Auswahl darf kein angeforderter Bereich fehlen. Android kann Archive mit weniger Bereichen einlesen.
4. Eine gemeinsame Room-Transaktion prüft Kategorie- und Statistikreferenzen gegen ausgewählte und aktive lokale Eltern und schreibt in Abhängigkeitsreihenfolge. Ein Fehler oder Abbruch vor dem Commit rollt die Transaktion zurück. Der Import verwendet Upserts. Ausgewählte Datensätze mit identischer ID können lokale Inhalte ersetzen. Keine Schemaänderung und kein Leeren der Tabellen.
5. Erst nach Room folgen die ausgewählten Präferenzen, das Raster und die gespeicherten Filter je Quelle. Commit-Ergebnisse werden geprüft. Die Benachrichtigung nennt abgeschlossene und ausstehende Bereiche sowie die Zahl übersprungener Schlüssel bzw. Archivbereiche. Unbekannte JSON-Modellfelder werden nicht einzeln gezählt. Fehlerdetails enthalten keine Rohdaten des Archivs.

## Grenzen und Wiederanlauf

Room und SharedPreferences bieten keine gemeinsame Transaktion. Bei Prozessende nach dem Room-Commit können einzelne Präferenzdateien noch fehlen. Auch ein fehlgeschlagenes commit() kann den In-Memory-Zustand bereits verändert haben. Nach einem Speicherfehler Platz schaffen, App neu öffnen, Zustand prüfen und nur fehlende Bereiche erneut auswählen. Ein Prozessabbruch kann die Abschlussmeldung verhindern. Kein transaktionsübergreifendes Wiederanlaufprotokoll. Die Sperre gegen parallele Restores gilt pro Prozess.

Selektiv importierte Werke teilen ihre Manga- und Tag-Metadaten mit anderen Ansichten. Ein Import kann diese gemeinsamen Daten aktualisieren. Es gibt keine automatische Konfliktauflösung nach Zeitstempel. Vor einem Import mit Überschneidungen eine unabhängige Sicherung behalten. CRC schützt gegen Übertragungsfehler, nicht gegen absichtliche Änderungen. Kein unbekanntes Archiv als vertrauenswürdig behandeln.
