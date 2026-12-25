package com.fieldlog.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fieldlog.app.R
import com.fieldlog.app.sync.SyncUiState
import com.fieldlog.app.ui.components.BottomActionBar
import com.fieldlog.app.ui.components.DemoControlCard
import com.fieldlog.app.ui.components.EmptyVisitsCard
import com.fieldlog.app.ui.components.SummaryCard
import com.fieldlog.app.ui.components.SummaryCardStyle
import com.fieldlog.app.ui.components.TodayTopBar
import com.fieldlog.app.ui.components.VisitCard
import com.fieldlog.app.ui.state.TodayUiState
import java.time.format.DateTimeFormatter

private val headerDateFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")

@Composable
fun TodayScreen(
    state: TodayUiState,
    onRetrySync: () -> Unit,
    onToggleDemoFailure: (Boolean) -> Unit,
    onLogVisit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        TodayTopBar(
            pendingCount = state.pendingCount,
            syncState = state.syncState,
            retrying = state.isRetrying,
            onRetry = onRetrySync,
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
                    demoFailure = state.demoFailureEnabled,
                    onToggle = onToggleDemoFailure,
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
                            state.error,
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

        BottomActionBar(
            label = "Log visit",
            leadingIconRes = R.drawable.ic_add,
            onClick = onLogVisit,
        )
    }
}
