package com.hsb.calchub.data.repository

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.hsb.calchub.ui.theme.CalcHubSkin
import com.hsb.calchub.ui.theme.GradientMode
import com.hsb.calchub.ui.theme.ThemePolarity
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class DataStoreMigrationTest {

    @Test
    fun favoritesRepository_migratesLegacySharedPreferencesOnFirstRead() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences(FavoritesRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet("favorite_ids", setOf("sip", "fire"))
            .commit()

        val repo = FavoritesRepository(context)
        assertTrue(repo.isFavorite("sip"))
        assertTrue(repo.isFavorite("fire"))
    }

    @Test
    fun themeRepository_migratesLegacySharedPreferencesOnFirstRead() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences(ThemeRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("skin", CalcHubSkin.LEDGER.name)
            .putString("polarity", ThemePolarity.DARK.name)
            .putString("gradient_mode", GradientMode.OCEAN.name)
            .commit()

        val repo = ThemeRepository(context)
        assertEquals(CalcHubSkin.LEDGER, repo.preferences.value.skin)
        assertEquals(ThemePolarity.DARK, repo.preferences.value.polarity)
        assertEquals(GradientMode.OCEAN, repo.preferences.value.gradientMode)
    }

    @Test
    fun userDataRepository_migratesLegacySharedPreferencesOnFirstRead() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val arr = JSONArray().put(
            JSONObject().apply {
                put("id", "migrated_1")
                put("route", "ppf")
                put("title", "Legacy PPF")
                put("summary", "₹1.5 L/yr")
                put("resultFormatted", "₹40.68 L")
            }
        )
        context.getSharedPreferences(UserDataRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("last_route", "ppf")
            .putString("saved_scenarios_json", arr.toString())
            .putInt("selected_tools_tab", 2)
            .commit()

        val repo = UserDataRepository(context)
        assertEquals("ppf", repo.lastUsed.value.route)
        assertEquals(2, repo.selectedToolsTab.value)
        assertEquals("migrated_1", repo.savedScenarios.value.first().id)
    }

    @Test
    fun learnProgressRepository_migratesLegacySharedPreferencesOnFirstRead() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val legacyJson = JSONObject().apply {
            put("completedInsights", JSONArray(listOf("sip")))
            put("homeStripDismissed", true)
        }
        context.getSharedPreferences(LearnProgressRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("learn_progress_v1", legacyJson.toString())
            .commit()

        val repo = LearnProgressRepository(context)
        assertEquals(listOf("sip"), repo.progress.value.completedInsights)
        assertTrue(repo.progress.value.homeStripDismissed)
    }
}
