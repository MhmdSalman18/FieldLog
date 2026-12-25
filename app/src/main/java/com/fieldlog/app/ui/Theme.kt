package com.fieldlog.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val FieldColors = lightColorScheme(
    primary = Color(0xFF0F5C5C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7F0EC),
    onPrimaryContainer = Color(0xFF083B3B),
    secondary = Color(0xFF4A6363),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6EEEE),
    onSecondaryContainer = Color(0xFF1E3333),
    background = Color(0xFFF3F6F6),
    onBackground = Color(0xFF102120),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF102120),
    surfaceVariant = Color(0xFFE6EEED),
    onSurfaceVariant = Color(0xFF4D6260),
    outline = Color(0xFF7B908D),
    outlineVariant = Color(0xFFD6E1DF),
    error = Color(0xFFB42318),
    onError = Color.White,
    errorContainer = Color(0xFFFDECEC),
    onErrorContainer = Color(0xFF7A1414),
)

object FieldStatusColors {
    val syncedBg = Color(0xFFE1F5EC)
    val syncedFg = Color(0xFF0F5B3C)
    val syncedDot = Color(0xFF178A5B)
    val syncedBorder = Color(0xFFBCE5D3)

    val pendingBg = Color(0xFFFFF3D6)
    val pendingFg = Color(0xFF7A4D00)
    val pendingDot = Color(0xFFC47B00)
    val pendingBorder = Color(0xFFF0D79A)

    val failedBg = Color(0xFFFDECEC)
    val failedFg = Color(0xFF9B1C1C)
    val failedDot = Color(0xFFC53030)
    val failedBorder = Color(0xFFF3C6C6)

    val utilitySurface = Color(0xFFEAEEF0)
    val subtleInfoBg = Color(0xFFE6F3F1)
    val subtleInfoFg = Color(0xFF0E4F4F)
}

private val FieldTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 30.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.6.sp,
    ),
)

@Composable
fun FieldLogTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FieldColors,
        typography = FieldTypography,
        content = content,
    )
}
