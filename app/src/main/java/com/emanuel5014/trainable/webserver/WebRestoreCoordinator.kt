package com.emanuel5014.trainable.webserver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.app.NotificationCompat
import com.emanuel5014.trainable.MainActivity
import com.emanuel5014.trainable.R
import com.emanuel5014.trainable.util.AppLocaleManager
import com.emanuel5014.trainable.util.backup.AndroidBackupArchiver
import com.emanuel5014.trainable.util.backup.BackupFormat
import com.emanuel5014.trainable.util.backup.BackupManager
import com.emanuel5014.trainable.util.backup.SafBackupFolder
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipFile
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.system.exitProcess
import kotlin.time.Clock

/** A backup a browser sent, waiting for the yes on the phone. */
data class WebRestoreRequest(
    val browserName: String,
    val sizeBytes: Long,
    /** When the backup's database was written (the ZIP entry's time), null when the ZIP does not say. */
    val backupTime: Long?,
    val receivedAt: Long,
    val withPhotos: Boolean
)

/**
 * A restore asked from the web dashboard. The browser only uploads: nothing is replaced until the phone says yes,
 * in the app (a dialog over any screen) reached from a notification when the app is closed. Before restoring, a full
 * copy of the current data goes to the automatic backups' folder (or to Download/Trainable without one); then the
 * backup is applied as Settings › Import database does and the app starts again, with the web server back on so the
 * browser hears how it went.
 */
@Singleton
class WebRestoreCoordinator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val archiver: AndroidBackupArchiver,
    private val backupFolder: SafBackupFolder,
    private val backupManager: BackupManager,
    private val serverManager: WebServerManager,
    private val locale: AppLocaleManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs = context.getSharedPreferences("web_dashboard", Context.MODE_PRIVATE)
    private val pendingFile get() = File(context.cacheDir, "web_restore.zip")

    private val _request = MutableStateFlow<WebRestoreRequest?>(null)

    /** What the app's dialog asks about; null when nothing waits. */
    val request: StateFlow<WebRestoreRequest?> = _request.asStateFlow()

    private val _status = MutableStateFlow(WebRestoreStatus("none"))
    val status: StateFlow<WebRestoreStatus> = _status.asStateFlow()

    private val _working = MutableStateFlow(false)

    /** The yes was given: the copy and the restore are running. */
    val working: StateFlow<Boolean> = _working.asStateFlow()

    private val now get() = Clock.System.now().toEpochMilliseconds()

    /** Takes [file] (a Trainable backup or not) as the one waiting; an earlier one is dropped. */
    suspend fun request(browser: WebBrowser, file: File): WebRestoreStatus = withContext(Dispatchers.IO) {
        val (backupTime, photos) = inspect(file) ?: throw IllegalArgumentException("Not a Trainable backup")
        if (_working.value) {
            file.delete()
            return@withContext _status.value
        }
        pendingFile.delete()
        if (!file.renameTo(pendingFile)) {
            file.copyTo(pendingFile, overwrite = true)
            file.delete()
        }
        _request.value = WebRestoreRequest(browser.name, pendingFile.length(), backupTime, now, photos)
        _status.value = WebRestoreStatus("waiting", now)
        notifyPhone(browser.name)
        _status.value
    }

    /** The database's time and whether there are photos, or null when [file] is no backup of the app. */
    private fun inspect(file: File): Pair<Long?, Boolean>? = runCatching {
        ZipFile(file).use { zip ->
            val db = zip.getEntry(BackupFormat.DATABASE) ?: return null
            val photos = zip.entries().asSequence().any { it.name.startsWith(BackupFormat.PHYSICAL_CHECKS) && !it.isDirectory }
            db.time.takeIf { it > 0 } to photos
        }
    }.getOrNull()

    fun cancelFromBrowser() {
        if (_working.value || _request.value == null) return
        drop()
        _status.value = WebRestoreStatus("none")
    }

    /** The phone said no. */
    fun decline() {
        if (_working.value) return
        drop()
        _status.value = WebRestoreStatus("declined", now)
    }

    private fun drop() {
        _request.value = null
        pendingFile.delete()
        notifications().cancel(NOTIFICATION_ID)
    }

    /** The phone said yes: copy of the current data, restore, start again. */
    fun confirm() {
        if (_request.value == null || _working.value) return
        _working.value = true
        _status.value = WebRestoreStatus("restoring", now)
        notifications().cancel(NOTIFICATION_ID)
        scope.launch {
            val copy = runCatching { safetyCopy() }.onFailure { Log.e(TAG, "Copy before restore failed", it) }.getOrNull()
            if (copy == null) return@launch fail("copy")
            val serverWasOn = serverManager.isRunning()
            // What the browser hears once the app is back: kept across the restart (this file is not in backups)
            prefs.edit()
                .putLong(KEY_DONE_AT, now)
                .putString(KEY_COPY, copy.first)
                .putString(KEY_PLACE, copy.second)
                .putBoolean(KEY_RESTART_SERVER, serverWasOn)
                .commit()
            val restored = runCatching { archiver.applyZip(pendingFile.path) }.getOrDefault(false)
            pendingFile.delete()
            if (!restored) {
                prefs.edit().remove(KEY_DONE_AT).putBoolean(KEY_FAILED, true).commit()
            }
            // As Settings › Import database: the app starts again on the data it now has
            withContext(Dispatchers.Main) {
                val intent = Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                context.startActivity(intent)
                exitProcess(0)
            }
        }
    }

    private fun fail(reason: String) {
        _working.value = false
        _request.value = null
        pendingFile.delete()
        _status.value = WebRestoreStatus("failed", now, safetyPlace = reason)
    }

    /** A full backup of the data as it is now (photos included); its name and where it went. Null on failure. */
    private suspend fun safetyCopy(): Pair<String, String>? {
        val stamp = java.text.SimpleDateFormat("yyyy-MM-dd_HHmmss", java.util.Locale.ROOT).format(java.util.Date())
        // Not the automatic backups' prefix: their clean-up never removes it
        val name = "Trainable_BeforeWebRestore_$stamp.zip"
        if (backupFolder.isAvailable() && backupFolder.exportTo(name, includeImages = true)) return name to "folder"
        val temp = backupManager.exportDatabaseToTempFile(name, includeImages = true) ?: return null
        try {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, "application/zip")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Trainable")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { out -> temp.inputStream().use { it.copyTo(out) } } ?: return null
            resolver.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
            return name to "downloads"
        } finally {
            temp.delete()
        }
    }

    /** At start: a restore asked from the web just ran, so the browser hears how it went and the server comes back. */
    fun resumeAfterRestart() {
        val doneAt = prefs.getLong(KEY_DONE_AT, 0L)
        val failed = prefs.getBoolean(KEY_FAILED, false)
        if (doneAt == 0L && !failed) return
        val restartServer = prefs.getBoolean(KEY_RESTART_SERVER, false)
        _status.value = if (failed) WebRestoreStatus("failed", now, safetyPlace = "restore")
        else WebRestoreStatus("done", doneAt, prefs.getString(KEY_COPY, null), prefs.getString(KEY_PLACE, null))
        prefs.edit().remove(KEY_DONE_AT).remove(KEY_FAILED).remove(KEY_COPY).remove(KEY_PLACE).remove(KEY_RESTART_SERVER).apply()
        if (restartServer) runCatching { serverManager.startServer() }.onFailure { Log.e(TAG, "Server restart failed", it) }
    }

    private fun notifications() = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun notifyPhone(browserName: String) {
        val localized = locale.localizedContext()
        val manager = notifications()
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, localized.getString(R.string.web_restore_channel), NotificationManager.IMPORTANCE_HIGH)
        )
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_app_logo)
            .setContentTitle(localized.getString(R.string.web_restore_notification_title))
            .setContentText(localized.getString(R.string.web_restore_notification_text, browserName))
            .setStyle(NotificationCompat.BigTextStyle().bigText(localized.getString(R.string.web_restore_notification_text, browserName)))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .build()
        runCatching { manager.notify(NOTIFICATION_ID, notification) }.onFailure { Log.w(TAG, "No notification", it) }
    }

    private companion object {
        const val TAG = "WebRestore"
        const val CHANNEL_ID = "trainable_web_restore"
        const val NOTIFICATION_ID = 1004
        const val KEY_DONE_AT = "restore_done_at"
        const val KEY_FAILED = "restore_failed"
        const val KEY_COPY = "restore_copy"
        const val KEY_PLACE = "restore_copy_place"
        const val KEY_RESTART_SERVER = "restore_restart_server"
    }
}
