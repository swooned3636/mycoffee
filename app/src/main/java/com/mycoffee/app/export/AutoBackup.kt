package com.mycoffee.app.export

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.mycoffee.app.MyCoffeeApplication
import com.mycoffee.app.data.formatDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/** Weekly backup zip in a folder picked by the user; only the last [KEEP] automatic files are kept. */
object AutoBackup {
    private const val WORK = "auto_backup"
    private const val KEY_FOLDER = "folder"
    private const val KEY_FILES = "files"
    private const val KEY_STATUS = "status"
    private const val KEEP = 5
    private const val ACCESS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

    private lateinit var prefs: SharedPreferences

    var enabled by mutableStateOf(false)
        private set

    /** Outcome of the last run, for display. */
    var status by mutableStateOf<String?>(null)
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("auto_backup", Context.MODE_PRIVATE)
        val folder = prefs.getString(KEY_FOLDER, null)
        // Android can restore these settings on a new phone, where neither the folder access nor the job exists.
        enabled = folder != null && context.contentResolver.persistedUriPermissions.any { it.uri.toString() == folder && it.isWritePermission }
        if (folder != null && !enabled) prefs.edit().clear().apply()
        status = prefs.getString(KEY_STATUS, null)
    }

    /** Backs up now, then every week. */
    fun enable(context: Context, folder: Uri) {
        context.contentResolver.takePersistableUriPermission(folder, ACCESS)
        prefs.edit().clear().putString(KEY_FOLDER, folder.toString()).apply()
        enabled = true
        status = null
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK,
            ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
            PeriodicWorkRequestBuilder<AutoBackupWorker>(7, TimeUnit.DAYS).build(),
        )
    }

    fun disable(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK)
        prefs.getString(KEY_FOLDER, null)?.let {
            runCatching { context.contentResolver.releasePersistableUriPermission(Uri.parse(it), ACCESS) }
        }
        prefs.edit().clear().apply()
        enabled = false
        status = null
    }

    fun report(text: String) {
        prefs.edit().putString(KEY_STATUS, text).apply()
        status = text
    }

    suspend fun run(context: Context) {
        val resolver = context.contentResolver
        val folder = Uri.parse(prefs.getString(KEY_FOLDER, null) ?: return)
        val parent = DocumentsContract.buildDocumentUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
        val file = DocumentsContract.createDocument(resolver, parent, "application/zip", "mycoffee-auto-${LocalDate.now()}.zip")
            ?: error("dossier inaccessible")
        try {
            resolver.openOutputStream(file)!!.use { exportBackup(context, (context as MyCoffeeApplication).db, it) }
        } catch (e: Throwable) {
            runCatching { DocumentsContract.deleteDocument(resolver, file) } // half-written zip
            throw e
        }
        // Only files created here are ever deleted; one the user already removed is ignored.
        val files = prefs.getString(KEY_FILES, null)?.lines().orEmpty() + file.toString()
        files.dropLast(KEEP).forEach { runCatching { DocumentsContract.deleteDocument(resolver, Uri.parse(it)) } }
        prefs.edit().putString(KEY_FILES, files.takeLast(KEEP).joinToString("\n")).apply()
    }
}

class AutoBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            AutoBackup.run(applicationContext)
            AutoBackup.report("Dernière sauvegarde : ${System.currentTimeMillis().formatDateTime()}")
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AutoBackup.report("Échec le ${System.currentTimeMillis().formatDateTime()} : ${e.message}")
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}
