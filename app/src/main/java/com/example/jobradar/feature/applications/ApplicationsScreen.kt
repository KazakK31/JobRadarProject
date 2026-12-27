package com.example.jobradar.feature.applications

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.jobradar.R
import com.example.jobradar.model.ApplicationStatus
import com.example.jobradar.model.VacancyItem
import com.example.jobradar.ui.LoadingCards
import com.example.jobradar.ui.MessageView
import com.example.jobradar.ui.TitleHeader
import com.example.jobradar.ui.VacancyCard
import com.example.jobradar.ui.label

@Composable
fun ApplicationsScreen(
    state: ApplicationsUiState,
    onSelect: (ApplicationStatus?) -> Unit,
    onVacancyClick: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TitleHeader(
            title = stringResource(R.string.tab_applications),
            subtitle = stringResource(R.string.applications_subtitle),
        )
        when {
            state.isLoading -> LoadingCards(Modifier.fillMaxSize())
            state.total == 0 -> MessageView(
                title = stringResource(R.string.no_applications_title),
                text = stringResource(R.string.no_applications_text),
                modifier = Modifier.fillMaxSize(),
            )
            else -> {
                StatusChips(state, onSelect)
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

@Composable
private fun StatusChips(state: ApplicationsUiState, onSelect: (ApplicationStatus?) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 8.dp, end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = state.selected == null,
            onClick = { onSelect(null) },
            label = {
                Text(stringResource(R.string.chip_count, stringResource(R.string.all), state.total))
            },
            shape = CircleShape,
        )
        (ApplicationStatus.entries - ApplicationStatus.SAVED).forEach { status ->
            FilterChip(
                selected = state.selected == status,
                onClick = { onSelect(status) },
                label = {
                    Text(
                        stringResource(
                            R.string.chip_count,
                            stringResource(status.label),
                            state.counts[status] ?: 0,
                        ),
                    )
                },
                shape = CircleShape,
            )
        }
    }
}

/** Вкладка «Избранное». */
@Composable
fun FavoritesScreen(
    state: ApplicationsUiState,
    onVacancyClick: (String) -> Unit,
    onRemove: (String) -> Unit,
    onRespond: (VacancyItem) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TitleHeader(
            title = stringResource(R.string.tab_favorites),
            subtitle = stringResource(R.string.favorites_subtitle),
        )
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
