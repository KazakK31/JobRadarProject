package com.example.jobradar.feature

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.jobradar.AppContainer
import com.example.jobradar.JobRadarApp
import com.example.jobradar.feature.applications.ApplicationsViewModel
import com.example.jobradar.feature.auth.AuthViewModel
import com.example.jobradar.feature.details.DetailsViewModel
import com.example.jobradar.feature.profile.ProfileViewModel
import com.example.jobradar.feature.search.SearchViewModel

const val ARG_VACANCY_ID = "vacancyId"

/** Объясняет Android, как создать ViewModel с нашими репозиториями. */
val AppViewModelFactory: ViewModelProvider.Factory = viewModelFactory {
    initializer { AuthViewModel(container.accountRepository, container.settingsStore) }
    initializer {
        SearchViewModel(
            container.vacancyRepository,
            container.applicationRepository,
            container.settingsStore,
            container.accountRepository,
            container.searchHistory,
            container.networkMonitor.isOnline,
        )
    }
    initializer {
        DetailsViewModel(
            vacancyId = checkNotNull(createSavedStateHandle().get<String>(ARG_VACANCY_ID)),
            applications = container.applicationRepository,
        )
    }
    initializer { ConnectionViewModel(container.networkMonitor) }
    initializer { ApplicationsViewModel(container.applicationRepository) }
    initializer {
        ProfileViewModel(
            container.settingsStore,
            container.accountRepository,
            container.applicationRepository,
            container.searchScheduler,
            container.hasHhToken,
        )
    }
}

private val CreationExtras.container: AppContainer
    get() = (checkNotNull(this[APPLICATION_KEY]) as JobRadarApp).container
