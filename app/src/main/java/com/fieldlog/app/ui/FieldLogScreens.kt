package com.fieldlog.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fieldlog.app.R
import com.fieldlog.app.data.Outcomes
import com.fieldlog.app.data.SyncStatus
import com.fieldlog.app.data.VisitEntity
import com.fieldlog.app.sync.SyncUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val headerDateFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")
private val visitTimeFormatter = DateTimeFormatter.ofPattern("h:mm a")

@Composable
fun FieldLogApp(vm: FieldLogViewModel) {
    val formOpen by vm.formOpen.collectAsStateWithLifecycle()
    val saving by vm.saving.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshDate() }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    BackHandler(enabled = formOpen) { if (!saving) vm.closeForm() }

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
            if (formOpen) LogVisitScreen(vm) else TodayScreen(vm)
        }
    }
}

@Composable
private fun TodayScreen(vm: FieldLogViewModel) {
    val state by vm.dashboard.collectAsStateWithLifecycle()
    val demoFailure by vm.demoFailure.collectAsStateWithLifecycle()
    val retrying by vm.retrying.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "FIELDLOG",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Today's visits",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        state.date.format(headerDateFormatter),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SummaryCard(
                        label = "Visits today",
                        value = state.visits.size,
                        highlighted = true,
                        modifier = Modifier.weight(1f),
                    )
                    SummaryCard(
                        label = "Pending · all dates",
                        value = state.pendingCount,
                        highlighted = false,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (state.pendingCount > 0) {
                item {
                    PendingSyncBanner(
                        syncState = state.syncState,
                        pendingCount = state.pendingCount,
                        retrying = retrying,
                        onRetry = vm::retrySync,
                    )
                }
            } else if (!state.loading && state.visits.isNotEmpty()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(vertical = 2.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check_circle),
                            contentDescription = null,
                            tint = FieldStatusColors.syncedFg,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            "All visits synced. Safe on this device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FieldStatusColors.syncedFg,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            item {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Text(
                            "LOCAL SYNC DEMO",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .toggleable(
                                    value = demoFailure,
                                    role = Role.Switch,
                                    onValueChange = vm::setDemoFailure,
                                )
                                .padding(vertical = 6.dp),
                        ) {
                            Text(
                                "Simulate sync failure",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Switch(
                                checked = demoFailure,
                                onCheckedChange = null,
                            )
                        }
                        Text(
                            if (demoFailure) {
                                "Uploads will fail safely and stay pending. Turn off to recover."
                            } else {
                                "Uses a local fake sync service. No data leaves this device."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            when {
                state.loading -> item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                state.error != null -> item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    ) {
                        Text(
                            state.error!!,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
                state.visits.isEmpty() -> item {
                    EmptyVisitsCard()
                }
                else -> {
                    item {
                        Text(
                            "Newest first",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    items(state.visits, key = { it.id }) { visit ->
                        VisitCard(visit)
                    }
                }
            }

            item { Spacer(Modifier.height(4.dp)) }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 4.dp,
        ) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Button(
                    onClick = vm::openForm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Log visit", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(
    label: String,
    value: Int,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    val bg = when {
        highlighted -> MaterialTheme.colorScheme.primaryContainer
        value > 0 -> FieldStatusColors.pendingBg
        else -> MaterialTheme.colorScheme.surface
    }
    val fg = when {
        highlighted -> MaterialTheme.colorScheme.onPrimaryContainer
        value > 0 -> FieldStatusColors.pendingFg
        else -> MaterialTheme.colorScheme.onSurface
    }
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        border = if (!highlighted && value == 0) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
        colors = CardDefaults.cardColors(containerColor = bg, contentColor = fg),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value.toString(), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun PendingSyncBanner(
    syncState: SyncUiState,
    pendingCount: Int,
    retrying: Boolean,
    onRetry: () -> Unit,
) {
    val isRunning = syncState == SyncUiState.RUNNING
    val statusText = when (syncState) {
        SyncUiState.RUNNING -> "Syncing pending visits…"
        SyncUiState.RETRYING -> "Last sync attempt failed. Will retry automatically."
        SyncUiState.WAITING -> "Waiting for connection to sync."
        SyncUiState.IDLE -> if (pendingCount == 1) "1 visit waiting to sync." else "$pendingCount visits waiting to sync."
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = FieldStatusColors.pendingBg),
        border = BorderStroke(1.dp, FieldStatusColors.pendingFg.copy(alpha = 0.2f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = FieldStatusColors.pendingFg,
                )
                Text(
                    "Saved safely on your device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FieldStatusColors.pendingFg.copy(alpha = 0.85f),
                )
            }
            OutlinedButton(
                onClick = onRetry,
                enabled = !retrying && !isRunning,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, FieldStatusColors.pendingFg),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = FieldStatusColors.pendingFg),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                if (retrying || isRunning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = FieldStatusColors.pendingFg,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isRunning) "Syncing" else "Retrying", style = MaterialTheme.typography.labelLarge)
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_sync),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Retry sync", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun EmptyVisitsCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_store),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.height(2.dp))
            Text("Ready for your first stop?", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Text(
                "Tap Log visit below to record a shop stop. Everything is saved on this device first, even without a signal.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun VisitCard(visit: VisitEntity) {
    val formattedTime = remember(visit.createdAt) {
        Instant.ofEpochMilli(visit.createdAt)
            .atZone(ZoneId.systemDefault())
            .format(visitTimeFormatter)
    }
    val synced = visit.syncStatus == SyncStatus.SYNCED

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    visit.shopName,
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    formattedTime,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            OutcomeBadge(visit.outcome)

            Text(
                visit.note.ifBlank { "No note added" },
                style = MaterialTheme.typography.bodyMedium,
                color = if (visit.note.isBlank()) {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                SyncStatusBadge(synced = synced)
            }
        }
    }
}

@Composable
private fun OutcomeBadge(outcome: String) {
    val (bg, fg) = when (outcome) {
        "Successful" -> FieldStatusColors.successfulBg to FieldStatusColors.successfulFg
        "Follow-up required" -> FieldStatusColors.followUpBg to FieldStatusColors.followUpFg
        "Unsuccessful" -> FieldStatusColors.unsuccessfulBg to FieldStatusColors.unsuccessfulFg
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(
        outcome,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Medium,
        color = fg,
        modifier = Modifier
            .background(bg, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun SyncStatusBadge(synced: Boolean) {
    val bg = if (synced) FieldStatusColors.syncedBg else FieldStatusColors.pendingBg
    val fg = if (synced) FieldStatusColors.syncedFg else FieldStatusColors.pendingFg
    val label = if (synced) "Synced" else "Pending sync"
    val iconRes = if (synced) R.drawable.ic_check_circle else R.drawable.ic_clock

    Row(
        modifier = Modifier
            .background(bg, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .semantics { contentDescription = "Sync status: $label" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(14.dp),
        )
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = fg)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LogVisitScreen(vm: FieldLogViewModel) {
    val shop by vm.shop.collectAsStateWithLifecycle()
    val outcome by vm.outcome.collectAsStateWithLifecycle()
    val note by vm.note.collectAsStateWithLifecycle()
    val saving by vm.saving.collectAsStateWithLifecycle()
    val error by vm.formError.collectAsStateWithLifecycle()
    var expanded by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val shopHasError = error != null && shop.isBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        TextButton(
            onClick = vm::closeForm,
            enabled = !saving,
            contentPadding = PaddingValues(0.dp),
        ) {
            Text("‹  Today's visits", style = MaterialTheme.typography.labelLarge)
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "Log a visit",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                "Capture the details while they're fresh.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        OutlinedTextField(
            value = shop,
            onValueChange = vm::setShop,
            label = { Text("Shop name *") },
            placeholder = { Text("e.g. Green Valley Stores") },
            supportingText = if (shopHasError) {
                { Text(error ?: "Enter the shop name.") }
            } else {
                { Text("Required") }
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !saving,
            isError = shopHasError,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            ),
            keyboardActions = KeyboardActions(
                onNext = { focus.moveFocus(FocusDirection.Down) },
            ),
        )

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { if (!saving) expanded = it },
        ) {
            OutlinedTextField(
                value = outcome,
                onValueChange = {},
                readOnly = true,
                enabled = !saving,
                label = { Text("Outcome") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                Outcomes.all.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            vm.setOutcome(option)
                            expanded = false
                        },
                    )
                }
            }
        }

        OutlinedTextField(
            value = note,
            onValueChange = vm::setNote,
            label = { Text("Note (optional)") },
            placeholder = { Text("What should you remember about this visit?") },
            minLines = 4,
            maxLines = 8,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
            enabled = !saving,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Default,
            ),
        )

        if (error != null && !shopHasError) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            ) {
                Text(
                    error!!,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_clock),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                "Saved to this phone first. Sync runs automatically when connected.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Button(
            onClick = {
                focus.clearFocus()
                vm.save()
            },
            enabled = !saving,
            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            shape = RoundedCornerShape(14.dp),
        ) {
            if (saving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(Modifier.width(10.dp))
                Text("Saving…", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            } else {
                Text("Save visit", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
