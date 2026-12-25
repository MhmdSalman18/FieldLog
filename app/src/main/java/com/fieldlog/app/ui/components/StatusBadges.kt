package com.fieldlog.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fieldlog.app.R
import com.fieldlog.app.ui.FieldStatusColors

data class OutcomeVisual(val bg: Color, val fg: Color, val dot: Color)

fun outcomeVisuals(outcome: String): OutcomeVisual = when (outcome) {
    "Successful" -> OutcomeVisual(
        bg = FieldStatusColors.syncedBg,
        fg = FieldStatusColors.syncedFg,
        dot = FieldStatusColors.syncedDot,
    )
    "Follow-up required" -> OutcomeVisual(
        bg = FieldStatusColors.pendingBg,
        fg = FieldStatusColors.pendingFg,
        dot = FieldStatusColors.pendingDot,
    )
    "Unsuccessful" -> OutcomeVisual(
        bg = FieldStatusColors.failedBg,
        fg = FieldStatusColors.failedFg,
        dot = FieldStatusColors.failedDot,
    )
    else -> OutcomeVisual(
        bg = Color(0xFFE6EEED),
        fg = Color(0xFF4D6260),
        dot = Color(0xFF7B908D),
    )
}

@Composable
fun OutcomeBadge(outcome: String, modifier: Modifier = Modifier) {
    val visuals = outcomeVisuals(outcome)
    Row(
        modifier = modifier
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
fun SyncStatusBadge(synced: Boolean, modifier: Modifier = Modifier) {
    val bg = if (synced) FieldStatusColors.syncedBg else FieldStatusColors.pendingBg
    val fg = if (synced) FieldStatusColors.syncedFg else FieldStatusColors.pendingFg
    val border = if (synced) FieldStatusColors.syncedBorder else FieldStatusColors.pendingBorder
    val label = if (synced) "Synced" else "Pending sync"
    val iconRes = if (synced) R.drawable.ic_check_circle else R.drawable.ic_clock

    Surface(
        color = bg,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, border),
        modifier = modifier.semantics { contentDescription = "Sync status: $label" },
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
