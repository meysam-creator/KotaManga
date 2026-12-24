package org.koitharu.kotatsu.settings.backup

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.database.sqlite.SQLiteException
import androidx.preference.PreferenceManager
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.koitharu.kotatsu.backups.data.BackupRepository
import org.koitharu.kotatsu.backups.domain.BackupSection
import org.koitharu.kotatsu.core.db.MangaDatabase
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.explore.data.MangaSourcesRepository
import org.koitharu.kotatsu.filter.data.SavedFiltersRepository
import org.koitharu.kotatsu.reader.data.TapGridSettings
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(AndroidJUnit4::class)
class RestoreIntegrityTest {
	private val target = InstrumentationRegistry.getInstrumentation().targetContext
	private val prefix = "restore-test-${UUID.randomUUID()}-"
	private val context = object : ContextWrapper(target) {
		override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences =
			target.getSharedPreferences(prefix + name, Context.MODE_PRIVATE)
	}

	private fun archive(): ByteArray {
		val bytes = ByteArrayOutputStream()
		ZipOutputStream(bytes).use { zip ->
			fun write(name: String, data: String) {
				zip.putNextEntry(ZipEntry(name))
				zip.write(data.toByteArray())
				zip.closeEntry()
			}
			write("index", """[{"app_id":"org.koitharu.kotatsu","app_version":352,"created_at":1}]""")
			write("settings", """[{"grid_size":92,"app_password":"bad","proxy_login":"","proxy_password":"",
				"protect_app_bio":false,"incognito":false}]""")
			write("categories", """[{"category_id":1,"title":"A","created_at":1,"sort_key":1},
				{"category_id":2,"title":"B","created_at":2,"sort_key":2}]""")
		}
		return bytes.toByteArray()
	}

	private fun repository(db: MangaDatabase): BackupRepository {
		val settings = AppSettings(context)
		return BackupRepository(db, settings, TapGridSettings(context),
			MangaSourcesRepository(context, db, settings), SavedFiltersRepository(context))
	}

	@Test fun protectedPreferencesAndSelectiveRestore() = runTest {
		val db = Room.inMemoryDatabaseBuilder(context, MangaDatabase::class.java).build()
		try {
			val prefs = PreferenceManager.getDefaultSharedPreferences(context)
			val before = mapOf("app_password" to "local", "proxy_login" to "login", "proxy_password" to "pass")
			val editor = prefs.edit()
			before.forEach { (key, value) -> editor.putString(key, value) }
			assertTrue(editor.putBoolean("protect_app_bio", true).putBoolean("incognito", true).commit())
			val report = repository(db).restoreBackup(archive().inputStream(), setOf(BackupSection.SETTINGS), null)
			assertTrue(report.failed.isEmpty())
			before.forEach { (key, value) -> assertEquals(value, prefs.getString(key, null)) }
			assertTrue(prefs.getBoolean("protect_app_bio", false))
			assertTrue(prefs.getBoolean("incognito", false))
			assertEquals(92, prefs.getInt("grid_size", 0))
			assertTrue(db.getFavouriteCategoriesDao().findAll().isEmpty())
		} finally {
			db.close()
		}
	}

	@Test fun failedSecondInsertRollsBackFirstAndLeavesSettingsUntouched() = runTest {
		val db = Room.inMemoryDatabaseBuilder(context, MangaDatabase::class.java).build()
		try {
			val prefs = PreferenceManager.getDefaultSharedPreferences(context)
			assertTrue(prefs.edit().putInt("grid_size", 100).commit())
			db.openHelper.writableDatabase.execSQL("""
				CREATE TRIGGER simulate_failure BEFORE INSERT ON favourite_categories
				WHEN NEW.category_id = 2 BEGIN SELECT RAISE(ABORT, 'test failure'); END
			""".trimIndent())
			try {
				repository(db).restoreBackup(archive().inputStream(),
					setOf(BackupSection.CATEGORIES, BackupSection.SETTINGS), null)
				fail("Expected transaction failure")
			} catch (_: SQLiteException) {
				assertTrue(db.getFavouriteCategoriesDao().findAll().isEmpty())
				assertEquals(100, prefs.getInt("grid_size", 0))
			}
		} finally {
			db.close()
		}
	}
}
