package com.emanuel5014.trainable.util.backup

import android.app.AlertDialog
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.emanuel5014.trainable.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

/**
 * Copies the stable app's data into the debug app installed next to it, for testing on real data without a manual
 * backup and import. The debug app's "Copy data from the stable app" button starts [DebugTransferExportActivity] of
 * the stable app for a result; the stable app asks for confirmation, makes a backup ZIP and hands it back as a
 * read-only content URI, and the debug app restores it like an imported backup.
 *
 * The stable app answers only the debug app of the same id (`.debug`) signed with one of [TRUSTED_CERTS_SHA256].
 */
object DebugTransfer {
    const val DEBUG_SUFFIX = ".debug"

    /** The developer's debug key (~/.android/debug.keystore) and the release key, as `apksigner` prints them. */
    private val TRUSTED_CERTS_SHA256 = listOf(
        "565de8557c611e814c62723c489a0a0f8c66e718dbdf02d53212f25d1670eded",
        "e7410df96be8deec8243dce02f58da247ca086c31a8a5254ea8b668fbc8be479"
    )

    private const val EXPORT_ACTIVITY = "com.emanuel5014.trainable.util.backup.DebugTransferExportActivity"

    fun isDebugApp(context: Context): Boolean = context.packageName.endsWith(DEBUG_SUFFIX)

    /** The explicit request the debug app sends to the stable app. */
    fun requestIntent(context: Context): Intent =
        Intent().setComponent(ComponentName(context.packageName.removeSuffix(DEBUG_SUFFIX), EXPORT_ACTIVITY))

    /** Whether the stable app is installed and new enough to answer [requestIntent]. */
    fun isStableReady(context: Context): Boolean =
        context.packageManager.resolveActivity(requestIntent(context), 0) != null

    /** Only this app's own `.debug` twin, signed with a trusted key, may receive the data. */
    fun isTrustedCaller(context: Context, caller: String?): Boolean {
        if (isDebugApp(context) || caller != context.packageName + DEBUG_SUFFIX) return false
        val pm = context.packageManager
        return TRUSTED_CERTS_SHA256.any { hex ->
            runCatching { pm.hasSigningCertificate(caller, hex.hexToBytes(), PackageManager.CERT_INPUT_SHA256) }
                .getOrDefault(false)
        }
    }

    private fun String.hexToBytes(): ByteArray = chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}

/** The stable app's side of [DebugTransfer]: confirm, make the backup, return it to the debug app. */
@AndroidEntryPoint
class DebugTransferExportActivity : ComponentActivity() {

    @Inject lateinit var backupManager: BackupManager

    /** The dialog on screen, dismissed with the activity so a recreation (the app applies its language) leaks nothing. */
    private var dialog: AlertDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!DebugTransfer.isTrustedCaller(this, callingPackage)) {
            setResult(RESULT_CANCELED)
            finish()
            return
        }
        // Asked again after a recreation: the first instance's dialog went away with it
        askToConfirm()
    }

    override fun onDestroy() {
        dialog?.dismiss()
        dialog = null
        super.onDestroy()
    }

    private fun askToConfirm() {
        var includeImages = false
        dialog = AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(R.string.debug_transfer_title)
            .setMultiChoiceItems(arrayOf(getString(R.string.debug_transfer_include_images)), booleanArrayOf(false)) { _, _, checked ->
                includeImages = checked
            }
            .setPositiveButton(R.string.debug_transfer_copy) { _, _ -> export(includeImages) }
            .setNegativeButton(R.string.cancel) { _, _ -> cancel() }
            .setOnCancelListener { cancel() }
            .show()
    }

    private fun export(includeImages: Boolean) {
        dialog = AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setMessage(R.string.debug_transfer_preparing)
            .setCancelable(false)
            .show()
        lifecycleScope.launch {
            val zip: File? = backupManager.exportDatabaseToTempFile(FILE_NAME, includeImages)
            dialog?.dismiss()
            if (zip == null) {
                Toast.makeText(this@DebugTransferExportActivity, R.string.debug_transfer_failed, Toast.LENGTH_LONG).show()
                cancel()
                return@launch
            }
            val uri = FileProvider.getUriForFile(this@DebugTransferExportActivity, "$packageName.fileprovider", zip)
            setResult(RESULT_OK, Intent().setDataAndType(uri, "application/zip").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
            finish()
        }
    }

    private fun cancel() {
        setResult(RESULT_CANCELED)
        finish()
    }

    private companion object {
        const val FILE_NAME = "Trainable_DebugTransfer.zip"
    }
}
