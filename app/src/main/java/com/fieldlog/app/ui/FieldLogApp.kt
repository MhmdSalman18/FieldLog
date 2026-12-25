package com.fieldlog.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fieldlog.app.ui.screens.LogVisitScreen
import com.fieldlog.app.ui.screens.TodayScreen
import com.fieldlog.app.ui.viewmodel.FieldLogViewModel

@Composable
fun FieldLogApp(vm: FieldLogViewModel) {
    val formOpen by vm.formOpen.collectAsStateWithLifecycle()
    val logVisitState by vm.logVisitState.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshDate() }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    BackHandler(enabled = formOpen) { if (!logVisitState.isSaving) vm.closeForm() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
        ) {
            if (formOpen) {
                LogVisitScreen(
                    state = logVisitState,
                    onBack = vm::closeForm,
                    onShopChange = vm::setShop,
                    onOutcomeChange = vm::setOutcome,
                    onNoteChange = vm::setNote,
                    onSave = vm::save,
                )
            } else {
                val todayState by vm.todayState.collectAsStateWithLifecycle()
                TodayScreen(
                    state = todayState,
                    onRetrySync = vm::retrySync,
                    onToggleDemoFailure = vm::setDemoFailure,
                    onLogVisit = vm::openForm,
                )
            }
        }
    }
}
