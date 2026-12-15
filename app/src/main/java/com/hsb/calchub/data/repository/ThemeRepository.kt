package com.hsb.calchub.data.repository

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.hsb.calchub.ui.theme.CalcHubSkin
import com.hsb.calchub.ui.theme.GradientMode
import com.hsb.calchub.ui.theme.ThemePolarity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex

@Immutable
data class ThemePreferences(
    val skin: CalcHubSkin = CalcHubSkin.AURORA,
    val polarity: ThemePolarity = ThemePolarity.SYSTEM,
    val gradientMode: GradientMode = GradientMode.AUTO_BY_SCREEN
)

/**
 * Persists selected visual skin, light/dark polarity, and gradient color option offline via DataStore.
 */
class ThemeRepository(context: Context) {
    private val dataStore: DataStore<Preferences> = context.applicationContext.themeDataStore
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()
    @Volatile
    private var lastWriteJob: Job? = null

    private val _preferences = MutableStateFlow(readPrefs())
    val preferences: StateFlow<ThemePreferences> = _preferences.asStateFlow()

    private fun readPrefs(): ThemePreferences {
        val snapshot = dataStore.readInitialSnapshot()
        val skinName = snapshot[KEY_SKIN] ?: CalcHubSkin.AURORA.name
        val polarityName = snapshot[KEY_POLARITY] ?: ThemePolarity.SYSTEM.name
        val gradName = snapshot[KEY_GRADIENT] ?: GradientMode.AUTO_BY_SCREEN.name
        return ThemePreferences(
            skin = CalcHubSkin.entries.firstOrNull { it.name == skinName } ?: CalcHubSkin.AURORA,
            polarity = ThemePolarity.entries.firstOrNull { it.name == polarityName } ?: ThemePolarity.SYSTEM,
            gradientMode = GradientMode.entries.firstOrNull { it.name == gradName } ?: GradientMode.AUTO_BY_SCREEN
        )
    }

    fun setSkin(skin: CalcHubSkin) {
        update(preferences.value.copy(skin = skin))
    }

    fun setPolarity(polarity: ThemePolarity) {
        update(preferences.value.copy(polarity = polarity))
    }

    fun setGradientMode(gradientMode: GradientMode) {
        update(preferences.value.copy(gradientMode = gradientMode))
    }

    private fun update(next: ThemePreferences) {
        _preferences.value = next
        lastWriteJob = launchOrderedEdit(ioScope, writeMutex, dataStore) { prefs ->
            prefs[KEY_SKIN] = next.skin.name
            prefs[KEY_POLARITY] = next.polarity.name
            prefs[KEY_GRADIENT] = next.gradientMode.name
        }
    }

    internal suspend fun awaitPendingWrites() {
        lastWriteJob?.join()
    }

    companion object {
        const val PREFS_NAME = "calc_theme_prefs"
        private val KEY_SKIN = stringPreferencesKey("skin")
        private val KEY_POLARITY = stringPreferencesKey("polarity")
        private val KEY_GRADIENT = stringPreferencesKey("gradient_mode")
    }
}
