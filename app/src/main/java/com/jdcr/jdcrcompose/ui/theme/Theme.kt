package com.jdcr.jdcrcompose.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val day = lightColorScheme(
    primary = Color(0xFF006F70), onPrimary = Color.White,
    primaryContainer = Color(0xFFD5F4EE), onPrimaryContainer = Color(0xFF004948),
    background = Color(0xFFF3F6F9), surface = Color.White,
    onSurface = Color(0xFF172735), onBackground = Color(0xFF172735),
    surfaceVariant = Color(0xFFEAF0F4), onSurfaceVariant = Color(0xFF526675),
    outlineVariant = Color(0xFFDAE5EC), error = Color(0xFFB42334),
)
private val night = darkColorScheme(
    primary = Color(0xFF80D9BD), onPrimary = Color(0xFF00382E),
    primaryContainer = Color(0xFF164741), onPrimaryContainer = Color(0xFFCCFAEB),
    background = Color(0xFF0D161E), surface = Color(0xFF17242F),
    onSurface = Color(0xFFE7F0EC), onBackground = Color(0xFFE7F0EC),
    surfaceVariant = Color(0xFF20303E), onSurfaceVariant = Color(0xFFACC0CF),
    outlineVariant = Color(0xFF354652),
)

private fun type(size: Int, line: Int, weight: Int = 400) =
    TextStyle(fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight(weight))

private val storeType = Typography(
    headlineMedium = type(26, 34, 650), titleLarge = type(18, 26, 600),
    titleMedium = type(17, 24, 600), titleSmall = type(15, 22, 550),
    bodyLarge = type(16, 24), bodyMedium = type(14, 21), bodySmall = type(13, 19),
    labelLarge = type(15, 22, 600), labelMedium = type(13, 19, 550), labelSmall = type(12, 18, 500),
)

@Composable
internal fun JdcrComposeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) night else day, typography = storeType, content = content)
}
