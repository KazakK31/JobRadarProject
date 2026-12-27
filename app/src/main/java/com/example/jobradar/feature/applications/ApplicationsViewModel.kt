package com.example.jobradar.feature.applications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jobradar.data.repository.ApplicationRepository
import com.example.jobradar.model.ApplicationStatus
import com.example.jobradar.model.VacancyItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ApplicationsUiState(
    val isLoading: Boolean = true,
    /** null означает «показать все». */
    val selected: ApplicationStatus? = null,
    val counts: Map<ApplicationStatus, Int> = emptyMap(),
    val items: List<VacancyItem> = emptyList(),
    /** Избранное: сохранено, но отклик ещё не отправлен. */
    val favorites: List<VacancyItem> = emptyList(),
) {
    val total: Int get() = counts.values.sum()
}

class ApplicationsViewModel(private val applications: ApplicationRepository) : ViewModel() {

    private val selected = MutableStateFlow<ApplicationStatus?>(null)

    val uiState: StateFlow<ApplicationsUiState> =
        combine(applications.observeAll(), selected) { all, selected ->
            val (favorites, sent) =
                all.partition { it.application?.status == ApplicationStatus.SAVED }
            ApplicationsUiState(
                isLoading = false,
                selected = selected,
                counts = sent.mapNotNull { it.application?.status }.groupingBy { it }.eachCount(),
                items = sent.filter { selected == null || it.application?.status == selected },
                favorites = favorites,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ApplicationsUiState())

    fun select(status: ApplicationStatus?) {
        selected.value = status
    }

    fun removeFavorite(vacancyId: String) {
        viewModelScope.launch { applications.remove(vacancyId) }
    }

    fun onRespond(vacancyId: String) {
        viewModelScope.launch { applications.markApplied(vacancyId) }
    }
}
