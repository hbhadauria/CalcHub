package com.hsb.calchub.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex

/**
 * Repository for managing Favorite Calculators.
 * Persists and retrieves favorite calculator IDs off the main thread via Jetpack DataStore.
 *
 * @property context The application context.
 */
class FavoritesRepository(context: Context) {
    private val dataStore: DataStore<Preferences> = context.applicationContext.favoritesDataStore
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()
    @Volatile
    private var lastWriteJob: Job? = null

    private val _favorites = MutableStateFlow(readFavoritesSnapshot())

    /**
     * A [StateFlow] emitting the current set of favorite calculator IDs.
     */
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    private fun readFavoritesSnapshot(): Set<String> =
        dataStore.readInitialSnapshot()[KEY_FAVORITE_IDS]?.toSet() ?: emptySet()

    /**
     * Toggles the favorite status of a calculator.
     * If the ID exists, it's removed; otherwise, it's added.
     * Persistence is handled asynchronously in order via DataStore.
     *
     * @param calculatorId The unique ID of the calculator.
     */
    fun toggleFavorite(calculatorId: String) {
        val next = _favorites.value.toMutableSet().apply {
            if (contains(calculatorId)) remove(calculatorId) else add(calculatorId)
        }.toSet()
        _favorites.value = next
        lastWriteJob = launchOrderedEdit(ioScope, writeMutex, dataStore) { prefs ->
            prefs[KEY_FAVORITE_IDS] = next
        }
    }

    /**
     * Checks if a calculator is currently marked as favorite.
     *
     * @param calculatorId The unique ID of the calculator.
     * @return True if favorite, False otherwise.
     */
    fun isFavorite(calculatorId: String): Boolean {
        return _favorites.value.contains(calculatorId)
    }

    internal suspend fun awaitPendingWrites() {
        lastWriteJob?.join()
    }

    companion object {
        const val PREFS_NAME = "calc_favorites"
        private val KEY_FAVORITE_IDS = stringSetPreferencesKey("favorite_ids")

        @Volatile
        private var INSTANCE: FavoritesRepository? = null

        /**
         * Returns the singleton instance of [FavoritesRepository].
         *
         * @param context Context used to create the repository if needed.
         */
        fun getInstance(context: Context): FavoritesRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: FavoritesRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
