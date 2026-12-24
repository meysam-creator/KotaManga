package org.koitharu.kotatsu.list.ui.config

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal suspend fun <T> readCategoryOrder(fallback: T, read: suspend () -> T): T =
	withContext(Dispatchers.IO) {
		try {
			read()
		} catch (e: CancellationException) {
			throw e
		} catch (_: RuntimeException) {
			// A category can disappear while the sheet is opening. Never persist the fallback.
			fallback
		}
	}
