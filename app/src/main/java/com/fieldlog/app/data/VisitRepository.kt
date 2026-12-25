package com.fieldlog.app.data

import com.fieldlog.app.sync.PendingVisitStore
import java.util.UUID

class VisitRepository(private val dao: VisitDao) : PendingVisitStore {
    fun observeDay(start: Long, end: Long) = dao.observeDay(start, end)
    val pendingCount = dao.observePendingCount()

    suspend fun save(shopName: String, outcome: String, note: String): VisitEntity {
        require(validateVisit(shopName, outcome) == null) { "Invalid visit" }
        val visit = VisitEntity(
            id = UUID.randomUUID().toString(), shopName = shopName.trim(),
            outcome = outcome, note = note.trim(), createdAt = System.currentTimeMillis(),
        )
        dao.insert(visit)
        return visit
    }

    override suspend fun pending() = dao.pending()
    override suspend fun markSynced(id: String) = dao.markSynced(id)
}
