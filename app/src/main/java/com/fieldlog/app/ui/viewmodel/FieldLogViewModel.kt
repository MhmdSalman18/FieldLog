package com.fieldlog.app.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fieldlog.app.AppContainer
import com.fieldlog.app.data.Outcomes
import com.fieldlog.app.data.validateVisit
import com.fieldlog.app.sync.SyncUiState
import com.fieldlog.app.ui.state.LogVisitUiState
import com.fieldlog.app.ui.state.TodayUiState
import com.fieldlog.app.ui.state.dayWindow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class FieldLogViewModel(private val container: AppContainer, private val saved: SavedStateHandle) : ViewModel() {
    private val window = MutableStateFlow(dayWindow())
    private val syncState = container.scheduler.observeSyncState()
        .catch { emit(SyncUiState.IDLE) }

    val formOpen: StateFlow<Boolean> = saved.getStateFlow("formOpen", false)
    private val shop: StateFlow<String> = saved.getStateFlow("shop", "")
    private val outcome: StateFlow<String> = saved.getStateFlow("outcome", Outcomes.all.first())
    private val note: StateFlow<String> = saved.getStateFlow("note", "")

    private val _saving = MutableStateFlow(false)
    private val _formError = MutableStateFlow<String?>(null)
    private val _retrying = MutableStateFlow(false)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val todayState: StateFlow<TodayUiState> = window.flatMapLatest { day ->
        combine(
            container.repository.observeDay(day.start, day.end),
            container.repository.pendingCount,
            syncState,
            container.demoSettings.failureEnabled,
            _retrying,
        ) { visits, pending, currentSync, demoFailure, retrying ->
            TodayUiState(
                date = day.date,
                visits = visits,
                pendingCount = pending,
                syncState = currentSync,
                demoFailureEnabled = demoFailure,
                isRetrying = retrying,
                loading = false,
            )
        }
    }.catch {
        emit(TodayUiState(loading = false, error = "Could not load visits. Reopen the app to try again."))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayUiState())

    val logVisitState: StateFlow<LogVisitUiState> = combine(
        shop,
        outcome,
        note,
        _saving,
        _formError,
    ) { shopName, selectedOutcome, visitNote, saving, error ->
        LogVisitUiState(
            shopName = shopName,
            outcome = selectedOutcome,
            note = visitNote,
            isSaving = saving,
            errorMessage = error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LogVisitUiState())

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
                if (!value && todayState.value.pendingCount > 0) retrySync()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _message.value = "Could not change the demo setting. Try again."
            }
        }
    }
}
