package com.hsb.calchub.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/**
 * Shared factory and helpers for CalcHub's offline-only Jetpack Preferences DataStores.
 * Keeps one active [DataStore] per canonical file path so production shares a single instance
 * per file while isolated test directories do not collide across Robolectric tests.
 */
internal object CalcHubDataStores {
    private val stores = ConcurrentHashMap<String, DataStore<Preferences>>()
    private val dataStoreScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun getOrCreate(context: Context, prefsName: String): DataStore<Preferences> {
        val appContext = context.applicationContext
        val targetFile = appContext.preferencesDataStoreFile(prefsName)
        val key = targetFile.canonicalPath
        return stores.computeIfAbsent(key) {
            PreferenceDataStoreFactory.create(
                corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
                migrations = listOf(SharedPreferencesMigration(appContext, prefsName)),
                scope = dataStoreScope,
                produceFile = { targetFile }
            )
        }
    }

    suspend fun clearExisting(context: Context) {
        val appContext = context.applicationContext
        val names = listOf(
            FavoritesRepository.PREFS_NAME,
            ThemeRepository.PREFS_NAME,
            UserDataRepository.PREFS_NAME,
            LearnProgressRepository.PREFS_NAME
        )
        for (name in names) {
            val key = appContext.preferencesDataStoreFile(name).canonicalPath
            stores[key]?.edit { it.clear() }
        }
    }
}

internal val Context.favoritesDataStore: DataStore<Preferences>
    get() = CalcHubDataStores.getOrCreate(this, FavoritesRepository.PREFS_NAME)

internal val Context.themeDataStore: DataStore<Preferences>
    get() = CalcHubDataStores.getOrCreate(this, ThemeRepository.PREFS_NAME)

internal val Context.userDataStore: DataStore<Preferences>
    get() = CalcHubDataStores.getOrCreate(this, UserDataRepository.PREFS_NAME)

internal val Context.learnProgressDataStore: DataStore<Preferences>
    get() = CalcHubDataStores.getOrCreate(this, LearnProgressRepository.PREFS_NAME)

internal fun DataStore<Preferences>.readInitialSnapshot(): Preferences = runBlocking(Dispatchers.IO) {
    data
        .catch { err ->
            if (err is IOException) emit(emptyPreferences()) else throw err
        }
        .first()
}

internal fun launchOrderedEdit(
    scope: CoroutineScope,
    mutex: Mutex,
    dataStore: DataStore<Preferences>,
    block: (MutablePreferences) -> Unit
): Job = scope.launch {
    mutex.withLock {
        dataStore.edit(block)
    }
}
