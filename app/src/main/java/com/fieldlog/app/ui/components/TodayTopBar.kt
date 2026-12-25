package com.fieldlog.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fieldlog.app.R
import com.fieldlog.app.sync.SyncUiState
import com.fieldlog.app.ui.FieldStatusColors

private data class TopBarSyncStyle(
    val iconRes: Int?,
    val label: String,
    val bg: Color,
    val fg: Color,
    val border: Color,
    val description: String,
)

@Composable
fun TodayTopBar(
    pendingCount: Int,
    syncState: SyncUiState,
    retrying: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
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
        modifier = modifier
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
