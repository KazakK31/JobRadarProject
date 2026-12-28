package com.example.jobradar.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.jobradar.Language
import com.example.jobradar.R
import com.example.jobradar.model.LoadError
import com.example.jobradar.model.SourceId
import com.example.jobradar.model.TENGE
import com.example.jobradar.model.VacancyFilter
import com.example.jobradar.model.VacancyItem
import com.example.jobradar.ui.LoadingCard
import com.example.jobradar.ui.MessageView
import com.example.jobradar.ui.Segments
import com.example.jobradar.ui.VacancyCard
import com.example.jobradar.ui.currencySign
import com.example.jobradar.ui.dayTimeText
import com.example.jobradar.ui.formatAmount
import com.example.jobradar.ui.label
import com.example.jobradar.ui.message
import com.example.jobradar.ui.shortLabel

/** Всё, что можно нажать на главном экране. Собрано вместе, чтобы не передавать 11 параметров. */
class SearchActions(
    val onTextChange: (String) -> Unit,
    val onSearchDone: () -> Unit,
    val onClearHistory: () -> Unit,
    val onFilterChange: (VacancyFilter) -> Unit,
    val onSourceChange: (SourceId) -> Unit,
    val onRefresh: () -> Unit,
    val onLoadMore: () -> Unit,
    val onVacancyClick: (String) -> Unit,
    val onFavoriteClick: (VacancyItem) -> Unit,
    val onRespond: (VacancyItem) -> Unit,
    val onProfileClick: () -> Unit,
    val onLanguageChange: (Language) -> Unit,
)

/** Экран ничего не решает сам: получает готовое состояние и сообщает о нажатиях. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(state: SearchUiState, language: Language, actions: SearchActions) {
    var showFilters by rememberSaveable { mutableStateOf(false) }

    PullToRefreshBox(
        isRefreshing = state.isLoading && state.content == SearchContent.LIST,
        onRefresh = actions.onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        // На телефоне одна колонка, на планшете или в альбомной ориентации несколько.
        // Шапка прокручивается вместе со списком, поэтому не занимает место.
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 340.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            wide("hero") {
                SearchHero(
                    state = state,
                    language = language,
                    onLanguageChange = actions.onLanguageChange,
                    onProfileClick = actions.onProfileClick,
                    onTextChange = actions.onTextChange,
                    onSearchDone = actions.onSearchDone,
                    onOpenFilters = { showFilters = true },
                )
            }
            wide("stacks") { StackTiles(state.text, actions.onTextChange) }
            wide("source") {
                // hh.ru включается в профиле, потому что ему нужен токен.
                Segments(
                    options = (listOf(SourceId.HIMALAYAS, SourceId.EXAMPLES) + state.source).distinct(),
                    selected = state.source,
                    onSelect = actions.onSourceChange,
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) { stringResource(it.shortLabel) }
            }
            if (state.recent.isNotEmpty()) {
                wide("recent") {
                    RecentSearches(state.recent, actions.onTextChange, actions.onClearHistory)
                }
            }
            when (state.content) {
                SearchContent.LOADING -> items(4, key = { "loading$it" }) {
                    LoadingCard(Modifier.padding(horizontal = 16.dp))
                }
                SearchContent.LIST -> vacancies(state, actions)
                else -> wide("message") { Message(state, actions) }
            }
        }
    }

    if (showFilters) {
        FilterSheet(
            filter = state.filter,
            onApply = {
                actions.onFilterChange(it)
                showFilters = false
            },
            onDismiss = { showFilters = false },
        )
    }
}

/** Элемент во всю ширину сетки. */
private fun LazyGridScope.wide(key: String, content: @Composable () -> Unit) =
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }

private fun LazyGridScope.vacancies(state: SearchUiState, actions: SearchActions) {
    wide("listHeader") { ListHeader(state, actions.onFilterChange) }

    items(state.vacancies, key = { it.vacancy.id }) { item ->
        VacancyCard(
            item = item,
            onClick = { actions.onVacancyClick(item.vacancy.id) },
            onFavoriteClick = { actions.onFavoriteClick(item) },
            onRespond = { actions.onRespond(item) },
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }

    if (state.canLoadMore) {
        wide("more") {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                if (state.isLoadingMore) {
                    CircularProgressIndicator(Modifier.size(32.dp))
                } else {
                    OutlinedButton(onClick = actions.onLoadMore) {
                        Text(stringResource(R.string.action_load_more))
                    }
                }
            }
        }
    }
}

@Composable
private fun Message(state: SearchUiState, actions: SearchActions) {
    val modifier = Modifier.fillMaxWidth()
    when (state.content) {
        SearchContent.ERROR -> MessageView(
            title = stringResource(R.string.error_title),
            text = stringResource((state.error ?: LoadError.SERVER).message),
            modifier = modifier,
            actionLabel = stringResource(R.string.action_retry),
            onAction = actions.onRefresh,
        )
        SearchContent.FILTERED_OUT -> MessageView(
            title = stringResource(R.string.filtered_out_title),
            text = stringResource(R.string.filtered_out_text),
            modifier = modifier,
            actionLabel = stringResource(R.string.action_reset_filters),
            onAction = {
                actions.onFilterChange(VacancyFilter.NONE.copy(sortBySalary = state.filter.sortBySalary))
            },
        )
        SearchContent.TYPE_SOMETHING -> MessageView(
            title = stringResource(R.string.type_title),
            text = stringResource(R.string.type_text),
            modifier = modifier,
        )
        else -> MessageView(
            title = stringResource(R.string.nothing_found_title),
            text = stringResource(R.string.nothing_found_text),
            modifier = modifier,
        )
    }
}

/** Сортировка, источник и время обновления. Если загрузка не удалась, ещё и причина. */
@Composable
private fun ListHeader(state: SearchUiState, onFilterChange: (VacancyFilter) -> Unit) {
    Column(
        modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.vacancies), style = MaterialTheme.typography.titleLarge)
        state.error?.let { error ->
            Text(
                text = stringResource(R.string.offline_banner, stringResource(error.message)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(16.dp),
            )
        }
        Segments(
            options = listOf(false, true),
            selected = state.filter.sortBySalary,
            onSelect = { onFilterChange(state.filter.copy(sortBySalary = it)) },
        ) { bySalary ->
            stringResource(if (bySalary) R.string.sort_salary else R.string.sort_new)
        }
        Text(
            text = if (state.updatedAt == null) {
                stringResource(R.string.saved_header, state.vacancies.size)
            } else {
                stringResource(
                    R.string.list_header,
                    stringResource(state.source.label),
                    state.vacancies.size,
                    dayTimeText(state.updatedAt),
                )
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        state.filter.maxSalary?.let { max ->
            Text(
                text = stringResource(R.string.max_note, formatAmount(max), currencySign(TENGE)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
