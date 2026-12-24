package org.koitharu.kotatsu.backups.ui

import android.content.Context
import android.net.Uri
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.PendingIntentCompat
import androidx.core.app.ShareCompat
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.ErrorReporterReceiver
import org.koitharu.kotatsu.core.nav.AppRouter
import org.koitharu.kotatsu.core.ui.CoroutineIntentService
import org.koitharu.kotatsu.core.util.CompositeResult
import org.koitharu.kotatsu.core.util.ext.checkNotificationPermission
import org.koitharu.kotatsu.core.util.ext.getDisplayMessage
import org.koitharu.kotatsu.core.util.ext.getFileDisplayName
import androidx.appcompat.R as appcompatR

abstract class BaseBackupRestoreService : CoroutineIntentService() {

	protected abstract val notificationTag: String
	protected abstract val isRestoreService: Boolean

	protected lateinit var notificationManager: NotificationManagerCompat
		private set

	override fun onCreate() {
		super.onCreate()
		notificationManager = NotificationManagerCompat.from(applicationContext)
		createNotificationChannel(this)
	}

	override fun IntentJobContext.onError(error: Throwable) {
		if (isRestoreService && !applicationContext.checkNotificationPermission(CHANNEL_ID)) {
			android.os.Handler(mainLooper).post {
				android.widget.Toast.makeText(applicationContext, error.restoreMessage(resources), android.widget.Toast.LENGTH_LONG).show()
			}
			return
		}
		showResultNotification(null, CompositeResult.failure(error))
	}

	protected fun IntentJobContext.showResultNotification(
		fileUri: Uri?,
		result: CompositeResult,
		summary: String? = null,
	) {
		if (!applicationContext.checkNotificationPermission(CHANNEL_ID)) {
			return
		}
		val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
			.setPriority(NotificationCompat.PRIORITY_HIGH)
			.setDefaults(0)
			.setSilent(true)
			.setAutoCancel(true)
			.setSubText(fileUri?.let { contentResolver.getFileDisplayName(it) })
		when {
			result.isAllSuccess -> {
				if (isRestoreService) {
					notification
						.setContentTitle(getString(R.string.restoring_backup))
						.setContentText(getString(R.string.data_restored_success))
				} else {
					notification
						.setContentTitle(getString(R.string.backup_saved))
						.setContentText(fileUri?.let { contentResolver.getFileDisplayName(it) })
						.setSubText(null)

				}
				notification.setSmallIcon(R.drawable.ic_stat_done)
			}

			result.isAllFailed || !isRestoreService -> {
				val title = getString(if (isRestoreService) R.string.data_not_restored else R.string.error_occurred)
				val message = result.failures.joinToString("\n") {
					if (isRestoreService) it.restoreMessage(resources) else it.getDisplayMessage(applicationContext.resources)
				}
				notification
					.setContentTitle(title)
					.setContentText(message)
					.setBigText(title, message)
					.setSmallIcon(android.R.drawable.stat_notify_error)
				if (!isRestoreService) result.failures.firstNotNullOfOrNull { error ->
					ErrorReporterReceiver.getNotificationAction(applicationContext, error, startId, notificationTag)
				}?.let { action ->
					notification.addAction(action)
				}
			}

			else -> {
				notification
					.setContentTitle(getString(R.string.restoring_backup))
					.setContentText(getString(R.string.data_restored_with_errors))
					.setSmallIcon(R.drawable.ic_stat_done)
			}
		}
		if (summary != null) {
			notification.setContentText(summary).setBigText(getString(R.string.restoring_backup), summary)
		}
		notification.setContentIntent(
			PendingIntentCompat.getActivity(
				applicationContext,
				0,
				AppRouter.homeIntent(this@BaseBackupRestoreService),
				0,
				false,
			),
		)
		if (!isRestoreService && fileUri != null) {
			val shareIntent = ShareCompat.IntentBuilder(this@BaseBackupRestoreService)
				.setStream(fileUri)
				.setType("application/zip")
				.setChooserTitle(R.string.share_backup)
				.createChooserIntent()
			notification.addAction(
				appcompatR.drawable.abc_ic_menu_share_mtrl_alpha,
				getString(R.string.share),
				PendingIntentCompat.getActivity(this@BaseBackupRestoreService, 0, shareIntent, 0, false),
			)
		}
		notificationManager.notify(notificationTag, startId, notification.build())
	}

	protected fun NotificationCompat.Builder.setBigText(title: String, text: CharSequence) = setStyle(
		NotificationCompat.BigTextStyle()
			.bigText(text)
			.setSummaryText(text)
			.setBigContentTitle(title),
	)

	companion object {

		const val CHANNEL_ID = "backup_restore"

		fun createNotificationChannel(context: Context) {
			val channel = NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_HIGH)
				.setName(context.getString(R.string.backup_restore))
				.setShowBadge(true)
				.setVibrationEnabled(false)
				.setSound(null, null)
				.setLightsEnabled(false)
				.build()
			NotificationManagerCompat.from(context).createNotificationChannel(channel)
		}
	}
}

internal fun Throwable.restoreMessage(resources: android.content.res.Resources): String = when (this) {
	is org.koitharu.kotatsu.backups.data.UnsupportedBackupVersion -> resources.getString(R.string.restore_version)
	is org.koitharu.kotatsu.core.exceptions.BadBackupFormatException,
	is java.util.zip.ZipException, is java.io.EOFException -> resources.getString(R.string.restore_invalid)
	is SecurityException, is java.io.FileNotFoundException -> resources.getString(R.string.no_access_to_file)
	is android.database.sqlite.SQLiteFullException -> resources.getString(R.string.error_no_space_left)
	else -> resources.getString(R.string.restore_storage_error)
}
