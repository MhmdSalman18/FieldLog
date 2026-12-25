package com.fieldlog.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
        TodayTopBar(
            pendingCount = state.pendingCount,
            syncState = state.syncState,
            retrying = retrying,
            onRetry = vm::retrySync,
        )

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Today's visits",
                        style = MaterialTheme.typography.headlineLarge,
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
                        style = SummaryCardStyle.HERO,
                        modifier = Modifier.weight(1f),
                    )
                    SummaryCard(
                        label = "Pending · all dates",
                        value = state.pendingCount,
                        style = when {
                            state.pendingCount > 0 && state.syncState == SyncUiState.RETRYING -> SummaryCardStyle.FAILED
                            state.pendingCount > 0 -> SummaryCardStyle.PENDING
                            else -> SummaryCardStyle.NEUTRAL
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item {
                DemoControlCard(
                    demoFailure = demoFailure,
                    onToggle = vm::setDemoFailure,
                )
            }

            when {
                state.loading -> item {
                    Box(Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                state.error != null -> item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    ) {
                        Text(
                            state.error!!,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
                state.visits.isEmpty() -> item {
                    EmptyVisitsCard()
                }
                else -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Visit log",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                "Newest first",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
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
            shadowElevation = 6.dp,
        ) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Button(
                    onClick = vm::openForm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                        .heightIn(min = 54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Log visit", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun TodayTopBar(
    pendingCount: Int,
    syncState: SyncUiState,
    retrying: Boolean,
    onRetry: () -> Unit,
) {
    val pillStyle = when {
        pendingCount > 0 && syncState == SyncUiState.RUNNING -> TopBarSyncStyle(
            iconRes = null,
            label = "Syncing…",
            bg = MaterialTheme.colorScheme.primaryContainer,
            fg = MaterialTheme.colorScheme.onPrimaryContainer,
            border = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
            description = "Syncing $pendingCount pending visits",
        )
        pendingCount > 0 && syncState == SyncUiState.RETRYING -> TopBarSyncStyle(
            iconRes = R.drawable.ic_cloud_off,
            label = "Failed · $pendingCount",
            bg = FieldStatusColors.failedBg,
            fg = FieldStatusColors.failedFg,
            border = FieldStatusColors.failedBorder,
            description = "Last sync failed. $pendingCount pending.",
        )
        pendingCount > 0 -> TopBarSyncStyle(
            iconRes = R.drawable.ic_cloud_off,
            label = "Pending · $pendingCount",
            bg = FieldStatusColors.pendingBg,
            fg = FieldStatusColors.pendingFg,
            border = FieldStatusColors.pendingBorder,
            description = "$pendingCount visits waiting to sync.",
        )
        else -> TopBarSyncStyle(
            iconRes = R.drawable.ic_cloud_done,
            label = "Synced",
            bg = FieldStatusColors.syncedBg,
            fg = FieldStatusColors.syncedFg,
            border = FieldStatusColors.syncedBorder,
            description = "All visits synced",
        )
    }

    val isRunning = pendingCount > 0 && syncState == SyncUiState.RUNNING
    val canRetry = pendingCount > 0 && !retrying && !isRunning

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_store),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                "FieldLog",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                color = pillStyle.bg,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, pillStyle.border),
                modifier = Modifier.semantics { contentDescription = pillStyle.description },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (pillStyle.iconRes == null) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(13.dp),
                            strokeWidth = 2.dp,
                            color = pillStyle.fg,
                        )
                    } else {
                        Icon(
                            painter = painterResource(pillStyle.iconRes),
                            contentDescription = null,
                            tint = pillStyle.fg,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Text(
                        pillStyle.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = pillStyle.fg,
                    )
                }
            }

            if (pendingCount > 0) {
                FilledTonalIconButton(
                    onClick = onRetry,
                    enabled = canRetry,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                        .size(38.dp)
                        .semantics {
                            contentDescription = if (isRunning || retrying) "Retrying sync" else "Retry sync"
                        },
                ) {
                    if (retrying || isRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_sync),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            } else {
                Spacer(Modifier.width(8.dp))
            }
        }
    }
}

private data class TopBarSyncStyle(
    val iconRes: Int?,
    val label: String,
    val bg: Color,
    val fg: Color,
    val border: Color,
    val description: String,
)

private enum class SummaryCardStyle { HERO, NEUTRAL, PENDING, FAILED }

@Composable
private fun SummaryCard(
    label: String,
    value: Int,
    style: SummaryCardStyle,
    modifier: Modifier = Modifier,
) {
    val (bg, fg, border) = when (style) {
        SummaryCardStyle.HERO -> Triple(MaterialTheme.colorScheme.primary, Color.White, null)
        SummaryCardStyle.PENDING -> Triple(FieldStatusColors.pendingBg, FieldStatusColors.pendingFg, FieldStatusColors.pendingBorder)
        SummaryCardStyle.FAILED -> Triple(FieldStatusColors.failedBg, FieldStatusColors.failedFg, FieldStatusColors.failedBorder)
        SummaryCardStyle.NEUTRAL -> Triple(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.outlineVariant)
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        border = border?.let { BorderStroke(1.dp, it) },
        colors = CardDefaults.cardColors(containerColor = bg, contentColor = fg),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                value.toString(),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = fg.copy(alpha = if (style == SummaryCardStyle.HERO) 0.88f else 0.9f),
            )
        }
    }
}

@Composable
private fun DemoControlCard(
    demoFailure: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = FieldStatusColors.utilitySurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = demoFailure,
                    role = Role.Switch,
                    onValueChange = onToggle,
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "LOCAL SYNC DEMO",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    "Simulate sync failure",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    if (demoFailure) {
                        "Uploads fail safely and stay pending."
                    } else {
                        "Local fake endpoint · no network upload."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = demoFailure,
                onCheckedChange = null,
            )
        }
    }
}

@Composable
private fun EmptyVisitsCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_store),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                "Ready for your first stop?",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                "Tap Log visit below to record a shop visit. Everything is saved on this device first — even with no signal.",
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
    val outcomeStyle = outcomeVisuals(visit.outcome)
    val initial = remember(visit.shopName) {
        visit.shopName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(outcomeStyle.bg, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        initial,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = outcomeStyle.fg,
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        visit.shopName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        formattedTime,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (visit.note.isNotBlank()) {
                Text(
                    visit.note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    "No note added",
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                OutcomeBadge(visit.outcome)
                SyncStatusBadge(synced = synced)
            }
        }
    }
}

private data class OutcomeVisual(val bg: Color, val fg: Color, val dot: Color)

private fun outcomeVisuals(outcome: String): OutcomeVisual = when (outcome) {
    "Successful" -> OutcomeVisual(
        FieldStatusColors.syncedBg,
        FieldStatusColors.syncedFg,
        FieldStatusColors.syncedDot,
    )
    "Follow-up required" -> OutcomeVisual(
        FieldStatusColors.pendingBg,
        FieldStatusColors.pendingFg,
        FieldStatusColors.pendingDot,
    )
    "Unsuccessful" -> OutcomeVisual(
        FieldStatusColors.failedBg,
        FieldStatusColors.failedFg,
        FieldStatusColors.failedDot,
    )
    else -> OutcomeVisual(
        Color(0xFFE6EEED),
        Color(0xFF4D6260),
        Color(0xFF7B908D),
    )
}

@Composable
private fun OutcomeBadge(outcome: String) {
    val visuals = outcomeVisuals(outcome)
    Row(
        modifier = Modifier
            .background(visuals.bg, RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(visuals.dot),
        )
        Text(
            outcome,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = visuals.fg,
        )
    }
}

@Composable
private fun SyncStatusBadge(synced: Boolean) {
    val bg = if (synced) FieldStatusColors.syncedBg else FieldStatusColors.pendingBg
    val fg = if (synced) FieldStatusColors.syncedFg else FieldStatusColors.pendingFg
    val border = if (synced) FieldStatusColors.syncedBorder else FieldStatusColors.pendingBorder
    val label = if (synced) "Synced" else "Pending sync"
    val iconRes = if (synced) R.drawable.ic_check_circle else R.drawable.ic_clock

    Surface(
        color = bg,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, border),
        modifier = Modifier.semantics { contentDescription = "Sync status: $label" },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp),
            )
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = fg,
            )
        }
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
    val selectedVisual = outcomeVisuals(outcome)

    Column(Modifier.fillMaxSize()) {
        // Pinned top bar so back navigation is always accessible even when the keyboard is open.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = vm::closeForm,
                enabled = !saving,
            ) {
                Text("‹  Today's visits", style = MaterialTheme.typography.labelLarge)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Log a visit",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    "Record shop details now. They stay safe on this device.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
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
                        shape = RoundedCornerShape(14.dp),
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
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(selectedVisual.dot),
                                )
                            },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            Outcomes.all.forEach { option ->
                                val itemVisual = outcomeVisuals(option)
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(itemVisual.dot),
                                            )
                                            Text(
                                                option,
                                                fontWeight = if (option == outcome) FontWeight.SemiBold else FontWeight.Normal,
                                            )
                                        }
                                    },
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
                        placeholder = { Text("Stock levels, owner feedback, next visit time…") },
                        minLines = 4,
                        maxLines = 8,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !saving,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Default,
                        ),
                    )
                }
            }

            if (error != null && !shopHasError) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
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

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = FieldStatusColors.subtleInfoBg,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_clock),
                        contentDescription = null,
                        tint = FieldStatusColors.subtleInfoFg,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        "Saved to this phone first. Sync runs automatically once you have signal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FieldStatusColors.subtleInfoFg,
                    )
                }
            }
        }

        // Pinned Save CTA so it stays reachable right above the keyboard on smaller screens.
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp,
        ) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Button(
                    onClick = {
                        focus.clearFocus()
                        vm.save()
                    },
                    enabled = !saving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                        .heightIn(min = 54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    if (saving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Saving…", style = MaterialTheme.typography.titleMedium)
                    } else {
                        Text("Save visit", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}
