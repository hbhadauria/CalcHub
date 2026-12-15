package com.hsb.calchub.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class FavoritesRepositoryTest {

    private lateinit var context: Context
    private lateinit var repository: FavoritesRepository
    private lateinit var prefs: SharedPreferences

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        // Clear any existing instance
        clearSingleton()
        runBlocking { CalcHubDataStores.clearExisting(context) }
        // Clear SharedPreferences
        context.getSharedPreferences(FavoritesRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        repository = FavoritesRepository(context)
        prefs = context.getSharedPreferences(FavoritesRepository.PREFS_NAME, Context.MODE_PRIVATE)
    }

    @After
    fun tearDown() {
        // Clear storage after each test
        runBlocking {
            repository.awaitPendingWrites()
            CalcHubDataStores.clearExisting(context)
        }
        prefs.edit().clear().commit()
        clearSingleton()
    }

    private fun clearSingleton() {
        // Use reflection to clear the singleton instance
        try {
            val instanceField = FavoritesRepository::class.java.getDeclaredField("INSTANCE")
            instanceField.isAccessible = true
            instanceField.set(null, null)
        } catch (e: Exception) {
            // Ignore if field doesn't exist
        }
    }

    @Test
    fun `initial favorites should be empty`() = runTest {
        val favorites = repository.favorites.first()
        assertTrue(favorites.isEmpty())
    }

    @Test
    fun `toggleFavorite should add calculator to favorites`() = runTest {
        val calculatorId = "sip"
        
        repository.toggleFavorite(calculatorId)
        
        val favorites = repository.favorites.first()
        assertTrue(favorites.contains(calculatorId))
        assertEquals(1, favorites.size)
    }

    @Test
    fun `toggleFavorite should remove calculator from favorites`() = runTest {
        val calculatorId = "sip"
        
        // Add favorite
        repository.toggleFavorite(calculatorId)
        assertTrue(repository.favorites.first().contains(calculatorId))
        
        // Remove favorite
        repository.toggleFavorite(calculatorId)
        
        val favorites = repository.favorites.first()
        assertFalse(favorites.contains(calculatorId))
        assertTrue(favorites.isEmpty())
    }

    @Test
    fun `toggleFavorite should handle multiple calculators`() = runTest {
        val calc1 = "sip"
        val calc2 = "emi"
        val calc3 = "gst"
        
        repository.toggleFavorite(calc1)
        repository.toggleFavorite(calc2)
        repository.toggleFavorite(calc3)
        
        val favorites = repository.favorites.first()
        assertEquals(3, favorites.size)
        assertTrue(favorites.contains(calc1))
        assertTrue(favorites.contains(calc2))
        assertTrue(favorites.contains(calc3))
    }

    @Test
    fun `isFavorite should return true for favorited calculator`() {
        val calculatorId = "sip"
        
        repository.toggleFavorite(calculatorId)
        
        assertTrue(repository.isFavorite(calculatorId))
    }

    @Test
    fun `isFavorite should return false for non-favorited calculator`() {
        val calculatorId = "sip"
        
        assertFalse(repository.isFavorite(calculatorId))
    }

    @Test
    fun `favorites should persist across repository instances via DataStore`() = runTest {
        val calculatorId = "sip"

        repository.toggleFavorite(calculatorId)
        repository.awaitPendingWrites()

        clearSingleton()
        val newRepository = FavoritesRepository(context)
        val savedFavorites = newRepository.favorites.first()
        assertTrue(savedFavorites.contains(calculatorId))
        assertTrue(newRepository.isFavorite(calculatorId))
    }

    @Test
    fun `multiple toggled favorites persist cleanly on reload`() = runTest {
        val calc1 = "sip"
        val calc2 = "emi"

        repository.toggleFavorite(calc1)
        repository.toggleFavorite(calc2)
        repository.awaitPendingWrites()

        clearSingleton()
        val newRepository = FavoritesRepository(context)
        assertTrue(newRepository.isFavorite(calc1))
        assertTrue(newRepository.isFavorite(calc2))
    }

    @Test
    fun `getInstance should return same instance`() {
        val instance1 = FavoritesRepository.getInstance(context)
        val instance2 = FavoritesRepository.getInstance(context)
        
        assertSame(instance1, instance2)
    }

    @Test
    fun `getInstance should use application context`() {
        val instance = FavoritesRepository.getInstance(context)
        
        assertNotNull(instance)
    }

    @Test
    fun `favorites flow should emit updates when toggled`() = runTest {
        val calculatorId = "sip"
        
        // Initial state
        var favorites = repository.favorites.first()
        assertTrue(favorites.isEmpty())
        
        // Add favorite
        repository.toggleFavorite(calculatorId)
        favorites = repository.favorites.first()
        assertTrue(favorites.contains(calculatorId))
        
        // Remove favorite
        repository.toggleFavorite(calculatorId)
        favorites = repository.favorites.first()
        assertFalse(favorites.contains(calculatorId))
    }

    @Test
    fun `toggleFavorite should handle same calculator multiple times`() = runTest {
        val calculatorId = "sip"
        
        // Add
        repository.toggleFavorite(calculatorId)
        assertTrue(repository.isFavorite(calculatorId))
        
        // Remove
        repository.toggleFavorite(calculatorId)
        assertFalse(repository.isFavorite(calculatorId))
        
        // Add again
        repository.toggleFavorite(calculatorId)
        assertTrue(repository.isFavorite(calculatorId))
        
        // Remove again
        repository.toggleFavorite(calculatorId)
        assertFalse(repository.isFavorite(calculatorId))
    }

    @Test
    fun `cleared DataStore should return empty set`() = runTest {
        repository.toggleFavorite("sip")
        repository.awaitPendingWrites()
        CalcHubDataStores.clearExisting(context)

        clearSingleton()
        val newRepository = FavoritesRepository(context)

        val favorites = newRepository.favorites.first()
        assertTrue(favorites.isEmpty())
    }
}
