package com.fieldlog.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fieldlog.app.ui.FieldStatusColors

enum class SummaryCardStyle { HERO, NEUTRAL, PENDING, FAILED }

@Composable
fun SummaryCard(
    label: String,
    value: Int,
    style: SummaryCardStyle,
    modifier: Modifier = Modifier,
) {
    val (bg, fg, border) = when (style) {
        SummaryCardStyle.HERO -> Triple(MaterialTheme.colorScheme.primary, Color.White, null)
        SummaryCardStyle.PENDING -> Triple(
            FieldStatusColors.pendingBg,
            FieldStatusColors.pendingFg,
            FieldStatusColors.pendingBorder,
        )
        SummaryCardStyle.FAILED -> Triple(
            FieldStatusColors.failedBg,
            FieldStatusColors.failedFg,
            FieldStatusColors.failedBorder,
        )
        SummaryCardStyle.NEUTRAL -> Triple(
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.onSurface,
            MaterialTheme.colorScheme.outlineVariant,
        )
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
