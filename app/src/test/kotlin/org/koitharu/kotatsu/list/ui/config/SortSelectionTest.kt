package org.koitharu.kotatsu.list.ui.config

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class SortSelectionTest {
	@Test fun readsOnceOffCallerThread() = runBlocking {
		val caller = Thread.currentThread()
		var reads = 0
		assertEquals("name", readCategoryOrder("fallback") {
			assertNotSame(caller, Thread.currentThread())
			reads++
			"name"
		})
		assertEquals(1, reads)
	}

	@Test fun missingCategoryUsesFallback() = runBlocking {
		assertEquals("fallback", readCategoryOrder("fallback") { error("category removed") })
	}

	@Test fun cancellationDoesNotSelectFallback() {
		assertThrows(CancellationException::class.java) {
			runBlocking { readCategoryOrder("fallback") { throw CancellationException() } }
		}
	}
}
