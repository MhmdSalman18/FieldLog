package com.fieldlog.app.sync

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.fieldlog.app.FieldLogApplication
import kotlinx.coroutines.CancellationException

class VisitSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as FieldLogApplication).container
        return try {
            if (container.syncVisits.run()) Result.retry() else Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            // A database/temporary runtime failure must also preserve pending rows.
            Log.e("FieldLog", "Sync pass could not complete", error)
            Result.retry()
        }
    }
}
