package org.koitharu.kotatsu.backups.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import org.koitharu.kotatsu.backups.data.model.BookmarkBackup
import org.koitharu.kotatsu.backups.data.model.CategoryBackup
import org.koitharu.kotatsu.backups.data.model.FavouriteBackup
import org.koitharu.kotatsu.backups.data.model.HistoryBackup
import org.koitharu.kotatsu.backups.data.model.ScrobblingBackup
import org.koitharu.kotatsu.backups.data.model.SourceBackup
import org.koitharu.kotatsu.backups.data.model.StatisticBackup
import org.koitharu.kotatsu.backups.domain.BackupSection
import org.koitharu.kotatsu.filter.data.PersistableFilter
import org.koitharu.kotatsu.reader.domain.TapGridArea
import org.koitharu.kotatsu.reader.ui.tapgrid.TapAction

data class RestoreReport(
	val completed: Set<BackupSection>,
	val failed: Set<BackupSection>,
	val skipped: Int,
)

/** Decode every selected section before opening the Room transaction. */
internal class RestorePlan(archive: BackupArchive) {
	private val entries = archive.entries
	private val json = Json {
		ignoreUnknownKeys = true
		allowSpecialFloatingPointValues = true // legacy unknown manga ratings
	}
	var skipped = archive.skipped
		private set

	val categories = rows<CategoryBackup>(BackupSection.CATEGORIES) { it.categoryId }
	val history = rows<HistoryBackup>(BackupSection.HISTORY) {
		require(it.manga.id == it.mangaId && it.page >= 0 && it.scroll.isFinite())
		it.mangaId
	}
	val favourites = rows<FavouriteBackup>(BackupSection.FAVOURITES) {
		require(it.manga.id == it.mangaId)
		it.mangaId to it.categoryId
	}
	val bookmarks = rows<BookmarkBackup>(BackupSection.BOOKMARKS) { item ->
		val pages = mutableSetOf<Long>()
		require(item.bookmarks.all { it.mangaId == item.manga.id && it.page >= 0 && pages.add(it.pageId) })
		item.manga.id
	}
	val sources = rows<SourceBackup>(BackupSection.SOURCES) {
		require(it.source.isNotBlank())
		it.source
	}
	val scrobbling = rows<ScrobblingBackup>(BackupSection.SCROBBLING) { Triple(it.scrobbler, it.id, it.mangaId) }
	val stats = rows<StatisticBackup>(BackupSection.STATS) {
		require(it.duration >= 0 && it.pages >= 0)
		it.mangaId to it.startedAt
	}
	val filters = rows<PersistableFilter>(BackupSection.SAVED_FILTERS) {
		require(it.name.isNotBlank())
		Json.encodeToString(it) // Validate serialization before committing unrelated sections.
		it.source.name to it.id
	}
	val preferences = settings(BackupSection.SETTINGS, BackupPreferences::decode)
	val grid = settings(BackupSection.SETTINGS_READER_GRID) { values ->
		val init = values["_init"]
		require(init is JsonPrimitive && !init.isString && init.booleanOrNull == true)
		val result = mutableMapOf<String, Any>("_init" to true)
		for ((key, value) in values) {
			if (TapGridArea.entries.none { it.name == key.removeSuffix("_long") }) continue
			require(value is JsonPrimitive && value.isString && TapAction.entries.any { it.name == value.content })
			result[key] = value.content
		}
		result
	}

	private fun settings(section: BackupSection, decode: (JsonObject) -> Map<String, Any>): Map<String, Any> {
		val raw = entries[section] ?: return emptyMap()
		val obj = requireNotNull(json.decodeFromString<List<JsonObject>>(raw).singleOrNull())
		return decode(obj).also { skipped += obj.size - it.size }
	}

	private inline fun <reified T> rows(section: BackupSection, key: (T) -> Any): List<T> {
		val raw = entries[section] ?: return emptyList()
		val rows = json.decodeFromString<List<T>>(raw)
		val ids = mutableSetOf<Any>()
		require(rows.all { ids.add(key(it)) })
		return rows
	}
}
