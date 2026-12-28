package com.example.jobradar.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jobradar.R

/** Тёмно-сливовая шапка одинакова в обеих темах, поэтому цвета вынесены отдельно. */
val HeaderBrush = Brush.linearGradient(
    listOf(Color(0xFF1C0A30), Color(0xFF46136B), Color(0xFFA01B73)),
)
val OnHeader = Color.White
val OnHeaderMuted = Color(0xFFE3CFEF)

private val LightColors = lightColorScheme(
    primary = Color(0xFFCB1568),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDCE9),
    onPrimaryContainer = Color(0xFF6B0635),
    secondaryContainer = Color(0xFFFFDCE9),
    onSecondaryContainer = Color(0xFF6B0635),
    tertiaryContainer = Color(0xFFD9F5E6),
    onTertiaryContainer = Color(0xFF0B5335),
    background = Color(0xFFF7F4F8),
    onBackground = Color(0xFF1C0F26),
    surface = Color(0xFFF7F4F8),
    onSurface = Color(0xFF1C0F26),
    surfaceVariant = Color(0xFFEEE8F1),
    onSurfaceVariant = Color(0xFF665A70),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    outline = Color(0xFF94879F),
    outlineVariant = Color(0xFFE2D9E7),
    error = Color(0xFFB3261E),
    errorContainer = Color(0xFFFFE0DB),
    onErrorContainer = Color(0xFF5C120D),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF7FB2),
    onPrimary = Color(0xFF4F0327),
    primaryContainer = Color(0xFF6E1543),
    onPrimaryContainer = Color(0xFFFFDCE9),
    secondaryContainer = Color(0xFF6E1543),
    onSecondaryContainer = Color(0xFFFFDCE9),
    tertiaryContainer = Color(0xFF124A33),
    onTertiaryContainer = Color(0xFFBDF0D5),
    background = Color(0xFF130A1C),
    onBackground = Color(0xFFF1E8F5),
    surface = Color(0xFF130A1C),
    onSurface = Color(0xFFF1E8F5),
    surfaceVariant = Color(0xFF33253F),
    onSurfaceVariant = Color(0xFFC3B5CC),
    surfaceContainer = Color(0xFF21152C),
    surfaceContainerLow = Color(0xFF21152C),
    outline = Color(0xFF8D7E98),
    outlineVariant = Color(0xFF3E2F4A),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF6B1D17),
    onErrorContainer = Color(0xFFFFDAD5),
)

private val Onest = FontFamily(
    Font(R.font.onest_regular, FontWeight.Normal),
    Font(R.font.onest_medium, FontWeight.Medium),
    Font(R.font.onest_semibold, FontWeight.SemiBold),
    Font(R.font.onest_bold, FontWeight.Bold),
)
private val Unbounded = FontFamily(Font(R.font.unbounded_semibold, FontWeight.SemiBold))

private fun onest(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Onest, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

private val AppTypography = Typography(
    // Unbounded только для крупных заголовков, весь остальной текст набран Onest.
    headlineMedium = TextStyle(
        fontFamily = Unbounded,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 29.sp,
    ),
    headlineSmall = onest(24, 30, FontWeight.Bold),
    titleLarge = onest(20, 26, FontWeight.Bold),
    titleMedium = onest(17, 23, FontWeight.SemiBold),
    titleSmall = onest(15, 20, FontWeight.SemiBold),
    bodyLarge = onest(16, 25),
    bodyMedium = onest(14, 20),
    bodySmall = onest(13, 18),
    labelLarge = onest(15, 20, FontWeight.SemiBold),
    labelMedium = onest(13, 17, FontWeight.Medium),
    labelSmall = onest(12, 16, FontWeight.Medium),
)

@Composable
fun JobRadarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        shapes = Shapes(
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(14.dp),
            large = RoundedCornerShape(22.dp),
        ),
        typography = AppTypography,
        content = content,
    )
}

// Shared palette used by the redesigned auth, profile and search screens.
val Ink = Color(0xFF20152D)
val Lemon = Color(0xFFE9F59A)
val Lavender = Color(0xFFD9C4FA)
val Rose = Color(0xFFFFB3D2)
val Sage = Color(0xFFC2E9C9)
val Panel: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceContainer
val PanelLight: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceVariant
val GlowBrush = Brush.linearGradient(listOf(Lavender, Rose, Lemon))
fun Modifier.glow(): Modifier = background(GlowBrush)
