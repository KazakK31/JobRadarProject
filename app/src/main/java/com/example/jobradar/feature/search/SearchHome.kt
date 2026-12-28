package com.example.jobradar.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.jobradar.Language
import com.example.jobradar.R
import com.example.jobradar.ui.Ink
import com.example.jobradar.ui.LanguageButton
import com.example.jobradar.ui.Lavender
import com.example.jobradar.ui.Lemon
import com.example.jobradar.ui.Panel
import com.example.jobradar.ui.PanelLight
import com.example.jobradar.ui.Pill
import com.example.jobradar.ui.Rose
import com.example.jobradar.ui.Sage
import com.example.jobradar.ui.TwoLineTitle
import com.example.jobradar.ui.glow

/** Светящаяся шапка главного экрана: язык, профиль, приветствие и поиск. */
@Composable
internal fun SearchHero(
    state: SearchUiState,
    language: Language,
    onLanguageChange: (Language) -> Unit,
    onProfileClick: () -> Unit,
    onTextChange: (String) -> Unit,
    onSearchDone: () -> Unit,
    onOpenFilters: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
            .glow()
            .statusBarsPadding()
            .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            LanguageButton(language, onLanguageChange)
            Pill(onClick = onProfileClick, description = stringResource(R.string.tab_profile)) {
                val letter = state.userName?.firstOrNull()?.uppercase()
                if (letter == null) {
                    Icon(Icons.Filled.Person, null, tint = MaterialTheme.colorScheme.onSurface)
                } else {
                    Text(letter, style = MaterialTheme.typography.titleLarge, color = Lemon)
                }
            }
        }
        if (state.userName == null) {
            TwoLineTitle(
                first = stringResource(R.string.hello_guest_1),
                second = stringResource(R.string.hello_guest_2),
                color = Ink,
            )
        } else {
            TwoLineTitle(
                first = stringResource(R.string.hello),
                second = stringResource(R.string.hello_name, state.userName),
                color = Ink,
            )
        }
        SearchPanel(state, onTextChange, onSearchDone, onOpenFilters)
    }
}

@Composable
private fun SearchPanel(
    state: SearchUiState,
    onTextChange: (String) -> Unit,
    onSearchDone: () -> Unit,
    onOpenFilters: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(Panel)
            .padding(start = 20.dp, top = 16.dp, end = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(R.string.search_label),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextField(
                value = state.text,
                onValueChange = onTextChange,
                textStyle = MaterialTheme.typography.titleLarge,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_hint),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                trailingIcon = {
                    if (state.text.isNotEmpty()) {
                        IconButton(onClick = { onTextChange("") }) {
                            Icon(Icons.Filled.Clear, stringResource(R.string.action_clear))
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = PanelLight,
                    unfocusedContainerColor = PanelLight,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        focusManager.clearFocus()
                        onSearchDone()
                    },
                ),
                modifier = Modifier.weight(1f),
            )
            FilterButton(state.filter.activeCount, onOpenFilters)
        }
    }
}

/** Число на кнопке показывает, сколько фильтров включено. */
@Composable
private fun FilterButton(count: Int, onClick: () -> Unit) {
    val description = if (count > 0) {
        stringResource(R.string.filters_count, count)
    } else {
        stringResource(R.string.filters)
    }
    BadgedBox(badge = { if (count > 0) Badge { Text(count.toString()) } }) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(56.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(Lemon),
        ) {
            Icon(painterResource(R.drawable.ic_tune), description, tint = Ink)
        }
    }
}

private class Stack(val name: String, val query: String, val color: Color)

private val STACKS = listOf(
    Stack("Kotlin", "Kotlin", Lavender),
    Stack("Android", "Android", Sage),
    Stack("Compose", "Jetpack Compose", Lemon),
    Stack("Flutter", "Flutter", Rose),
    Stack("iOS", "iOS", Lavender),
    Stack("Java", "Java", Sage),
    Stack("Python", "Python", Lemon),
    Stack("QA", "QA Engineer", Rose),
)

/** Плитки со стеками. Выбранная плитка целиком закрашена своим цветом. */
@Composable
internal fun StackTiles(selectedText: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        STACKS.forEach { stack ->
            val isSelected = selectedText.trim().equals(stack.query, ignoreCase = true)
            val textColor = if (isSelected) Ink else MaterialTheme.colorScheme.onSurface
            Column(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.large)
                    .background(if (isSelected) stack.color else Panel)
                    .selectable(
                        selected = isSelected,
                        role = Role.Tab,
                        onClick = { onSelect(stack.query) },
                    )
                    .widthIn(min = 116.dp)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier
                        .align(Alignment.End)
                        .size(22.dp),
                )
                Text(
                    text = stringResource(R.string.stack_find),
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor,
                    modifier = Modifier.padding(top = 10.dp),
                )
                Text(stack.name, style = MaterialTheme.typography.titleMedium, color = textColor)
            }
        }
    }
}

/** Недавние поиски этого аккаунта. */
@Composable
internal fun RecentSearches(recent: List<String>, onSelect: (String) -> Unit, onClear: () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.recent_searches),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onClear) { Text(stringResource(R.string.action_clear)) }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            recent.forEach { text ->
                SuggestionChip(
                    onClick = { onSelect(text) },
                    label = {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.heightIn(min = 36.dp),
                        ) { Text(text, maxLines = 1) }
                    },
                    shape = CircleShape,
                )
            }
        }
    }
}
