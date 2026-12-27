package com.example.jobradar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.jobradar.model.Vacancy

private val LOGO_COLORS = listOf(
    Color(0xFF7A2BB5),
    Color(0xFFB3175F),
    Color(0xFF1D6A8C),
    Color(0xFF0F7350),
    Color(0xFFA8480C),
    Color(0xFF3949AB),
)

/** Под картинкой всегда лежит буква: она видна, если логотипа нет или нет интернета. */
@Composable
fun CompanyLogo(vacancy: Vacancy, modifier: Modifier = Modifier, size: Dp = 46.dp) {
    val color = LOGO_COLORS[Math.floorMod(vacancy.company.hashCode(), LOGO_COLORS.size)]
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(MaterialTheme.shapes.medium)
            .background(color),
    ) {
        Text(
            text = vacancy.company.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "?",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
        )
        if (vacancy.logoUrl != null) {
            AsyncImage(
                model = vacancy.logoUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
