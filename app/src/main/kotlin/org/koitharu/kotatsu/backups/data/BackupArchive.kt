package org.koitharu.kotatsu.backups.data

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import org.koitharu.kotatsu.backups.domain.BackupSection
import org.koitharu.kotatsu.core.exceptions.BadBackupFormatException
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.zip.CRC32
import java.util.zip.ZipException
import java.util.zip.ZipFile

internal class UnsupportedBackupVersion : IOException()

internal data class BackupArchive(
	val createdAt: Long,
	val entries: Map<BackupSection, String>,
	val skipped: Int,
) {
	companion object {
		// Metadata only, never downloaded page images. Bound both compressed and expanded input.
		private const val LIMIT = 32 * 1024 * 1024

		suspend fun read(input: InputStream, selected: Set<BackupSection>): BackupArchive {
			val file = File.createTempFile("restore-", ".zip")
			try {
				val context = currentCoroutineContext()
				val buffer = ByteArray(8192)
				file.outputStream().use { out ->
					var size = 0
					while (true) {
						context.ensureActive()
						val n = input.read(buffer)
						if (n < 0) break
						size += n
						require(size <= LIMIT)
						out.write(buffer, 0, n)
					}
				}
				return ZipFile(file).use { zip ->
					require(zip.size() in 1..128)
					val entries = mutableMapOf<BackupSection, String>()
					val seen = mutableSetOf<BackupSection>()
					var remaining = LIMIT
					var skipped = 0
					for (entry in zip.entries()) {
						context.ensureActive()
						val section = BackupSection.of(entry)
						if (section == null) {
							skipped++
							continue
						}
						require(seen.add(section))
						if (section != BackupSection.INDEX && section !in selected) continue
						require(entry.size in 1L..remaining.toLong())
						val bytes = ByteArray(entry.size.toInt())
						zip.getInputStream(entry).use { stream ->
							var offset = 0
							while (offset < bytes.size) {
								context.ensureActive()
								val n = stream.read(bytes, offset, minOf(buffer.size, bytes.size - offset))
								require(n > 0)
								offset += n
							}
							require(stream.read() == -1)
						}
						require(CRC32().apply { update(bytes) }.value == entry.crc)
						remaining -= bytes.size
						entries[section] = bytes.decodeToString(throwOnInvalidSequence = true)
					}
					val index = Json.parseToJsonElement(requireNotNull(entries.remove(BackupSection.INDEX)))
					require(index is JsonArray && index.size == 1)
					val info = index.single()
					require(info is JsonObject)
					val app = info["app_id"]
					require(app is JsonPrimitive && app.isString)
					require(app.content in setOf("org.koitharu.kotatsu", "org.koitharu.kotatsu.debug", "org.koitharu.kotatsu.nightly"))
					fun number(key: String) = (info[key] as? JsonPrimitive)?.takeUnless { it.isString }
					require((number("app_version")?.intOrNull ?: 0) > 0)
					if ("format_version" in info && number("format_version")?.intOrNull != 1) {
						throw UnsupportedBackupVersion()
					}
					val created = requireNotNull(number("created_at")?.longOrNull)
					require(created >= 0 && entries.isNotEmpty())
					BackupArchive(created, entries, skipped)
				}
			} catch (_: IllegalArgumentException) {
				throw BadBackupFormatException(null)
			} catch (_: ZipException) {
				throw BadBackupFormatException(null)
			} finally {
				file.delete()
			}
		}
	}
}
