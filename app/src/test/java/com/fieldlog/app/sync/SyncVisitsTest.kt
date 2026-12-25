package com.fieldlog.app.sync

import com.fieldlog.app.data.SyncStatus
import com.fieldlog.app.data.VisitEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class SyncVisitsTest {
    private fun visit(id: String = "stable-uuid") = VisitEntity(
        id, "Green Valley Stores", "Follow-up required", "Return on Monday", 1_700_000_000_000L,
    )

    private class MemoryStore(visits: List<VisitEntity>) : PendingVisitStore {
        val rows = visits.associateBy { it.id }.toMutableMap()
        override suspend fun pending() = rows.values.filter { it.syncStatus == SyncStatus.PENDING }
        override suspend fun markSynced(id: String) {
            rows[id] = rows.getValue(id).copy(syncStatus = SyncStatus.SYNCED)
        }
    }

    @Test fun failedSyncPreservesAllDataAndLeavesVisitPending() = runTest {
        val original = visit()
        val store = MemoryStore(listOf(original))
        val sync = SyncVisits(store, VisitSyncService { _, _ -> throw IOException("Offline") })

        assertTrue(sync.run())
        assertEquals(original, store.rows[original.id])
        assertEquals(listOf(original), store.pending())
    }

    @Test fun syncUsesVisitIdAsIdempotencyKey() = runTest {
        val first = visit("uuid-one")
        val second = visit("uuid-two")
        val store = MemoryStore(listOf(first, second))
        val seenPairs = mutableListOf<Pair<String, String>>()
        val sync = SyncVisits(store, VisitSyncService { uploaded, key ->
            seenPairs += uploaded.id to key
        })

        assertFalse(sync.run())
        assertEquals(listOf("uuid-one" to "uuid-one", "uuid-two" to "uuid-two"), seenPairs)
    }

    @Test fun retrySucceedsWithSameIdWithoutDuplicatingOrResendingSyncedVisit() = runTest {
        val original = visit()
        val store = MemoryStore(listOf(original))
        val attemptedKeys = mutableListOf<String>()
        val acceptedKeys = mutableSetOf<String>()
        var failing = true
        val sync = SyncVisits(store, VisitSyncService { _, key ->
            attemptedKeys += key
            if (failing) throw IOException("Temporary failure")
            acceptedKeys += key
        })

        assertTrue(sync.run())
        failing = false
        assertFalse(sync.run())
        assertFalse(sync.run())

        assertEquals(listOf(original.id, original.id), attemptedKeys)
        assertEquals(setOf(original.id), acceptedKeys)
        assertEquals(1, store.rows.size)
        assertEquals(original.copy(syncStatus = SyncStatus.SYNCED), store.rows[original.id])
    }

    @Test fun oneFailureDoesNotBlockOtherVisits() = runTest {
        val store = MemoryStore(listOf(visit("fails"), visit("works")))
        val sync = SyncVisits(store, VisitSyncService { _, key -> if (key == "fails") throw IOException() })
        assertTrue(sync.run())
        assertEquals(SyncStatus.PENDING, store.rows.getValue("fails").syncStatus)
        assertEquals(SyncStatus.SYNCED, store.rows.getValue("works").syncStatus)
    }

    @Test fun nextPassPicksUpVisitSavedDuringUpload() = runTest {
        val store = MemoryStore(listOf(visit("first")))
        val sync = SyncVisits(store, VisitSyncService { _, key ->
            if (key == "first") store.rows["second"] = visit("second")
        })
        assertFalse(sync.run())
        assertEquals(SyncStatus.PENDING, store.rows.getValue("second").syncStatus)
        assertFalse(sync.run()) // The scheduler queues this pass after every save.
        assertTrue(store.pending().isEmpty())
    }

    @Test fun cancellationPropagatesAndLeavesVisitPending() = runTest {
        val original = visit()
        val store = MemoryStore(listOf(original))
        val sync = SyncVisits(store, VisitSyncService { _, _ -> throw CancellationException("Stopped") })
        try {
            sync.run()
            fail("Cancellation must propagate")
        } catch (_: CancellationException) {
            assertEquals(original, store.rows[original.id])
        }
    }
}
