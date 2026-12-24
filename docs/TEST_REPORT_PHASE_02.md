# Phase 2 · Prüfergebnisse

Gradle 9, JDK 21, Aufgabe :app:testDebugUnitTest. Vorher Aufgabengraph geprüft. Temporäres Init-Skript setzte unitTests.includeAndroidResources für diesen Lauf auf false und sperrte Paketierungsziele. Der erste Kompilierungsversuch während der Bearbeitung scheiterte. Der anschließende Lauf mit Produktionskompilierung war erfolgreich. Keine APK/AAB erzeugt.

| JVM-Suite | Bestanden | Übersprungen |
|---|---:|---:|
| RestorePlanTest | 15 | 0 |
| RateLimitTest | 10 | 0 |
| SortSelectionTest | 3 | 0 |
| Bestehende VersionIdTest, MultiMutexTest und ChapterPagesTest | 12 | 1 |

40 bestanden, 1 übersprungen (MultiMutexTest), keine Fehler. Die 28 neuen Tests prüfen Schlüssel- und Typregeln, Archivfehler, Duplikate, IDs, selektives Lesen, Abbruch vor dem Schreiben, Reader-Raster, HTTP-Fristen, Fake-Requests und Kategorieabruf. Das alte Testarchiv (App-Version 352) wurde mit 6 Verlaufseinträgen, 2 Kategorien und 15 Favoriten dekodiert.

**Implementiert, Test ausstehend:** RestoreIntegrityTest mit isolierten Preferences und In-Memory-Room inklusive erzwungenem Rollback. Keine Instrumentierung, Installation oder Gerätetests. Offen bleiben Prozessabbruch nach Commit, Speicherknappheit, Dokumentanbieter, Android-Systembackup, TLS mit Testserver, Download-Pause und Rotation des Listendialogs. Keine Lint-Ausführung.

**JitPack – behoben und getestet:** Parser-POM HTTP 200, alle fünf zuvor blockierten Binärartefakte im Gradle-Cache und Debug-Kompilierung erfolgreich. Parser 4d1e521aef unverändert.

## Dateinachweis

Geänderte Kotlin-Dateien

- `app/src/debug/kotlin/org/koitharu/kotatsu/core/network/CurlLoggingInterceptor.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/backups/data/BackupRepository.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/backups/domain/AppBackupAgent.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/backups/ui/BaseBackupRestoreService.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/backups/ui/backup/BackupService.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/backups/ui/periodical/TelegramBackupUploader.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/backups/ui/restore/RestoreDialogFragment.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/backups/ui/restore/RestoreService.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/backups/ui/restore/RestoreViewModel.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/core/exceptions/resolve/ExceptionResolver.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/core/network/NetworkModule.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/core/network/RateLimitInterceptor.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/core/network/SSLUtils.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/core/network/imageproxy/BaseImageProxyInterceptor.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/core/parser/MirrorSwitcher.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/core/parser/ParserMangaRepository.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/core/prefs/AppSettings.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/core/ui/CoroutineIntentService.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/core/util/ext/Throwable.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/download/ui/worker/DownloadWorker.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/filter/data/SavedFiltersRepository.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/list/ui/config/ListConfigBottomSheet.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/list/ui/config/ListConfigViewModel.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/reader/data/TapGridSettings.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/settings/StorageAndNetworkSettingsFragment.kt`

Neue Kotlin-Dateien

- `app/src/androidTest/kotlin/org/koitharu/kotatsu/settings/backup/RestoreIntegrityTest.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/backups/data/BackupArchive.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/backups/data/BackupPreferences.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/backups/data/RestorePlan.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/core/network/RequestFailure.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/core/network/RetryAfter.kt`
- `app/src/main/kotlin/org/koitharu/kotatsu/list/ui/config/SortSelection.kt`
- `app/src/test/kotlin/org/koitharu/kotatsu/backups/data/RestorePlanTest.kt`
- `app/src/test/kotlin/org/koitharu/kotatsu/core/network/RateLimitTest.kt`
- `app/src/test/kotlin/org/koitharu/kotatsu/list/ui/config/SortSelectionTest.kt`

Neue Ressourcen in values/phase2.xml und values-de/phase2.xml. Neue Dokumente BACKUP_SECURITY.md und TEST_REPORT_PHASE_02.md.
