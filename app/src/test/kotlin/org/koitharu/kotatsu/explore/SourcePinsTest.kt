package org.koitharu.kotatsu.explore

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.koitharu.kotatsu.core.model.MangaSourceInfo
import org.koitharu.kotatsu.core.parser.external.ExternalMangaSource
import org.koitharu.kotatsu.explore.data.changePins
import org.koitharu.kotatsu.explore.data.effectivePins
import org.koitharu.kotatsu.parsers.model.MangaParserSource

class SourcePinsTest {
	@Test fun externalPinsAreIncludedOnce() {
		val plugin = ExternalMangaSource("test", "provider")
		val external = MangaSourceInfo(plugin, true, true)
		val parser = MangaSourceInfo(MangaParserSource.TOONILY, true, true)
		val pins = listOf(external, external, parser, MangaSourceInfo(MangaParserSource.TOONILY_ME, true, false))
		assertEquals(setOf(plugin, parser.mangaSource), pins.effectivePins())
	}

	@Test fun onlyChangedPinsAreReversed() = runTest {
		for (target in listOf(true, false)) {
			val pins = mutableMapOf("A" to true, "B" to false)
			val changed = changePins(pins.keys, setOf("A"), target) { name, pinned -> pins[name] = pinned }
			assertEquals(setOf(if (target) "B" else "A"), changed)
			assertEquals(setOf(target), pins.values.toSet())
			changed.forEach { pins[it] = !target }
			assertEquals(mapOf("A" to true, "B" to false), pins)
		}
	}
}
