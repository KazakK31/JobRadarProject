package com.example.jobradar.feature.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jobradar.data.repository.ApplicationRepository
import com.example.jobradar.model.ApplicationStatus
import com.example.jobradar.model.VacancyItem
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DetailsUiState {
    data object Loading : DetailsUiState
    data object NotFound : DetailsUiState
    data class Ready(val item: VacancyItem) : DetailsUiState
}

class DetailsViewModel(
    private val vacancyId: String,
    private val applications: ApplicationRepository,
) : ViewModel() {

    val uiState: StateFlow<DetailsUiState> = applications.observeVacancy(vacancyId)
        .map { if (it == null) DetailsUiState.NotFound else DetailsUiState.Ready(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailsUiState.Loading)

    fun setStatus(status: ApplicationStatus) {
        viewModelScope.launch { applications.setStatus(vacancyId, status) }
    }

    fun respond() {
        viewModelScope.launch { applications.markApplied(vacancyId) }
    }

    fun saveForLater() {
        viewModelScope.launch { applications.saveForLater(vacancyId) }
    }

    fun saveNote(note: String) {
        viewModelScope.launch { applications.setNote(vacancyId, note) }
    }

    fun removeApplication() {
        viewModelScope.launch { applications.remove(vacancyId) }
    }
}
