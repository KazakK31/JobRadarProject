package com.example.jobradar.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jobradar.data.account.AccountRepository
import com.example.jobradar.data.account.SearchHistoryRepository
import com.example.jobradar.data.repository.ApplicationRepository
import com.example.jobradar.data.repository.VacancyRepository
import com.example.jobradar.data.settings.SettingsStore
import com.example.jobradar.model.ApplicationStatus
import com.example.jobradar.model.LoadError
import com.example.jobradar.model.LoadResult
import com.example.jobradar.model.SearchInfo
import com.example.jobradar.model.SearchQuery
import com.example.jobradar.model.SourceId
import com.example.jobradar.model.VacancyFilter
import com.example.jobradar.model.VacancyItem
import java.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Что именно рисует экран под строкой поиска. */
enum class SearchContent { LOADING, LIST, ERROR, NOTHING_FOUND, FILTERED_OUT, TYPE_SOMETHING }

data class SearchUiState(
    val text: String = "",
    val source: SourceId = SourceId.HIMALAYAS,
    val filter: VacancyFilter = VacancyFilter(),
    val vacancies: List<VacancyItem> = emptyList(),
    val updatedAt: Instant? = null,
    val canLoadMore: Boolean = false,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val error: LoadError? = null,
    /** null, если человек пользуется приложением как гость. */
    val userName: String? = null,
    val recent: List<String> = emptyList(),
    val hasUnfilteredResults: Boolean = false,
) {
    val content: SearchContent
        get() = when {
            vacancies.isNotEmpty() -> SearchContent.LIST
            text.isBlank() && !isLoading -> SearchContent.TYPE_SOMETHING
            isLoading -> SearchContent.LOADING
            // Кэш есть, но фильтры скрыли все вакансии.
            updatedAt != null && filter.activeCount > 0 && hasUnfilteredResults -> SearchContent.FILTERED_OUT
            error != null -> SearchContent.ERROR
            else -> SearchContent.NOTHING_FOUND
        }
}

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class SearchViewModel(
    private val vacancies: VacancyRepository,
    private val applications: ApplicationRepository,
    private val settings: SettingsStore,
    accounts: AccountRepository,
    private val history: SearchHistoryRepository,
    isOnline: Flow<Boolean>,
) : ViewModel() {

    private data class Input(val accountId: Long?, val query: SearchQuery, val filter: VacancyFilter)
    private data class Cached(
        val items: List<VacancyItem>,
        val info: SearchInfo?,
        val hasUnfilteredResults: Boolean = false,
    )
    private data class Status(
        val isLoading: Boolean = true,
        val isLoadingMore: Boolean = false,
        val error: LoadError? = null,
    )

    private val input = MutableStateFlow<Input?>(null)
    private val status = MutableStateFlow(Status())

    /** Запрос меняется, только когда пользователь перестал печатать на [TYPING_PAUSE] мс. */
    private val query: Flow<SearchQuery> = input
        .map { it?.query }
        .distinctUntilChanged()
        .debounce(TYPING_PAUSE)
        .map { it ?: SearchQuery(SourceId.HIMALAYAS, "") }

    /** flatMapLatest: при новом запросе или фильтре старая подписка на Room закрывается. */
    private val cached: Flow<Cached> = input.flatMapLatest { current ->
        if (current == null) {
            MutableStateFlow(Cached(emptyList(), null))
        } else {
            val info = vacancies.observeInfo(current.query)
            // Запрос ещё не загружали: ищем среди того, что уже есть на телефоне.
            val found = info.map { it != null }.distinctUntilChanged().flatMapLatest { isLoaded ->
                when {
                    isLoaded -> vacancies.observeVacancies(current.query, current.filter)
                    current.query.isBlank -> flowOf(emptyList())
                    else -> vacancies.observeSaved(current.query, current.filter)
                }
            }
            // Empty server results are different from real vacancies hidden by filters.
            val hasUnfilteredResults = info.map { it != null }
                .distinctUntilChanged()
                .flatMapLatest { isLoaded ->
                    if (isLoaded && !current.query.isBlank) {
                        vacancies.observeVacancies(current.query, VacancyFilter.NONE)
                            .map { it.isNotEmpty() }
                    } else {
                        flowOf(false)
                    }
                }
            combine(
                found,
                info,
                applications.byVacancy,
                hasUnfilteredResults,
            ) { found, info, applied, hasResults ->
                Cached(found.map { VacancyItem(it, applied[it.id]) }, info, hasResults)
            }
        }
    }

    val uiState: StateFlow<SearchUiState> = combine(
        input, cached, status, accounts.current, history.recent,
    ) { input, cached, status, account, recent ->
        SearchUiState(
            text = input?.query?.text.orEmpty(),
            source = input?.query?.source ?: SourceId.HIMALAYAS,
            filter = input?.filter ?: VacancyFilter(),
            vacancies = cached.items,
            updatedAt = cached.info?.updatedAt,
            canLoadMore = cached.info?.nextPage != null,
            isLoading = status.isLoading,
            isLoadingMore = status.isLoadingMore,
            error = status.error,
            userName = account?.name,
            recent = recent,
            hasUnfilteredResults = cached.hasUnfilteredResults,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    init {
        // Источник меняется на экране настроек, текст берём оттуда только при запуске.
        viewModelScope.launch {
            settings.settings.collect { saved ->
                // Вошли в другой аккаунт: начинаем с его запроса, а не с чужого.
                val old = input.value?.takeIf { it.accountId == saved.accountId }
                val next = Input(
                    accountId = saved.accountId,
                    query = SearchQuery(saved.source, old?.query?.text ?: saved.lastText),
                    filter = old?.filter?.takeIf { old.query.source == saved.source }
                        ?: VacancyFilter(),
                )
                // Запрос сменился, значит скоро начнётся загрузка: сразу показываем её.
                if (next.query != input.value?.query) status.value = Status(isLoading = true)
                input.value = next
            }
        }
        viewModelScope.launch {
            // collectLatest отменяет прошлую загрузку, если запрос уже другой.
            query.collectLatest { query ->
                if (input.value != null) settings.setLastText(query.text)
                load(query)
            }
        }
        viewModelScope.launch {
            // Интернет вернулся, а прошлая загрузка не удалась: повторяем сами.
            isOnline.distinctUntilChanged().collect { if (it && status.value.error != null) refresh() }
        }
    }

    fun onTextChange(text: String) {
        if (input.value?.query?.text == text) return // второе нажатие на тот же стек
        input.update { it?.copy(query = it.query.copy(text = text)) }
        status.value = Status(isLoading = true)
    }

    /** Вызывается, когда поиск оказался нужным: нажали «Найти» или открыли вакансию. */
    fun rememberSearch() {
        val text = input.value?.query?.text ?: return
        viewModelScope.launch { history.add(text) }
    }

    fun clearHistory() {
        viewModelScope.launch { history.clear() }
    }

    fun onFilterChange(filter: VacancyFilter) {
        input.update { it?.copy(filter = filter) }
    }

    fun onSourceChange(source: SourceId) {
        viewModelScope.launch { settings.setSource(source) }
    }

    fun refresh() {
        val query = input.value?.query ?: return
        viewModelScope.launch { load(query) }
    }

    fun loadMore() {
        val query = input.value?.query ?: return
        if (status.value.isLoadingMore || status.value.isLoading) return
        viewModelScope.launch {
            status.update { it.copy(isLoadingMore = true) }
            val result = vacancies.loadMore(query)
            status.update {
                it.copy(isLoadingMore = false, error = (result as? LoadResult.Failure)?.error)
            }
        }
    }

    /** Сердечко. Отклик, который уже отправлен, или вакансию с заметкой оно не удаляет. */
    fun onFavoriteClick(item: VacancyItem) {
        viewModelScope.launch {
            val application = item.application
            when {
                application == null ->
                    applications.setStatus(item.vacancy.id, ApplicationStatus.SAVED)
                application.status == ApplicationStatus.SAVED && application.note.isEmpty() ->
                    applications.remove(item.vacancy.id)
            }
        }
    }

    /** Кнопка «Откликнуться»: сайт открывает экран, а здесь отклик попадает в список. */
    fun onRespond(vacancyId: String) {
        viewModelScope.launch { applications.markApplied(vacancyId) }
    }

    fun saveForLater(vacancyId: String) {
        viewModelScope.launch { applications.saveForLater(vacancyId) }
    }

    private suspend fun load(query: SearchQuery) {
        if (query.isBlank) {
            status.value = Status(isLoading = input.value == null)
            return
        }
        status.value = Status(isLoading = true)
        val result = vacancies.refresh(query)
        status.value = Status(isLoading = false, error = (result as? LoadResult.Failure)?.error)
    }

    private companion object {
        const val TYPING_PAUSE = 500L
    }
}
