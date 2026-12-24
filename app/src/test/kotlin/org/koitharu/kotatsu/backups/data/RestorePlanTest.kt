package org.koitharu.kotatsu.backups.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.*
import org.junit.Test
import org.koitharu.kotatsu.backups.domain.BackupSection
import org.koitharu.kotatsu.core.exceptions.BadBackupFormatException
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class RestorePlanTest {
	private val index = """[{"app_id":"org.koitharu.kotatsu","app_version":352,"created_at":1,"future":true}]"""
	private fun archive(vararg entries: Pair<String, String>): ByteArray {
		val bytes = ByteArrayOutputStream()
		ZipOutputStream(bytes).use { zip ->
			for ((key, value) in entries) {
				zip.putNextEntry(ZipEntry(key))
				zip.write(value.toByteArray())
				zip.closeEntry()
			}
		}
		return bytes.toByteArray()
	}

	private fun read(bytes: ByteArray, sections: Set<BackupSection> = BackupSection.entries.toSet()) =
		runBlocking { RestorePlan(BackupArchive.read(bytes.inputStream(), sections)) }

	private fun decodeSettings(raw: String) = BackupPreferences.decode(Json.parseToJsonElement(raw).jsonObject)

	@Test fun missingPasswordSurvives() {
		val local = mapOf("app_password" to "local")
		assertEquals(local, local + decodeSettings("{}"))
	}

	@Test fun proxyCredentialsNeverTravel() {
		val local = mapOf("proxy_login" to "local", "proxy_password" to "secret")
		assertTrue(BackupPreferences.export(local).isEmpty())
		assertEquals(local, local + decodeSettings("""{"proxy_login":"a","proxy_password":"b","proxy_address":"elsewhere"}"""))
	}

	@Test fun forgedSecurityKeysAreIgnored() {
		val settings = """{"app_password":"","app_password_num":false,"protect_app_bio":false,"protect_app":false,
			"incognito":false,"incognito_nsfw":"NO","ssl_bypass":true,"discord_token":"x","no_nsfw":false,
			"backup_periodic_tg_chat_id":"x","future_secret":"x"}"""
		assertTrue(decodeSettings(settings).isEmpty())
		assertTrue(BackupPreferences.export(Json.parseToJsonElement(settings).jsonObject).isEmpty())
	}

	@Test fun typedSettingsAndMissingKeys() {
		val plan = read(archive("index" to index, "settings" to
			"""[{"grid_size":92,"amoled_theme":true,"as_speed":0.25,"reader_crop":["STANDARD"],"unknown":0}]"""))
		assertEquals(mapOf("grid_size" to 92, "amoled_theme" to true, "as_speed" to .25f,
			"reader_crop" to setOf("STANDARD")), plan.preferences)
		assertEquals(1, plan.skipped)
	}

	@Test fun rejectsWrongTypes() {
		for (value in listOf("""{"grid_size":"90"}""", """{"amoled_theme":1}""", """{"reader_crop":[42]}""")) {
			assertThrows(IllegalArgumentException::class.java) { decodeSettings(value) }
		}
	}

	@Test fun emptyOrTruncated() {
		val valid = archive("index" to index, "settings" to "[{}]")
		for (bytes in listOf(byteArrayOf(), valid.copyOf(valid.size - 12), archive("index" to index))) {
			assertThrows(BadBackupFormatException::class.java) { read(bytes) }
		}
	}

	@Test fun rejectsLateCorruptionAndDuplicates() {
		for (data in listOf("[", "{}", "[]", "[{},{}]")) {
			assertThrows(IllegalArgumentException::class.java) {
				read(archive("index" to index, "history" to "[]", "settings" to data))
			}
		}
		assertThrows(BadBackupFormatException::class.java) {
			read(archive("index" to index, "settings" to "[{}]", "SETTINGS" to "[{}]"))
		}
	}

	@Test fun unsupportedFormat() {
		assertThrows(UnsupportedBackupVersion::class.java) {
			read(archive("index" to index.replace("}", ""","format_version":2}"""), "history" to "[]"))
		}
	}

	@Test fun actualLegacyFixture() {
		val plan = read(File("src/androidTest/assets/kotatsu_test.bak").readBytes())
		assertEquals(6, plan.history.size)
		assertEquals(2, plan.categories.size)
		assertEquals(15, plan.favourites.size)
	}

	@Test fun selectiveImportIgnoresUnselectedData() {
		val plan = read(archive("index" to index, "history" to "[", "settings" to """[{"theme":"2"}]"""),
			setOf(BackupSection.SETTINGS))
		assertEquals("2", plan.preferences["theme"])
		assertTrue(plan.history.isEmpty())
	}

	@Test fun readerGridRequiresExplicitInitialization() {
		assertThrows(IllegalArgumentException::class.java) { read(archive("index" to index, "reader_grid" to "[{}]")) }
		val grid = read(archive("index" to index, "reader_grid" to """[{"_init":true,"CENTER":"TOGGLE_UI"}]""")).grid
		assertEquals("TOGGLE_UI", grid["CENTER"])
	}

	@Test fun cancellationPreventsApplyingPlan() {
		val bytes = archive("index" to index, "settings" to """[{"theme":"2"}]""")
		val state = mutableMapOf<String, Any>("theme" to "1")
		assertThrows(CancellationException::class.java) {
			runBlocking {
				cancel()
				state.putAll(RestorePlan(BackupArchive.read(bytes.inputStream(), BackupSection.entries.toSet())).preferences)
			}
		}
		assertEquals("1", state["theme"])
	}

	@Test fun conflictingRowsCannotReachStorage() {
		val row = """{"category_id":3,"created_at":1,"sort_key":0,"title":"Test"}"""
		assertThrows(IllegalArgumentException::class.java) {
			read(archive("index" to index, "categories" to "[$row,$row]"))
		}
	}

	@Test fun rejectsMismatchedMangaId() {
		val row = """{"manga_id":1,"category_id":2,"created_at":1,"manga":{"id":2,"title":"A",
			"url":"a","public_url":"a","cover_url":"a","source":"sample"}}"""
		assertThrows(IllegalArgumentException::class.java) {
			read(archive("index" to index, "favourites" to "[$row]"))
		}
	}

	@Test fun optionalFieldsCanBeMissing() {
		val plan = read(archive("index" to index, "categories" to
			"""[{"category_id":1,"created_at":0,"sort_key":0,"title":"A","future":true}]"""))
		assertEquals("A", plan.categories.single().title)
	}
}
