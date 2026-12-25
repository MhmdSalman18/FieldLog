package com.fieldlog.app.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

enum class SyncUiState { IDLE, WAITING, RUNNING, RETRYING }

class SyncScheduler(context: Context) {
    private val workManager = WorkManager.getInstance(context)

    fun observeSyncState(): Flow<SyncUiState> =
        workManager.getWorkInfosForUniqueWorkFlow(WORK_NAME)
            .map { infos ->
                when {
                    infos.any { it.state == WorkInfo.State.RUNNING } -> SyncUiState.RUNNING
                    infos.any { it.state == WorkInfo.State.ENQUEUED && it.runAttemptCount > 0 } -> SyncUiState.RETRYING
                    infos.any { it.state == WorkInfo.State.ENQUEUED || it.state == WorkInfo.State.BLOCKED } -> SyncUiState.WAITING
                    else -> SyncUiState.IDLE
                }
            }
            .distinctUntilChanged()

    /**
     * Used after a local save or on app launch.
     * APPEND_OR_REPLACE guarantees a visit saved during an in-flight worker's snapshot
     * gets a follow-up pass, and recovers cleanly if a prior chain failed or was cancelled.
     */
    suspend fun request() = withContext(Dispatchers.IO) {
        enqueue(ExistingWorkPolicy.APPEND_OR_REPLACE)
    }

    /**
     * Used for explicit user retries and when disabling failure simulation.
     * If no worker is currently running, REPLACE clears any sleeping backoff delay so retry
     * starts right away (when connected) without stacking duplicate queued requests.
     * If a worker is already running, APPEND_OR_REPLACE avoids interrupting it mid-upload.
     */
    suspend fun retryNow() = withContext(Dispatchers.IO) {
        val isRunning = workManager.getWorkInfosForUniqueWork(WORK_NAME).get()
            .any { it.state == WorkInfo.State.RUNNING }
        val policy = if (isRunning) ExistingWorkPolicy.APPEND_OR_REPLACE else ExistingWorkPolicy.REPLACE
        enqueue(policy)
    }

    private fun enqueue(policy: ExistingWorkPolicy) {
        val work = OneTimeWorkRequestBuilder<VisitSyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            // Android caps exponential backoff at WorkRequest.MAX_BACKOFF_MILLIS (5 hours).
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
            .build()
        workManager.enqueueUniqueWork(WORK_NAME, policy, work).result.get()
    }

    companion object { const val WORK_NAME = "fieldlog-sync" }
}
