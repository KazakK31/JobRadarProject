package com.example.jobradar.feature.search

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.jobradar.R
import com.example.jobradar.Language
import com.example.jobradar.model.LoadError
import com.example.jobradar.model.VacancyFilter
import com.example.jobradar.model.VacancyItem
import com.example.jobradar.ui.GradientHeader
import com.example.jobradar.ui.LoadingCards
import com.example.jobradar.ui.MessageView
import com.example.jobradar.ui.OnHeader
import com.example.jobradar.ui.VacancyCard
import com.example.jobradar.ui.label
import com.example.jobradar.ui.message
import com.example.jobradar.ui.toDayTime

/** Экран ничего не решает сам: получает готовое состояние и сообщает о нажатиях. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    state: SearchUiState,
    onTextChange: (String) -> Unit,
    onFilterChange: (VacancyFilter) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onVacancyClick: (String) -> Unit,
    onFavoriteClick: (VacancyItem) -> Unit,
    onRespond: (VacancyItem) -> Unit,
    language: Language,
    onLanguageChange: (Language) -> Unit,
    onProfileClick: () -> Unit,
    onSearchDone: () -> Unit,
    onClearHistory: () -> Unit,
) {
    var showFilters by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        if (LocalConfiguration.current.screenHeightDp < 620) {
            SearchHeader(state, onTextChange, onOpenFilters = { showFilters = true })
        } else {
            SearchHero(
                state, language, onLanguageChange, onProfileClick,
                onTextChange, onSearchDone, onOpenFilters = { showFilters = true },
            )
            if (state.text.isBlank()) StackTiles(state.text, onTextChange)
            if (state.text.isBlank() && state.recent.isNotEmpty()) {
                RecentSearches(state.recent, onTextChange, onClearHistory)
            }
        }

        val full = Modifier.fillMaxSize()
        when (state.content) {
            SearchContent.LOADING -> LoadingCards(full)

            SearchContent.ERROR -> MessageView(
                title = stringResource(R.string.error_title),
                text = stringResource((state.error ?: LoadError.SERVER).message),
                modifier = full,
                actionLabel = stringResource(R.string.action_retry),
                onAction = onRefresh,
            )

            SearchContent.NOTHING_FOUND -> MessageView(
                title = stringResource(R.string.nothing_found_title),
                text = stringResource(R.string.nothing_found_text),
                modifier = full,
            )

            SearchContent.TYPE_SOMETHING -> MessageView(
                title = stringResource(R.string.type_title),
                text = stringResource(R.string.type_text),
                modifier = full,
            )

            SearchContent.FILTERED_OUT -> MessageView(
                title = stringResource(R.string.filtered_out_title),
                text = stringResource(R.string.filtered_out_text),
                modifier = full,
                actionLabel = stringResource(R.string.action_reset_filters),
                onAction = {
                    onFilterChange(VacancyFilter(sortBySalary = state.filter.sortBySalary))
                },
            )

            SearchContent.LIST -> PullToRefreshBox(
                isRefreshing = state.isLoading,
                onRefresh = onRefresh,
                modifier = full,
            ) {
                VacancyGrid(state, onFilterChange, onLoadMore, onVacancyClick, onFavoriteClick, onRespond)
            }
        }
    }

    if (showFilters) {
        FilterSheet(
            filter = state.filter,
            onApply = {
                onFilterChange(it)
                showFilters = false
            },
            onDismiss = { showFilters = false },
        )
    }
}

@Composable
private fun SearchHeader(
    state: SearchUiState,
    onTextChange: (String) -> Unit,
    onOpenFilters: () -> Unit,
) {
    // В альбомной ориентации мало высоты: оставляем только строку поиска.
    val isCompact = LocalConfiguration.current.screenHeightDp < 480
    GradientHeader {
        if (!isCompact) {
            Text(
                text = stringResource(R.string.search_title),
                style = MaterialTheme.typography.headlineMedium,
                color = OnHeader,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            SearchField(state.text, onTextChange, Modifier.weight(1f))
            FilterButton(state.filter.activeCount, onOpenFilters)
        }
        if (!isCompact) StackTiles(selectedText = state.text, onSelect = onTextChange)
    }
}

@Composable
private fun SearchField(text: String, onTextChange: (String) -> Unit, modifier: Modifier) {
    val focusManager = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme
    TextField(
        value = text,
        onValueChange = onTextChange,
        placeholder = {
            Text(
                text = stringResource(R.string.search_hint),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (text.isNotEmpty()) {
                IconButton(onClick = { onTextChange("") }) {
                    Icon(Icons.Filled.Clear, stringResource(R.string.action_clear))
                }
            }
        },
        singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceContainer,
            unfocusedContainerColor = colors.surfaceContainer,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        modifier = modifier,
    )
}

/** Кнопка фильтров. Число показывает, сколько фильтров включено. */
@Composable
private fun FilterButton(count: Int, onClick: () -> Unit) {
    val description = if (count > 0) {
        stringResource(R.string.filters_count, count)
    } else {
        stringResource(R.string.filters)
    }
    BadgedBox(badge = { if (count > 0) Badge { Text(count.toString()) } }) {
        FilledIconButton(onClick = onClick, modifier = Modifier.size(52.dp)) {
            Icon(painterResource(R.drawable.ic_tune), description)
        }
    }
}

/** На телефоне одна колонка, на планшете или в альбомной ориентации несколько. */
@Composable
private fun VacancyGrid(
    state: SearchUiState,
    onFilterChange: (VacancyFilter) -> Unit,
    onLoadMore: () -> Unit,
    onVacancyClick: (String) -> Unit,
    onFavoriteClick: (VacancyItem) -> Unit,
    onRespond: (VacancyItem) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 320.dp),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
            ListHeader(state, onFilterChange)
        }

        items(state.vacancies, key = { it.vacancy.id }) { item ->
            VacancyCard(
                item = item,
                onClick = { onVacancyClick(item.vacancy.id) },
                onFavoriteClick = { onFavoriteClick(item) },
                onRespond = { onRespond(item) },
            )
        }

        if (state.canLoadMore) {
            item(key = "more", span = { GridItemSpan(maxLineSpan) }) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                    if (state.isLoadingMore) {
                        CircularProgressIndicator(Modifier.size(32.dp))
                    } else {
                        OutlinedButton(onClick = onLoadMore) {
                            Text(stringResource(R.string.action_load_more))
                        }
                    }
                }
            }
        }
    }
}

/** Сортировка, источник и время обновления. Если загрузка не удалась, ещё и причина. */
@Composable
private fun ListHeader(state: SearchUiState, onFilterChange: (VacancyFilter) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.error?.let { error ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.offline_banner, stringResource(error.message)),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            listOf(false to R.string.sort_new, true to R.string.sort_salary).forEach { (bySalary, title) ->
                FilterChip(
                    selected = state.filter.sortBySalary == bySalary,
                    onClick = { onFilterChange(state.filter.copy(sortBySalary = bySalary)) },
                    label = { Text(stringResource(title)) },
                    shape = CircleShape,
                )
            }
        }
        Text(
            text = stringResource(
                R.string.list_header,
                stringResource(state.source.label),
                state.vacancies.size,
                state.updatedAt?.toDayTime().orEmpty(),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
