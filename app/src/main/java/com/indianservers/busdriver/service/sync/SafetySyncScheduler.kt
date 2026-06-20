package com.indianservers.busdriver.service.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.indianservers.busdriver.utils.RetryUtils
import com.indianservers.busdriver.worker.SafetyEventSyncWorker
import java.util.concurrent.TimeUnit

class SafetySyncScheduler(context: Context) {
    private val workManager = WorkManager.getInstance(context.applicationContext)
    private val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    fun scheduleOneTimeSafetySync() {
        val request = OneTimeWorkRequestBuilder<SafetyEventSyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                RetryUtils.calculateBackoffDelayMillis(0),
                TimeUnit.MILLISECONDS
            )
            .build()
        workManager.enqueueUniqueWork(ONE_TIME_WORK_NAME, ExistingWorkPolicy.KEEP, request)
    }

    fun schedulePeriodicSafetySync() {
        val request = PeriodicWorkRequestBuilder<SafetyEventSyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                RetryUtils.calculateBackoffDelayMillis(0),
                TimeUnit.MILLISECONDS
            )
            .build()
        workManager.enqueueUniquePeriodicWork(PERIODIC_WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun cancelSafetySync() {
        workManager.cancelUniqueWork(ONE_TIME_WORK_NAME)
        workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
    }

    private companion object {
        const val ONE_TIME_WORK_NAME = "safety_event_sync_one_time"
        const val PERIODIC_WORK_NAME = "safety_event_sync_periodic"
    }
}
