package org.koitharu.kotatsu.backups.domain

import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.app.backup.FullBackupDataOutput
import android.content.Context
import android.os.ParcelFileDescriptor
import androidx.annotation.VisibleForTesting
import com.google.common.io.ByteStreams
import kotlinx.coroutines.runBlocking
import org.koitharu.kotatsu.backups.data.BackupRepository
import org.koitharu.kotatsu.core.db.MangaDatabase
import org.koitharu.kotatsu.core.prefs.AppSettings
import org.koitharu.kotatsu.explore.data.MangaSourcesRepository
import org.koitharu.kotatsu.filter.data.SavedFiltersRepository
import org.koitharu.kotatsu.reader.data.TapGridSettings
import java.io.File
import java.io.FileDescriptor
import java.io.FileInputStream
import java.util.EnumSet
import java.io.IOException
import java.util.zip.ZipOutputStream

class AppBackupAgent : BackupAgent() {

	override fun onBackup(
		oldState: ParcelFileDescriptor?,
		data: BackupDataOutput?,
		newState: ParcelFileDescriptor?
	) = Unit

	override fun onRestore(
		data: BackupDataInput?,
		appVersionCode: Int,
		newState: ParcelFileDescriptor?
	) = Unit

	override fun onFullBackup(data: FullBackupDataOutput) {
		withRepository { repository ->
			val file = createBackupFile(this, repository)
			try {
				fullBackupFile(file, data)
			} finally {
				file.delete()
			}
		}
	}

	private fun withRepository(action: (BackupRepository) -> Unit) {
		val context = applicationContext
		val db = MangaDatabase(context)
		try {
			val settings = AppSettings(context)
			action(BackupRepository(
				database = db,
				settings = settings,
				tapGridSettings = TapGridSettings(context),
				mangaSourcesRepository = MangaSourcesRepository(context = context, db = db, settings = settings),
				savedFiltersRepository = SavedFiltersRepository(context),
			))
		} finally {
			db.close()
		}
	}

	override fun onRestoreFile(
		data: ParcelFileDescriptor,
		size: Long,
		destination: File?,
		type: Int,
		mode: Long,
		mtime: Long
	) {
		// Never let an older system snapshot overwrite raw preferences or database files.
		if (destination?.name?.endsWith(".bk.zip") == true && type == TYPE_FILE) {
			withRepository { restoreBackupFile(data.fileDescriptor, size, it) }
		} else {
			ByteStreams.skipFully(FileInputStream(data.fileDescriptor), size)
		}
	}

	@VisibleForTesting
	fun createBackupFile(context: Context, repository: BackupRepository): File {
		val dir = File(context.filesDir, "system-backup").apply { mkdirs() }
		val file = File.createTempFile("snapshot-", ".bk.zip", dir)
		var complete = false
		try {
			ZipOutputStream(file.outputStream()).use { output ->
				runBlocking { repository.createBackup(output, null) }
			}
			complete = true
			return file
		} finally {
			if (!complete) file.delete()
		}
	}

	@VisibleForTesting
	fun restoreBackupFile(fd: FileDescriptor, size: Long, repository: BackupRepository) {
		ByteStreams.limit(FileInputStream(fd), size).use { input ->
			val sections = EnumSet.allOf(BackupSection::class.java)
			val report = runBlocking {
				repository.restoreBackup(input, sections, null, allowMissing = true)
			}
			if (report.failed.isNotEmpty()) throw IOException("Incomplete restore")
		}
	}
}
