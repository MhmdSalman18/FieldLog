package com.fieldlog.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val FieldColors = lightColorScheme(
    primary = Color(0xFF175D50),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5EDE4),
    onPrimaryContainer = Color(0xFF0B4035),
    background = Color(0xFFF5F7F5),
    onBackground = Color(0xFF18251F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF18251F),
    surfaceVariant = Color(0xFFE7EDE8),
    onSurfaceVariant = Color(0xFF45554D),
    outline = Color(0xFF718078),
    outlineVariant = Color(0xFFD5DED8),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
)

object FieldStatusColors {
    val syncedBg = Color(0xFFE0F1E8)
    val syncedFg = Color(0xFF18533A)
    val pendingBg = Color(0xFFFFEBC2)
    val pendingFg = Color(0xFF714600)
    val followUpBg = Color(0xFFF7F0DE)
    val followUpFg = Color(0xFF6B4C00)
    val unsuccessfulBg = Color(0xFFFBEAEA)
    val unsuccessfulFg = Color(0xFF8C2420)
    val successfulBg = Color(0xFFE5F2EC)
    val successfulFg = Color(0xFF16523C)
}

@Composable
fun FieldLogTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = FieldColors, typography = Typography(), content = content)
}
