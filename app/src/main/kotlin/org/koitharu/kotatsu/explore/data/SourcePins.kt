package org.koitharu.kotatsu.explore.data

import org.koitharu.kotatsu.core.model.MangaSourceInfo
import org.koitharu.kotatsu.parsers.model.MangaSource

internal fun Iterable<MangaSource>.effectivePins(): Set<MangaSource> =
	filterIsInstance<MangaSourceInfo>().filter { it.isEnabled && it.isPinned }.mapTo(linkedSetOf()) { it.mangaSource }

internal suspend fun changePins(
	names: Set<String>,
	pinned: Set<String>,
	target: Boolean,
	write: suspend (String, Boolean) -> Unit,
): Set<String> {
	val changed = names.filterTo(mutableSetOf()) { (it in pinned) != target }
	for (name in changed) write(name, target)
	return changed
}
