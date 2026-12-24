package org.koitharu.kotatsu.backups.data

import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.koitharu.kotatsu.core.exceptions.BadBackupFormatException
import dagger.Reusable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.collectIndexed
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToStream
import kotlinx.serialization.serializer
import org.json.JSONObject
import org.koitharu.kotatsu.backups.data.model.BackupIndex
import org.koitharu.kotatsu.backups.data.model.BookmarkBackup
import org.koitharu.kotatsu.backups.data.model.CategoryBackup
import org.koitharu.kotatsu.backups.data.model.FavouriteBackup
import org.koitharu.kotatsu.backups.data.model.HistoryBackup
import org.koitharu.kotatsu.backups.data.model.MangaBackup
import org.koitharu.kotatsu.backups.data.model.ScrobblingBackup
import org.koitharu.kotatsu.backups.data.model.SourceBackup
import org.koitharu.kotatsu.backups.data.model.StatisticBackup
import org.koitharu.kotatsu.backups.domain.BackupSection
import org.koitharu.kotatsu.core.db.MangaDatabase
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.core.util.progress.Progress
import org.koitharu.kotatsu.explore.data.MangaSourcesRepository
import org.koitharu.kotatsu.filter.data.SavedFiltersRepository
import org.koitharu.kotatsu.reader.data.TapGridSettings
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject

@Reusable
class BackupRepository @Inject constructor(
    private val database: MangaDatabase,
    private val settings: AppSettings,
    private val tapGridSettings: TapGridSettings,
    private val mangaSourcesRepository: MangaSourcesRepository,
    private val savedFiltersRepository: SavedFiltersRepository,
) {

    private val json = Json {
        allowSpecialFloatingPointValues = true
        coerceInputValues = true
        encodeDefaults = true
        ignoreUnknownKeys = true
        useAlternativeNames = false
    }

    suspend fun createBackup(
        output: ZipOutputStream,
        progress: FlowCollector<Progress>?,
    ) {
        progress?.emit(Progress.INDETERMINATE)
        var commonProgress = Progress(0, BackupSection.entries.size)
        for (section in BackupSection.entries) {
            when (section) {
                BackupSection.INDEX -> output.writeJsonArray(
                    section = BackupSection.INDEX,
                    data = flowOf(BackupIndex()),
                    serializer = serializer(),
                )

                BackupSection.HISTORY -> output.writeJsonArray(
                    section = BackupSection.HISTORY,
                    data = database.getHistoryDao().dump().map { HistoryBackup(it) },
                    serializer = serializer(),
                )

                BackupSection.CATEGORIES -> output.writeJsonArray(
                    section = BackupSection.CATEGORIES,
                    data = database.getFavouriteCategoriesDao().findAll().asFlow().map { CategoryBackup(it) },
                    serializer = serializer(),
                )

                BackupSection.FAVOURITES -> output.writeJsonArray(
                    section = BackupSection.FAVOURITES,
                    data = database.getFavouritesDao().dump().map { FavouriteBackup(it) },
                    serializer = serializer(),
                )

                BackupSection.SETTINGS -> output.writeString(
                    section = BackupSection.SETTINGS,
                    data = dumpSettings(),
                )

                BackupSection.SETTINGS_READER_GRID -> output.writeString(
                    section = BackupSection.SETTINGS_READER_GRID,
                    data = dumpReaderGridSettings(),
                )

                BackupSection.BOOKMARKS -> output.writeJsonArray(
                    section = BackupSection.BOOKMARKS,
                    data = database.getBookmarksDao().dump().map { BookmarkBackup(it.first, it.second) },
                    serializer = serializer(),
                )

                BackupSection.SOURCES -> output.writeJsonArray(
                    section = BackupSection.SOURCES,
                    data = database.getSourcesDao().dumpEnabled().map { SourceBackup(it) },
                    serializer = serializer(),
                )

                BackupSection.SCROBBLING -> output.writeJsonArray(
                    section = BackupSection.SCROBBLING,
                    data = database.getScrobblingDao().dumpEnabled().map { ScrobblingBackup(it) },
                    serializer = serializer(),
                )

                BackupSection.STATS -> output.writeJsonArray(
                    section = BackupSection.STATS,
                    data = database.getStatsDao().dumpEnabled().map { StatisticBackup(it) },
                    serializer = serializer(),
                )

                BackupSection.SAVED_FILTERS -> {
                    val sources = mangaSourcesRepository.getEnabledSources()
                    val filters = sources.flatMap { source ->
                        savedFiltersRepository.getAll(source)
                    }
                    output.writeJsonArray(
                        section = BackupSection.SAVED_FILTERS,
                        data = filters.asFlow(),
                        serializer = serializer(),
                    )
                }
            }
            progress?.emit(commonProgress)
            commonProgress++
        }
        progress?.emit(commonProgress)
    }

    suspend fun restoreBackup(
        input: InputStream,
        sections: Set<BackupSection>,
        progress: FlowCollector<Progress>?,
        allowMissing: Boolean = false,
    ): RestoreReport = withContext(Dispatchers.IO) {
        restoreMutex.withLock {
            progress?.emit(Progress.INDETERMINATE)
            val archive = BackupArchive.read(input, sections)
            val selected = archive.entries.keys
            if (!allowMissing && !selected.containsAll(sections - BackupSection.INDEX)) {
                throw BadBackupFormatException(null)
            }
            val plan = try {
                RestorePlan(archive)
            } catch (_: IllegalArgumentException) {
                throw BadBackupFormatException(null)
            }
            val completed = mutableSetOf<BackupSection>()
            val roomSections = selected - setOf(
                BackupSection.SETTINGS, BackupSection.SETTINGS_READER_GRID, BackupSection.SAVED_FILTERS,
            )
            if (roomSections.isNotEmpty()) {
                database.withTransaction {
                    val categories = plan.categories.mapTo(mutableSetOf()) { it.categoryId.toLong() }
                    if (plan.favourites.isNotEmpty()) {
                        database.getFavouriteCategoriesDao().findAll().mapTo(categories) { it.categoryId.toLong() }
                        if (plan.favourites.any { it.categoryId !in categories }) throw BadBackupFormatException(null)
                    }
                    val historyIds = plan.history.mapTo(mutableSetOf()) { it.mangaId }
                    if (plan.stats.isNotEmpty()) {
                        historyIds.addAll(database.getHistoryDao().findAllIds().asList())
                        if (plan.stats.any { it.mangaId !in historyIds }) throw BadBackupFormatException(null)
                    }
                    with(database) {
                        for (item in plan.categories) getFavouriteCategoriesDao().upsert(item.toEntity())
                        for (item in plan.history) {
                            upsertManga(item.manga)
                            getHistoryDao().upsert(item.toEntity())
                        }
                        for (item in plan.favourites) {
                            upsertManga(item.manga)
                            getFavouritesDao().upsert(item.toEntity())
                        }
                        for (item in plan.bookmarks) {
                            upsertManga(item.manga)
                            getBookmarksDao().upsert(item.bookmarks.map { it.toEntity() })
                        }
                        for (item in plan.sources) getSourcesDao().upsert(item.toEntity())
                        for (item in plan.scrobbling) getScrobblingDao().upsert(item.toEntity())
                        for (item in plan.stats) getStatsDao().upsert(item.toEntity())
                    }
                    currentCoroutineContext().ensureActive()
                }
                completed.addAll(roomSections)
            }
            // Room has committed. Each subsequent store has its own durability boundary.
            for (section in selected - roomSections) {
                currentCoroutineContext().ensureActive()
                progress?.emit(Progress(completed.size, selected.size))
                val saved = try {
                    when (section) {
                        BackupSection.SETTINGS -> settings.restorePortable(plan.preferences)
                        BackupSection.SETTINGS_READER_GRID -> tapGridSettings.restoreGrid(plan.grid)
                        BackupSection.SAVED_FILTERS -> plan.filters.groupBy { it.source }.all { (source, filters) ->
                            currentCoroutineContext().ensureActive()
                            savedFiltersRepository.restore(source, filters)
                        }
                        else -> error("Unexpected restore section")
                    }
                } catch (_: SecurityException) {
                    false
                }
                if (!saved) break
                completed.add(section)
            }
            RestoreReport(completed, selected - completed, plan.skipped)
        }
    }

    private companion object {
        val restoreMutex = Mutex()
    }

    private suspend fun <T> ZipOutputStream.writeJsonArray(
        section: BackupSection,
        data: Flow<T>,
        serializer: SerializationStrategy<T>,
    ) {
        data.onStart {
            putNextEntry(ZipEntry(section.entryName))
            write("[")
        }.onCompletion { error ->
            if (error == null) {
                write("]")
            }
            closeEntry()
            flush()
        }.collectIndexed { index, value ->
            if (index > 0) {
                write(",")
            }
            json.encodeToStream(serializer, value, this)
        }
    }

    private fun ZipOutputStream.writeString(
        section: BackupSection,
        data: String,
    ) {
        putNextEntry(ZipEntry(section.entryName))
        try {
            write("[")
            write(data)
            write("]")
        } finally {
            closeEntry()
            flush()
        }
    }

    private fun OutputStream.write(str: String) = write(str.toByteArray())

    private fun dumpSettings() = JSONObject(BackupPreferences.export(settings.getAllValues())).toString()

    private fun dumpReaderGridSettings(): String {
        return JSONObject(tapGridSettings.getAllValues()).toString()
    }

    private suspend fun MangaDatabase.upsertManga(manga: MangaBackup) {
        val tags = manga.tags.map { it.toEntity() }
        getTagsDao().upsert(tags)
        getMangaDao().upsert(manga.toEntity(), tags)
    }
}
