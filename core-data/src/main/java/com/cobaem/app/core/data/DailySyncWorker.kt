package com.cobaem.app.core.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.cobaem.app.core.native.NativeBridge
import java.util.concurrent.TimeUnit

/**
 * Tarea secundaria diaria de muy bajo consumo para mantener la base SQLite3 offline al día.
 */
class DailySyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val dbPath = applicationContext.filesDir.absolutePath + "/cobaem_offline.db"
        if (!NativeBridge.isInitialized()) {
            NativeBridge.initDatabase(dbPath)
        }
        val repo = CobaemRepository.getInstance(applicationContext)
        if (repo.isGuestSessionActive() || !repo.hasSavedSession()) {
            return Result.success()
        }
        val syncResult = repo.syncAll(force = false)
        return if (syncResult.isSuccess) Result.success() else Result.retry()
    }
}

object DailySyncScheduler {
    private const val WORK_NAME = "cobaem_daily_offline_sync"

    fun schedule(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<DailySyncWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
