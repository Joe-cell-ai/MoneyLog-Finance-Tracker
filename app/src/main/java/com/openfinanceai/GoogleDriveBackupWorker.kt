package com.openfinanceai

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Maintains one restorable MoneyLog_Backup.json file in the selected SAF folder. */
class GoogleDriveBackupWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        CreditCardBills.read(applicationContext)
        val prefs = applicationContext.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE)
        val destination = prefs.getString("automatic_backup_destination", "device") ?: "device"
        val folderKey = if (destination == "drive") "drive_backup_tree_uri" else "device_backup_tree_uri"
        val treeString = prefs.getString(folderKey, null)
            ?: return fail(prefs, if (destination == "drive") "Connect a Google Drive folder before backing up." else "Choose a device backup folder before backing up.")
        return try {
            val treeUri = Uri.parse(treeString)
            val rootId = DocumentsContract.getTreeDocumentId(treeUri)
            val rootUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootId)
            val payload = MoneyLogBackupPayload.create(applicationContext).toString(2)
            val resolver = applicationContext.contentResolver
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, rootId)
            var existingUri: Uri? = null
            resolver.query(childrenUri, arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME
            ), null, null, null)?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    if (cursor.getString(nameColumn) == BACKUP_NAME) {
                        existingUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, cursor.getString(idColumn))
                        break
                    }
                }
            }
            val fileUri = existingUri ?: DocumentsContract.createDocument(
                resolver, rootUri, "application/json", BACKUP_NAME
            ) ?: error("The selected folder could not create the backup file.")
            resolver.openOutputStream(fileUri, "wt")?.bufferedWriter()?.use { it.write(payload) }
                ?: error("Could not write the backup to the selected folder.")
            val verified = resolver.openInputStream(fileUri)?.bufferedReader()?.use { it.readText() }
                ?: error("Could not verify the saved backup.")
            org.json.JSONObject(verified).also {
                check(it.optString("format") == "open-finance-backup") { "Backup verification failed." }
            }
            // Remove legacy dated MoneyLog backups so this destination contains one backup only.
            resolver.query(childrenUri, arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME
            ), null, null, null)?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameColumn) ?: continue
                    if (name.startsWith("MoneyLog-backup-") && name.endsWith(".json")) {
                        val legacy = DocumentsContract.buildDocumentUriUsingTree(treeUri, cursor.getString(idColumn))
                        runCatching { DocumentsContract.deleteDocument(resolver, legacy) }
                    }
                }
            }
            val destinationLabel = if (destination == "drive") "Google Drive" else "device folder"
            val status = "Single backup updated in $destinationLabel: " +
                SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
            prefs.edit().putString("drive_backup_status", status).apply()
            Result.success()
        } catch (e: Exception) {
            fail(prefs, "Backup failed: " + (e.message ?: "unknown error"))
        }
    }

    private fun fail(prefs: android.content.SharedPreferences, message: String): Result {
        prefs.edit().putString("drive_backup_status", message).apply()
        return Result.retry()
    }

    companion object { const val BACKUP_NAME = "MoneyLog_Backup.json" }
}
