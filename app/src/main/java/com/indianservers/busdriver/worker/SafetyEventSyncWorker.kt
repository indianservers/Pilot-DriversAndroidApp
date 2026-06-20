package com.indianservers.busdriver.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.indianservers.busdriver.app.ServiceLocator
import com.indianservers.busdriver.data.remote.network.ApiResult

class SafetyEventSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!ServiceLocator.isInitialized()) return Result.retry()
        return when (val result = ServiceLocator.safetySyncRepository.syncPendingSafetyEvents()) {
            is ApiResult.Success -> Result.success()
            is ApiResult.Error -> if (result.code == 401) Result.failure() else Result.retry()
            ApiResult.Loading -> Result.retry()
        }
    }
}
