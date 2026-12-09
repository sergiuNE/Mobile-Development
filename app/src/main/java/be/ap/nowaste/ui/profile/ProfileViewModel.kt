package be.ap.nowaste.ui.profile

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import be.ap.nowaste.R
import be.ap.nowaste.data.auth.AuthError
import be.ap.nowaste.data.auth.AuthException
import be.ap.nowaste.data.auth.AuthRepository
import be.ap.nowaste.data.auth.UserRole
import be.ap.nowaste.data.settings.SettingsRepository
import be.ap.nowaste.data.settings.ThemeMode
import be.ap.nowaste.ui.auth.messageRes
import be.ap.nowaste.ui.discover.distanceFilterFromSlider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val isLoading: Boolean = true,
    @StringRes val loadError: Int? = null,
    /** Name as saved in users/{uid}. */
    val savedName: String = "",
    val name: String = "",
    val email: String = "",
    val role: UserRole? = null,
    @StringRes val nameError: Int? = null,
    val isSavingName: Boolean = false,
    val isSendingReset: Boolean = false,
    @StringRes val errorMessage: Int? = null,
    @StringRes val infoMessage: Int? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultDistanceKm: Int? = null,
) {
    val isNameChanged: Boolean get() = name.trim() != savedName
}

/** Extra: view the profile, change the name, reset the password (A4), preferences. */
class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val authRepository = AuthRepository()
    private val settingsRepository = SettingsRepository(application)

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        loadProfile()
        viewModelScope.launch {
            combine(settingsRepository.themeMode, settingsRepository.defaultDistanceKm, ::Pair).collect { (theme, km) ->
                _uiState.update { it.copy(themeMode = theme, defaultDistanceKm = km) }
            }
        }
    }

    fun loadProfile() {
        _uiState.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            try {
                val profile = authRepository.currentProfile()
                _uiState.update {
                    it.copy(isLoading = false, savedName = profile.name, name = profile.name, email = profile.email, role = profile.role)
                }
            } catch (e: AuthException) {
                _uiState.update { it.copy(isLoading = false, loadError = e.error.messageRes()) }
            }
        }
    }

    fun onNameChange(name: String) = _uiState.update { it.copy(name = name, nameError = null, errorMessage = null, infoMessage = null) }

    fun saveName() {
        val name = _uiState.value.name.trim()
        if (name.isEmpty()) {
            _uiState.update { it.copy(nameError = R.string.auth_error_name_required) }
            return
        }
        _uiState.update { it.copy(isSavingName = true, errorMessage = null, infoMessage = null) }
        viewModelScope.launch {
            try {
                authRepository.updateName(name)
                _uiState.update { it.copy(isSavingName = false, savedName = name, name = name, infoMessage = R.string.profile_name_saved) }
            } catch (e: AuthException) {
                // Firestore keeps the change and sends it once the connection is back
                val message = if (e.error == AuthError.NO_INTERNET) R.string.error_slow_connection else e.error.messageRes()
                _uiState.update { it.copy(isSavingName = false, errorMessage = message) }
            }
        }
    }

    /** A4: Firebase sends a link to choose a new password, the same mail as "Forgot password?". */
    fun sendPasswordReset() {
        _uiState.update { it.copy(isSendingReset = true, errorMessage = null, infoMessage = null) }
        viewModelScope.launch {
            try {
                authRepository.sendPasswordReset(_uiState.value.email)
                _uiState.update { it.copy(isSendingReset = false, infoMessage = R.string.auth_reset_sent) }
            } catch (e: AuthException) {
                _uiState.update { it.copy(isSendingReset = false, errorMessage = e.error.messageRes()) }
            }
        }
    }

    fun onThemeChange(mode: ThemeMode) = settingsRepository.setThemeMode(mode)

    fun onDefaultDistanceChange(km: Int) = settingsRepository.setDefaultDistanceKm(distanceFilterFromSlider(km))
}
