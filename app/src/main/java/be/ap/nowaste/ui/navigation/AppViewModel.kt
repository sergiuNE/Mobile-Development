package be.ap.nowaste.ui.navigation

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import be.ap.nowaste.data.auth.AuthException
import be.ap.nowaste.data.auth.AuthRepository
import be.ap.nowaste.data.auth.UserRole
import be.ap.nowaste.data.settings.SettingsRepository
import be.ap.nowaste.data.settings.ThemeMode
import be.ap.nowaste.ui.auth.messageRes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AppUiState {
    data object Loading : AppUiState
    data object LoggedOut : AppUiState
    data class LoggedIn(val role: UserRole) : AppUiState
    data class Error(@StringRes val message: Int) : AppUiState
}

/** Decides the start screen at launch (A2), handles logout and gives the theme chosen on the profile. */
class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AuthRepository()
    private val settingsRepository = SettingsRepository(application)

    private val _uiState = MutableStateFlow<AppUiState>(AppUiState.Loading)
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    val themeMode: StateFlow<ThemeMode> =
        settingsRepository.themeMode.stateIn(viewModelScope, SharingStarted.Eagerly, settingsRepository.currentThemeMode())

    init {
        loadSession()
    }

    fun loadSession() {
        _uiState.value = AppUiState.Loading
        viewModelScope.launch {
            _uiState.value = try {
                repository.currentUserRole()?.let { AppUiState.LoggedIn(it) } ?: AppUiState.LoggedOut
            } catch (e: AuthException) {
                AppUiState.Error(e.error.messageRes())
            }
        }
    }

    fun logout() = repository.logout()
}
