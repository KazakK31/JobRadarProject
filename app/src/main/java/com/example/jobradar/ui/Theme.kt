package com.example.jobradar.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jobradar.R

val Ink = Color(0xFF1B1B1B)
val Night = Color(0xFF1F1F1F)
val Panel = Color(0xFF151515)
val PanelLight = Color(0xFF2C2C2C)
val Sage = Color(0xFFCDDCCB)
val Lemon = Color(0xFFEEEFA4)
val Lavender = Color(0xFFD2D5EE)
val Rose = Color(0xFFEBCCE1)

/** Полоса прогресса и главные кнопки. */
val GlowBrush = Brush.horizontalGradient(listOf(Lemon, Sage, Lavender))

/**
 * Мягкое свечение: на шалфейный фон ложатся размытые пятна, жёлтое сверху справа
 * и лавандовое снизу. Рисуется по размеру элемента, поэтому подходит и шапке, и карточке.
 */
fun Modifier.glow(): Modifier = drawBehind {
    fun spot(color: Color, x: Float, y: Float, radius: Float) = drawRect(
        Brush.radialGradient(
            colors = listOf(color, color.copy(alpha = 0f)),
            center = Offset(size.width * x, size.height * y),
            radius = size.maxDimension * radius,
        ),
    )
    drawRect(Sage)
    spot(Lavender, x = 0.55f, y = 1f, radius = 0.75f)
    spot(Lemon, x = 0.95f, y = 0.05f, radius = 0.6f)
}

/** Приложение всегда тёмное: пастельное свечение видно только на тёмном фоне. */
private val AppColors = darkColorScheme(
    primary = Sage,
    onPrimary = Ink,
    primaryContainer = Lavender,
    onPrimaryContainer = Ink,
    secondaryContainer = Lavender,
    onSecondaryContainer = Ink,
    tertiaryContainer = Color(0xFF3A3D22),
    onTertiaryContainer = Lemon,
    background = Night,
    onBackground = Color(0xFFF2F2EE),
    surface = Night,
    onSurface = Color(0xFFF2F2EE),
    surfaceVariant = PanelLight,
    onSurfaceVariant = Color(0xFFB3B3AD),
    surfaceContainer = Panel,
    surfaceContainerLow = Panel,
    surfaceContainerHigh = Color(0xFF242424),
    surfaceContainerHighest = PanelLight,
    outline = Color(0xFF7D7D78),
    outlineVariant = Color(0xFF3B3B3B),
    error = Rose,
    onError = Ink,
    errorContainer = Color(0xFF45303F),
    onErrorContainer = Rose,
)

private val Onest = FontFamily(
    Font(R.font.onest_light, FontWeight.Light),
    Font(R.font.onest_regular, FontWeight.Normal),
    Font(R.font.onest_medium, FontWeight.Medium),
    Font(R.font.onest_semibold, FontWeight.SemiBold),
    Font(R.font.onest_bold, FontWeight.Bold),
)

private fun onest(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Onest, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

private val AppTypography = Typography(
    headlineLarge = onest(34, 40, FontWeight.Light),
    headlineMedium = onest(28, 34, FontWeight.Light),
    headlineSmall = onest(25, 31, FontWeight.Medium),
    titleLarge = onest(21, 27, FontWeight.Medium),
    titleMedium = onest(17, 23, FontWeight.Medium),
    titleSmall = onest(15, 20, FontWeight.Medium),
    bodyLarge = onest(16, 25),
    bodyMedium = onest(15, 21),
    bodySmall = onest(13, 18),
    labelLarge = onest(15, 20, FontWeight.Medium),
    labelMedium = onest(13, 17, FontWeight.Medium),
    labelSmall = onest(12, 16),
)

@Composable
fun JobRadarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColors,
        shapes = Shapes(
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(18.dp),
            large = RoundedCornerShape(28.dp),
        ),
        typography = AppTypography,
        content = content,
    )
}
