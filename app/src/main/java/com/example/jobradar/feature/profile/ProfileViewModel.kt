package com.example.jobradar.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jobradar.background.SearchScheduler
import com.example.jobradar.data.account.AccountRepository
import com.example.jobradar.data.repository.ApplicationRepository
import com.example.jobradar.data.settings.AppSettings
import com.example.jobradar.data.settings.SettingsStore
import com.example.jobradar.model.Account
import com.example.jobradar.model.ApplicationStatus
import com.example.jobradar.model.SourceId
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val settings: AppSettings,
    /** null: гость. */
    val account: Account?,
    val favorites: Int,
    val applications: Int,
    val hasHhToken: Boolean,
)

class ProfileViewModel(
    private val store: SettingsStore,
    private val accounts: AccountRepository,
    applications: ApplicationRepository,
    private val scheduler: SearchScheduler,
    private val hasHhToken: Boolean,
) : ViewModel() {

    /** null, пока данные не прочитаны с диска. */
    val uiState: StateFlow<ProfileUiState?> =
        combine(store.settings, accounts.current, applications.byVacancy) { settings, account, all ->
            val favorites = all.values.count { it.status == ApplicationStatus.SAVED }
            ProfileUiState(settings, account, favorites, all.size - favorites, hasHhToken)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setSource(source: SourceId) {
        viewModelScope.launch { store.setSource(source) }
    }

    fun setNotificationsOn(isOn: Boolean) {
        viewModelScope.launch {
            store.setNotificationsOn(isOn)
            if (isOn) scheduler.start() else scheduler.stop()
        }
    }

    fun checkNow() = scheduler.checkNow()

    fun saveProfile(name: String, desiredJob: String) {
        viewModelScope.launch { accounts.update(name, desiredJob) }
    }

    /** Гостя тоже отправляет на экран входа, его отклики при этом не пропадают. */
    fun logout() {
        viewModelScope.launch { accounts.logout() }
    }

    fun deleteAccount() {
        viewModelScope.launch { accounts.deleteCurrent() }
    }
}
