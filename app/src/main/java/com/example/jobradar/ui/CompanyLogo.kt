package com.example.jobradar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.jobradar.model.Vacancy

private val LOGO_COLORS = listOf(Sage, Lemon, Lavender, Rose)

/** Под картинкой всегда лежит буква: она видна, если логотипа нет или нет интернета. */
@Composable
fun CompanyLogo(vacancy: Vacancy, modifier: Modifier = Modifier, size: Dp = 46.dp) {
    val color = LOGO_COLORS[Math.floorMod(vacancy.company.hashCode(), LOGO_COLORS.size)]
    var isLoaded by remember(vacancy.logoUrl) { mutableStateOf(false) }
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
            color = Ink,
        )
        if (vacancy.logoUrl != null) {
            AsyncImage(
                model = vacancy.logoUrl,
                contentDescription = null,
                // Белый фон закрывает букву, если у логотипа прозрачные края.
                onSuccess = { isLoaded = true },
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (isLoaded) Color.White else Color.Transparent),
            )
        }
    }
}
