package com.fieldlog.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class SyncStatus { PENDING, SYNCED }

object Outcomes {
    val all = listOf("Successful", "Follow-up required", "Unsuccessful")
}

@Entity(tableName = "visits", indices = [Index("createdAt"), Index("syncStatus")])
data class VisitEntity(
    @PrimaryKey val id: String,
    val shopName: String,
    val outcome: String,
    val note: String,
    val createdAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
)

fun validateVisit(shopName: String, outcome: String): String? = when {
    shopName.isBlank() -> "Enter the shop name."
    outcome !in Outcomes.all -> "Choose an outcome."
    else -> null
}
