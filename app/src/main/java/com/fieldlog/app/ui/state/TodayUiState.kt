package com.fieldlog.app.ui.state

import com.fieldlog.app.data.VisitEntity
import com.fieldlog.app.sync.SyncUiState
import java.time.LocalDate
import java.time.ZoneId

data class DayWindow(val date: LocalDate, val start: Long, val end: Long)

fun dayWindow(date: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()) = DayWindow(
    date,
    date.atStartOfDay(zone).toInstant().toEpochMilli(),
    date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(),
)

data class TodayUiState(
    val date: LocalDate = LocalDate.now(),
    val visits: List<VisitEntity> = emptyList(),
    val pendingCount: Int = 0,
    val syncState: SyncUiState = SyncUiState.IDLE,
    val demoFailureEnabled: Boolean = false,
    val isRetrying: Boolean = false,
    val loading: Boolean = true,
    val error: String? = null,
)
