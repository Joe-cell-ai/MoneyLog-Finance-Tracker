package com.openfinanceai

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Overwrites the same MoneyLog_Backup.json file on every OneDrive backup. */
class OneDriveBackupWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE)
        return try {
            check(BuildConfig.MICROSOFT_CLIENT_ID.isNotBlank()) {
                "OneDrive is not configured in this build. Add the Microsoft application Client ID."
            }
            val root = MoneyLogBackupPayload.create(applicationContext)
            OneDriveGraph.uploadBackup(applicationContext, "MoneyLog_Backup.json", root.toString(2))
            val status = "Single OneDrive backup updated: " +
                SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
            prefs.edit().putString("drive_backup_status", status).apply()
            Result.success()
        } catch (error: Exception) {
            prefs.edit().putString("drive_backup_status", "OneDrive backup failed: " + (error.message ?: "unknown error")).apply()
            Result.retry()
        }
    }
}
