package com.fieldlog.app.sync

import com.fieldlog.app.data.VisitEntity
import kotlinx.coroutines.CancellationException
import java.io.IOException

// This small boundary lets the real sync algorithm run in local JVM tests.
interface PendingVisitStore {
    suspend fun pending(): List<VisitEntity>
    suspend fun markSynced(id: String)
}

fun interface VisitSyncService {
    // Return only after acknowledgement; throw IOException for retryable failure.
    suspend fun upload(visit: VisitEntity, idempotencyKey: String)
}

class SyncVisits(private val store: PendingVisitStore, private val service: VisitSyncService) {
    /** Returns true when this pass needs another attempt. Never deletes local data. */
    suspend fun run(): Boolean {
        var needsRetry = false
        for (visit in store.pending()) {
            try {
                service.upload(visit, visit.id)
                store.markSynced(visit.id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                // Continue: one failing visit must not prevent others from syncing.
                needsRetry = true
            }
        }
        return needsRetry
    }
}
