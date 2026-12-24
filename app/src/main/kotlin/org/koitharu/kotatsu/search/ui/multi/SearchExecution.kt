package org.koitharu.kotatsu.search.ui.multi

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.list.ui.model.ButtonFooter
import org.koitharu.kotatsu.list.ui.model.EmptyState
import org.koitharu.kotatsu.list.ui.model.ListModel
import org.koitharu.kotatsu.list.ui.model.LoadingFooter
import org.koitharu.kotatsu.list.ui.model.LoadingState

internal enum class SearchPhase {
	LOADING, MORE, EXPANDING, DONE;

	val loading get() = this == LOADING || this == EXPANDING
}

internal fun nextPhase(pinnedOnly: Boolean, hasMore: Boolean): SearchPhase =
	if (!pinnedOnly && hasMore) SearchPhase.MORE else SearchPhase.DONE

// Keep a fixed number of consumers even when the entire catalogue is selected.
internal suspend fun <T> List<T>.searchBounded(search: suspend (T) -> Unit) = coroutineScope {
	val queue = iterator()
	repeat(minOf(4, size)) {
		launch {
			while (true) {
				ensureActive()
				val item = synchronized(queue) {
					if (!queue.hasNext()) return@launch
					queue.next()
				}
				search(item)
			}
		}
	}
}

internal fun searchRows(
	groups: List<SearchResultsListModel>,
	state: SearchPhase,
	hide: Boolean,
): List<ListModel> {
	val visible = if (hide) groups.filterNot { it.isEmptyResult } else groups
	return when {
		visible.all { it.isEmptyResult } -> listOf(
			if (state.loading) LoadingState else EmptyState(
				icon = R.drawable.ic_empty_common,
				textPrimary = R.string.nothing_found,
				textSecondary = R.string.text_search_holder_secondary,
				actionStringRes = if (state == SearchPhase.MORE) R.string.search_disabled_sources else 0,
			),
		)
		state.loading -> visible + LoadingFooter()
		state == SearchPhase.MORE -> visible + ButtonFooter(R.string.search_disabled_sources)
		else -> visible
	}
}
