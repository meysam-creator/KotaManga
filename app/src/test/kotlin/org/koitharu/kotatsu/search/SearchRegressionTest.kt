package org.koitharu.kotatsu.search

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Assert.*
import org.junit.Test
import org.koitharu.kotatsu.list.ui.model.ButtonFooter
import org.koitharu.kotatsu.list.ui.model.EmptyState
import org.koitharu.kotatsu.parsers.model.MangaParserSource
import org.koitharu.kotatsu.search.domain.suggestSources
import org.koitharu.kotatsu.search.ui.multi.SearchPhase
import org.koitharu.kotatsu.search.ui.multi.SearchResultsListModel
import org.koitharu.kotatsu.search.ui.multi.nextPhase
import org.koitharu.kotatsu.search.ui.multi.searchBounded
import org.koitharu.kotatsu.search.ui.multi.searchRows
import java.net.UnknownHostException

class SearchRegressionTest {
	private val toonily = MangaParserSource.TOONILY
	private val sources = listOf(MangaParserSource.TOONILY_ME, toonily)
	private val empty = SearchResultsListModel(0, toonily, null, null, emptyList(), null)

	@Test fun twoCharactersTrimAndExactFirst() {
		assertTrue(sources.suggestSources(" t ", 1) { _, _ -> false }.isEmpty())
		assertEquals(2, sources.suggestSources(" tO ", 2) { _, _ -> false }.size)
		assertEquals(toonily, sources.suggestSources(" TOonILY ", 1) { _, _ -> false }.single())
	}

	@Test fun knownHostOnly() {
		fun find(text: String) = sources.suggestSources(text, 3) { source, host ->
			source == toonily && host == "toonily.com"
		}
		assertEquals(listOf(toonily), find("toonily.com"))
		assertEquals(listOf(toonily), find(" HTTPS://WWW.TOONILY.COM/webtoon/ "))
		assertTrue(find("toonily.invalid").isEmpty())
	}

	@Test fun emptyStateActionRequiresFurtherSourcesAndNoPinFilter() {
		for (pins in listOf(false, true)) for (more in listOf(false, true)) {
			val state = nextPhase(pins, more)
			val row = searchRows(listOf(empty), state, true).single() as EmptyState
			assertEquals(!pins && more, row.actionStringRes != 0)
		}
	}

	@Test fun hideEmptyKeepsFailuresAndUnsupported() {
		val failed = empty.copy(error = UnknownHostException())
		val unsupported = empty.copy(unsupported = true)
		val rows = searchRows(listOf(empty, failed, unsupported), SearchPhase.MORE, true)
		assertEquals(listOf(failed, unsupported), rows.take(2))
		assertTrue(rows.last() is ButtonFooter)
	}

	@Test fun expansionIsClaimedOnce() {
		val phase = MutableStateFlow(nextPhase(false, true))
		assertTrue(phase.compareAndSet(SearchPhase.MORE, SearchPhase.EXPANDING))
		assertFalse(phase.compareAndSet(SearchPhase.MORE, SearchPhase.EXPANDING))
		assertFalse(searchRows(listOf(empty), phase.value, false).single() is ButtonFooter)
	}

	@Test fun boundedProgressWithoutDuplicateWork() = runTest {
		var active = 0
		var peak = 0
		val seen = mutableListOf<Int>()
		val first = CompletableDeferred<Unit>()
		val job = launch {
			(1..100).toList().searchBounded {
				active++
				peak = maxOf(peak, active)
				if (it == 1) first.await() else yield()
				seen.add(it)
				active--
			}
		}
		while (seen.isEmpty() && job.isActive) yield()
		assertFalse(job.isCompleted)
		first.complete(Unit)
		job.join()
		assertEquals(4, peak)
		assertEquals((1..100).toList(), seen.sorted())
	}

	@Test fun cancellationStopsQueue() = runTest {
		val started = mutableListOf<Int>()
		val job = launch {
			(1..100).toList().searchBounded {
				started.add(it)
				awaitCancellation()
			}
		}
		while (started.size < 4) yield()
		job.cancelAndJoin()
		assertEquals(listOf(1, 2, 3, 4), started)
	}
}
