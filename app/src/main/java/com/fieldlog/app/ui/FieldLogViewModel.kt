package com.fieldlog.app.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fieldlog.app.AppContainer
import com.fieldlog.app.data.Outcomes
import com.fieldlog.app.data.VisitEntity
import com.fieldlog.app.data.validateVisit
import com.fieldlog.app.sync.SyncUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

data class DayWindow(val date: LocalDate, val start: Long, val end: Long)

fun dayWindow(date: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()) = DayWindow(
    date,
    date.atStartOfDay(zone).toInstant().toEpochMilli(),
    date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(),
)

data class DashboardState(
    val date: LocalDate = LocalDate.now(),
    val visits: List<VisitEntity> = emptyList(),
    val pendingCount: Int = 0,
    val syncState: SyncUiState = SyncUiState.IDLE,
    val loading: Boolean = true,
    val error: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class FieldLogViewModel(private val container: AppContainer, private val saved: SavedStateHandle) : ViewModel() {
    private val window = MutableStateFlow(dayWindow())
    private val syncState = container.scheduler.observeSyncState()
        .catch { emit(SyncUiState.IDLE) }

    val dashboard: StateFlow<DashboardState> = window.flatMapLatest { day ->
        combine(
            container.repository.observeDay(day.start, day.end),
            container.repository.pendingCount,
            syncState,
        ) { visits, pending, currentSync ->
            DashboardState(day.date, visits, pending, currentSync, loading = false)
        }
    }.catch { emit(DashboardState(loading = false, error = "Could not load visits. Reopen the app to try again.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardState())

    val formOpen: StateFlow<Boolean> = saved.getStateFlow("formOpen", false)
    val shop: StateFlow<String> = saved.getStateFlow("shop", "")
    val outcome: StateFlow<String> = saved.getStateFlow("outcome", Outcomes.all.first())
    val note: StateFlow<String> = saved.getStateFlow("note", "")

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    private val _formError = MutableStateFlow<String?>(null)
    val formError: StateFlow<String?> = _formError.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _retrying = MutableStateFlow(false)
    val retrying: StateFlow<Boolean> = _retrying.asStateFlow()

    val demoFailure: StateFlow<Boolean> = container.demoSettings.failureEnabled

    init {
        viewModelScope.launch {
            while (true) {
                refreshDate()
                delay(30_000)
            }
        }
    }

    fun refreshDate() { window.value = dayWindow() }
    fun consumeMessage() { _message.value = null }
    fun openForm() { _formError.value = null; saved["formOpen"] = true }
    fun closeForm() { if (!_saving.value) saved["formOpen"] = false }
    fun setShop(value: String) { saved["shop"] = value; _formError.value = null }
    fun setOutcome(value: String) { saved["outcome"] = value }
    fun setNote(value: String) { saved["note"] = value }

    fun save() {
        if (_saving.value || !formOpen.value) return
        val error = validateVisit(shop.value, outcome.value)
        if (error != null) { _formError.value = error; return }
        _saving.value = true // Set before launching: repeated taps cannot start another save.
        viewModelScope.launch {
            try {
                container.repository.save(shop.value, outcome.value, note.value)
                saved["shop"] = ""
                saved["note"] = ""
                saved["outcome"] = Outcomes.all.first()
                saved["formOpen"] = false
                _message.value = "Visit saved on this device."
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _formError.value = "Could not save the visit. Your entries are still here. Please try again."
                return@launch
            } finally {
                _saving.value = false
            }
            // Local success and navigation never wait for upload; only enqueue durable work.
            try {
                container.scheduler.request()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _message.value = "Visit saved locally. Use Retry sync to schedule upload."
            }
        }
    }

    fun retrySync() {
        if (_retrying.value) return
        _retrying.value = true
        viewModelScope.launch {
            try {
                container.scheduler.retryNow()
                _message.value = "Sync requested. It runs as soon as a connection is available."
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _message.value = "Could not schedule sync. Your visits are safe on this device."
            } finally {
                _retrying.value = false
            }
        }
    }

    fun setDemoFailure(value: Boolean) {
        viewModelScope.launch {
            try {
                container.demoSettings.setFailure(value)
                if (!value && dashboard.value.pendingCount > 0) retrySync()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _message.value = "Could not change the demo setting. Try again."
            }
        }
    }
}
