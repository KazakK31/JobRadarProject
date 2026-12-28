package com.example.jobradar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.jobradar.Language
import com.example.jobradar.R

/** Заголовок в две строки: первая тонкая, вторая жирная. */
@Composable
fun TwoLineTitle(first: String, second: String, modifier: Modifier = Modifier, color: Color? = null) {
    val textColor = color ?: MaterialTheme.colorScheme.onSurface
    Column(modifier) {
        Text(first, style = MaterialTheme.typography.headlineLarge, color = textColor)
        Text(
            text = second,
            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
            color = textColor,
        )
    }
}

/** Овальная тёмная кнопка с одним значком. */
@Composable
fun PillButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Pill(onClick = onClick, description = description) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun Pill(
    onClick: () -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(width = 72.dp, height = 48.dp)
            .clip(CircleShape)
            .background(Panel)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    ) { content() }
}

/** Главная кнопка экрана со свечением. */
@Composable
fun GlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isBusy: Boolean = false,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .alpha(if (isBusy) 0.6f else 1f)
            .clip(CircleShape)
            .background(GlowBrush)
            .clickable(enabled = !isBusy, role = Role.Button, onClick = onClick)
            .heightIn(min = 54.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        if (isBusy) {
            CircularProgressIndicator(Modifier.size(24.dp), color = Ink)
        } else {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                color = Ink,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Переключатель из нескольких вариантов: выбранный светлый. */
@Composable
fun <T> Segments(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (T) -> String,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(PanelLight)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (isSelected) Lavender else Color.Transparent)
                    .selectable(
                        selected = isSelected,
                        role = Role.Tab,
                        onClick = { onSelect(option) },
                    )
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            ) {
                Text(
                    text = label(option),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) Ink else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Кнопка языка с выпадающим списком. Есть на экране входа и на главной. */
@Composable
fun LanguageButton(current: Language, onSelect: (Language) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    Box {
        Pill(onClick = { isOpen = true }, description = stringResource(R.string.language)) {
            Text(
                text = current.short,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            Language.entries.forEach { language ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = language.title,
                            color = if (language == current) {
                                Lemon
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    },
                    onClick = {
                        isOpen = false
                        if (language != current) onSelect(language)
                    },
                )
            }
        }
    }
}
