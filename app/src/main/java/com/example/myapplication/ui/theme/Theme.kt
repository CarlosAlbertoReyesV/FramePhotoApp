package com.example.myapplication.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val AuraDarkColorScheme = darkColorScheme(
    primary = Color(0xFFE8B86D),
    onPrimary = Color(0xFF231704),
    primaryContainer = Color(0xFF4A3514),
    onPrimaryContainer = Color(0xFFFFDEA8),
    secondary = Color(0xFF8ECAE6),
    onSecondary = Color(0xFF062533),
    secondaryContainer = Color(0xFF193C4D),
    onSecondaryContainer = Color(0xFFC7EAFA),
    tertiary = Color(0xFFE07A5F),
    onTertiary = Color(0xFF361006),
    background = Color(0xFF0B0D12),
    onBackground = Color(0xFFF3F1EC),
    surface = Color(0xFF12161F),
    onSurface = Color(0xFFF3F1EC),
    surfaceVariant = Color(0xFF1D2331),
    onSurfaceVariant = Color(0xFFB4BCCF),
    outline = Color(0xFF394154),
)

private val AuraTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 34.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.5).sp,
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium,
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
    ),
)

@Composable
fun AuraFrameTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = AuraDarkColorScheme,
        typography = AuraTypography,
        content = content,
    )
}
