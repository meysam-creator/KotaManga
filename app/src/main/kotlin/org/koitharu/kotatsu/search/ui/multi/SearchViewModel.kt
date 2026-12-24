package org.koitharu.kotatsu.search.ui.multi

import androidx.collection.ArraySet
import androidx.collection.LongSet
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.model.LocalMangaSource
import org.koitharu.kotatsu.core.model.UnknownMangaSource
import org.koitharu.kotatsu.core.nav.AppRouter
import org.koitharu.kotatsu.core.prefs.ListMode
import org.koitharu.kotatsu.core.ui.BaseViewModel
import org.koitharu.kotatsu.core.util.ext.append
import org.koitharu.kotatsu.core.util.ext.toLocale
import org.koitharu.kotatsu.explore.data.MangaSourcesRepository
import org.koitharu.kotatsu.favourites.domain.FavouritesRepository
import org.koitharu.kotatsu.history.data.HistoryRepository
import org.koitharu.kotatsu.list.domain.MangaListMapper
import org.koitharu.kotatsu.list.ui.model.ListModel
import org.koitharu.kotatsu.list.ui.model.LoadingState
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaParserSource
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import org.koitharu.kotatsu.search.domain.SearchKind
import org.koitharu.kotatsu.search.domain.SearchV2Helper
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
	savedStateHandle: SavedStateHandle,
	private val mangaListMapper: MangaListMapper,
	private val searchHelperFactory: SearchV2Helper.Factory,
	private val sourcesRepository: MangaSourcesRepository,
	private val historyRepository: HistoryRepository,
	private val favouritesRepository: FavouritesRepository,
) : BaseViewModel() {

	val query = savedStateHandle.get<String>(AppRouter.KEY_QUERY).orEmpty().trim()
	val kind = savedStateHandle.get<SearchKind>(AppRouter.KEY_KIND) ?: SearchKind.SIMPLE

	private val phase = MutableStateFlow(SearchPhase.LOADING)
	private val hideEmpty = MutableStateFlow(false)
	private val results = MutableStateFlow<List<SearchResultsListModel>>(emptyList())
	private var pinnedOnly = false
	private var searchJob: Job? = null

	val list: StateFlow<List<ListModel>> = combine(results, phase, hideEmpty) { groups, state, hide ->
		searchRows(groups, state, hide)
	}.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Eagerly, listOf(LoadingState))

	init {
		doSearch()
	}

	fun getItems(ids: LongSet): Set<Manga> {
		val snapshot = results.value
		val result = ArraySet<Manga>(ids.size)
		snapshot.forEach { x ->
			for (item in x.list) {
				if (item.id in ids) {
					result.add(item.manga)
				}
			}
		}
		return result
	}

	fun retry() {
		if (!phase.value.loading) doSearch()
	}

	fun setPinnedOnly(value: Boolean) {
		if (pinnedOnly == value) return
		pinnedOnly = value
		doSearch()
	}

	fun setHideEmpty(value: Boolean) {
		hideEmpty.value = value
	}

	fun continueSearch() {
		if (pinnedOnly || !phase.compareAndSet(SearchPhase.MORE, SearchPhase.EXPANDING)) return
		searchJob = launchLoadingJob {
			try {
				val previous = results.value.mapTo(hashSetOf()) { it.source.name }
				val sources = withContext(Dispatchers.Default) {
					sourcesRepository.getDisabledSources().filterNot { it.name in previous }
						.sortedByDescending { it.priority() }
				}
				searchSources(sources, skipUnsupported = true)
			} finally {
				phase.compareAndSet(SearchPhase.EXPANDING, SearchPhase.DONE)
			}
		}
	}

	private fun doSearch() {
		val previous = searchJob
		previous?.cancel()
		phase.value = SearchPhase.LOADING
		results.value = emptyList()
		val pins = pinnedOnly
		searchJob = launchLoadingJob {
			previous?.cancelAndJoin()
			try {
				coroutineScope {
					launch { appendResult(withContext(Dispatchers.Default) { searchHistory() }) }
					launch { appendResult(withContext(Dispatchers.Default) { searchFavorites() }) }
					launch { appendResult(withContext(Dispatchers.Default) { searchLocal() }) }
					val sources = withContext(Dispatchers.Default) {
						if (pins) sourcesRepository.getPinnedSources().toList() else sourcesRepository.getEnabledSources()
					}
					searchSources(sources.distinctBy { it.name }, skipUnsupported = false)
				}
				val more = !pins && withContext(Dispatchers.Default) {
					sourcesRepository.getDisabledSources().any { source ->
						ensureActive()
						runCatchingCancellable {
							val helper = searchHelperFactory.create(source)
							helper.allowed && helper.supports(kind)
						}.getOrDefault(false)
					}
				}
				phase.value = nextPhase(pins, more)
			} finally {
				if (searchJob == currentCoroutineContext()[Job]) {
					phase.compareAndSet(SearchPhase.LOADING, SearchPhase.DONE)
				}
			}
		}
	}

	private suspend fun searchSources(sources: List<MangaSource>, skipUnsupported: Boolean) {
		sources.searchBounded { source ->
			val group = withContext(Dispatchers.Default) { searchSource(source, skipUnsupported) }
			appendResult(group)
		}
	}

	private suspend fun searchSource(source: MangaSource, skipUnsupported: Boolean): SearchResultsListModel? =
		runCatchingCancellable {
			val helper = searchHelperFactory.create(source)
			if (!helper.allowed) return@runCatchingCancellable null
			if (!helper.supports(kind)) {
				return@runCatchingCancellable if (skipUnsupported) null else
					SearchResultsListModel(0, source, null, null, emptyList(), null, unsupported = true)
			}
			val result = helper(query, kind)
			SearchResultsListModel(
				titleResId = 0,
				source = source,
				listFilter = result?.listFilter,
				sortOrder = result?.sortOrder,
				list = if (result == null) emptyList() else mangaListMapper.toListModelList(
					manga = result.manga,
					mode = ListMode.GRID,
				),
				error = null,
			)
		}.getOrElse { error ->
			SearchResultsListModel(0, source, null, null, emptyList(), error)
		}

	private suspend fun searchHistory(): SearchResultsListModel? = runCatchingCancellable {
		historyRepository.search(query, kind, Int.MAX_VALUE)
	}.fold(
		onSuccess = { result ->
			if (result.isNotEmpty()) {
				SearchResultsListModel(
					titleResId = R.string.history,
					source = UnknownMangaSource,
					list = mangaListMapper.toListModelList(manga = result, mode = ListMode.GRID),
					error = null,
					listFilter = null,
					sortOrder = null,
				)
			} else {
				null
			}
		},
		onFailure = { error ->
			SearchResultsListModel(
				titleResId = R.string.history,
				source = UnknownMangaSource,
				list = emptyList(),
				error = error,
				listFilter = null,
				sortOrder = null,
			)
		},
	)

	private suspend fun searchFavorites(): SearchResultsListModel? = runCatchingCancellable {
		favouritesRepository.search(query, kind, Int.MAX_VALUE)
	}.fold(
		onSuccess = { result ->
			if (result.isNotEmpty()) {
				SearchResultsListModel(
					titleResId = R.string.favourites,
					source = UnknownMangaSource,
					list = mangaListMapper.toListModelList(
						manga = result,
						mode = ListMode.GRID,
						flags = MangaListMapper.NO_FAVORITE,
					),
					error = null,
					listFilter = null,
					sortOrder = null,
				)
			} else {
				null
			}
		},
		onFailure = { error ->
			SearchResultsListModel(
				titleResId = R.string.favourites,
				source = UnknownMangaSource,
				list = emptyList(),
				error = error,
				listFilter = null,
				sortOrder = null,
			)
		},
	)

	private suspend fun searchLocal(): SearchResultsListModel? = runCatchingCancellable {
		searchHelperFactory.create(LocalMangaSource).invoke(query, kind)
	}.fold(
		onSuccess = { result ->
			if (!result?.manga.isNullOrEmpty()) {
				SearchResultsListModel(
					titleResId = 0,
					source = LocalMangaSource,
					list = mangaListMapper.toListModelList(
						manga = result.manga,
						mode = ListMode.GRID,
						flags = MangaListMapper.NO_SAVED,
					),
					error = null,
					listFilter = result.listFilter,
					sortOrder = result.sortOrder,
				)
			} else {
				null
			}
		},
		onFailure = { error ->
			SearchResultsListModel(
				titleResId = 0,
				source = LocalMangaSource,
				list = emptyList(),
				error = error,
				listFilter = null,
				sortOrder = null,
			)
		},
	)

	private suspend fun appendResult(item: SearchResultsListModel?) {
		currentCoroutineContext().ensureActive()
		if (item != null) {
			results.append(item)
		}
	}

	private fun MangaSource.priority(): Int {
		var res = 0
		if (this is MangaParserSource) {
			if (locale.toLocale() == Locale.getDefault()) res += 2
		}
		return res
	}
}
