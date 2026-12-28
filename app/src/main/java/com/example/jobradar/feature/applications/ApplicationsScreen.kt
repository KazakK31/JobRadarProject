package com.example.jobradar.feature.applications

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.jobradar.R
import com.example.jobradar.model.ApplicationStatus
import com.example.jobradar.model.VacancyItem
import com.example.jobradar.ui.Lavender
import com.example.jobradar.ui.Lemon
import com.example.jobradar.ui.LoadingCards
import com.example.jobradar.ui.MessageView
import com.example.jobradar.ui.Panel
import com.example.jobradar.ui.PanelLight
import com.example.jobradar.ui.Rose
import com.example.jobradar.ui.Sage
import com.example.jobradar.ui.TwoLineTitle
import com.example.jobradar.ui.VacancyCard
import com.example.jobradar.ui.label

@Composable
fun ApplicationsScreen(
    state: ApplicationsUiState,
    onSelect: (ApplicationStatus?) -> Unit,
    onVacancyClick: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenTitle(R.string.applications_title_1, R.string.applications_title_2)
        when {
            state.isLoading -> LoadingCards(Modifier.fillMaxSize())
            state.total == 0 -> MessageView(
                title = stringResource(R.string.no_applications_title),
                text = stringResource(R.string.no_applications_text),
                modifier = Modifier.fillMaxSize(),
            )
            else -> {
                StatusBars(state, onSelect)
                if (state.items.isEmpty()) {
                    MessageView(
                        title = stringResource(R.string.no_status_title),
                        text = stringResource(R.string.no_status_text),
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    VacancyList(state.items) { item ->
                        VacancyCard(item, onClick = { onVacancyClick(item.vacancy.id) })
                    }
                }
            }
        }
    }
}

private val STAGES = listOf(
    ApplicationStatus.APPLIED to Lavender,
    ApplicationStatus.INTERVIEW to Lemon,
    ApplicationStatus.OFFER to Sage,
    ApplicationStatus.REJECTED to Rose,
)

/** Диаграмма откликов по этапам. Столбик ещё и фильтр: нажатие оставляет в списке один этап. */
@Composable
private fun StatusBars(state: ApplicationsUiState, onSelect: (ApplicationStatus?) -> Unit) {
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(Panel)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.applications_total, state.total),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            if (state.selected != null) {
                TextButton(onClick = { onSelect(null) }) { Text(stringResource(R.string.show_all)) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            STAGES.forEach { (status, color) ->
                StatusBar(
                    title = stringResource(status.label),
                    count = state.counts[status] ?: 0,
                    total = state.total,
                    color = color,
                    isSelected = state.selected == status,
                    onClick = { onSelect(if (state.selected == status) null else status) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StatusBar(
    title: String,
    count: Int,
    total: Int,
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .selectable(selected = isSelected, role = Role.Tab, onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(PanelLight)
                .border(2.dp, if (isSelected) color else Color.Transparent, MaterialTheme.shapes.medium),
        ) {
            // Даже у нуля видна тонкая полоска, чтобы было понятно, где растёт столбик.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(4.dp + 56.dp * (count / total.toFloat()))
                    .background(color),
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) color else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ScreenTitle(@StringRes first: Int, @StringRes second: Int) {
    TwoLineTitle(
        first = stringResource(first),
        second = stringResource(second),
        modifier = Modifier.padding(start = 16.dp, top = 24.dp, end = 16.dp, bottom = 16.dp),
    )
}

/** Вкладка «Избранное». */
@Composable
fun FavoritesScreen(
    state: ApplicationsUiState,
    onVacancyClick: (String) -> Unit,
    onRemove: (String) -> Unit,
    onRespond: (VacancyItem) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenTitle(R.string.favorites_title_1, R.string.favorites_title_2)
        when {
            state.isLoading -> LoadingCards(Modifier.fillMaxSize())
            state.favorites.isEmpty() -> MessageView(
                title = stringResource(R.string.no_favorites_title),
                text = stringResource(R.string.no_favorites_text),
                modifier = Modifier.fillMaxSize(),
            )
            else -> VacancyList(state.favorites) { item ->
                VacancyCard(
                    item = item,
                    onClick = { onVacancyClick(item.vacancy.id) },
                    onFavoriteClick = { onRemove(item.vacancy.id) },
                    onRespond = { onRespond(item) },
                )
            }
        }
    }
}

@Composable
private fun VacancyList(items: List<VacancyItem>, card: @Composable (VacancyItem) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 320.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(items, key = { it.vacancy.id }) { card(it) }
    }
}
