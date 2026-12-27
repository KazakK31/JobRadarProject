package com.example.jobradar.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jobradar.data.account.AccountRepository
import com.example.jobradar.data.settings.SettingsStore
import com.example.jobradar.model.AuthError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** LOADING, пока настройки не прочитаны: иначе на миг мелькнул бы не тот экран. */
enum class Session { LOADING, SIGNED_OUT, ACTIVE }

data class AuthUiState(val isBusy: Boolean = false, val error: AuthError? = null)

class AuthViewModel(
    private val accounts: AccountRepository,
    settings: SettingsStore,
) : ViewModel() {

    val session: StateFlow<Session> = settings.settings
        .map { if (it.accountId == null) Session.SIGNED_OUT else Session.ACTIVE }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Session.LOADING)

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun login(email: String, password: String) = submit { accounts.login(email, password) }

    fun register(name: String, email: String, password: String, desiredJob: String) =
        submit { accounts.register(name, email, password, desiredJob) }

    fun continueAsGuest() = submit {
        accounts.continueAsGuest()
        null
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    private fun submit(action: suspend () -> AuthError?) {
        if (_uiState.value.isBusy) return // защита от двойного нажатия
        _uiState.value = AuthUiState(isBusy = true)
        viewModelScope.launch { _uiState.value = AuthUiState(error = action()) }
    }
}
