package be.ap.nowaste.data.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/** Extra: app theme chosen on the profile screen. SYSTEM follows the light or dark mode of the phone. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

private const val KEY_THEME = "theme"
private const val KEY_DEFAULT_DISTANCE_KM = "default_distance_km"

/** Preferences of this device (profile screen). SharedPreferences: two values do not need a database or a dependency. */
class SettingsRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Read right away, so the first frame already has the right theme. */
    fun currentThemeMode(): ThemeMode =
        ThemeMode.entries.find { it.name == prefs.getString(KEY_THEME, null) } ?: ThemeMode.SYSTEM

    val themeMode: Flow<ThemeMode> = observe(::currentThemeMode)

    /** Distance filter Discover starts with; null means any distance. */
    val defaultDistanceKm: Flow<Int?> = observe { prefs.getInt(KEY_DEFAULT_DISTANCE_KM, 0).takeIf { it > 0 } }

    fun setThemeMode(mode: ThemeMode) = prefs.edit { putString(KEY_THEME, mode.name) }

    fun setDefaultDistanceKm(km: Int?) = prefs.edit {
        if (km == null) remove(KEY_DEFAULT_DISTANCE_KM) else putInt(KEY_DEFAULT_DISTANCE_KM, km)
    }

    private fun <T> observe(read: () -> T): Flow<T> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> trySend(read()) }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        send(read())
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.distinctUntilChanged()
}
