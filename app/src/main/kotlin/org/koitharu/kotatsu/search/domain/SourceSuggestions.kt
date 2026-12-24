package org.koitharu.kotatsu.search.domain

import org.koitharu.kotatsu.parsers.model.MangaParserSource
import java.net.URI

internal fun Iterable<MangaParserSource>.suggestSources(
	query: String,
	limit: Int,
	matchesDomain: (MangaParserSource, String) -> Boolean,
): List<MangaParserSource> {
	val text = query.trim()
	if (text.length < 2) return emptyList()
	val host = if ('.' in text) {
		try {
			URI(if ("://" in text) text else "https://$text").host?.lowercase()?.removePrefix("www.")
		} catch (_: java.net.URISyntaxException) {
			null
		}
	} else null
	// Use a complete host label, never a substring of another site's name.
	val label = host?.substringBefore('.')?.replace("-", "")
	val matches = mapNotNull { source ->
		val title = source.title
		val rank = when {
			title.equals(text, true) || title.equals(host, true) -> 0
			host != null && title.replace(" ", "").replace("-", "").equals(label, true) &&
				matchesDomain(source, host) -> 1
			title.startsWith(text, true) -> 2
			title.contains(text, true) -> 3
			else -> return@mapNotNull null
		}
		source to rank
	}.sortedBy { it.second }.map { it.first }
	return if (limit > 0) matches.take(limit) else matches
}
