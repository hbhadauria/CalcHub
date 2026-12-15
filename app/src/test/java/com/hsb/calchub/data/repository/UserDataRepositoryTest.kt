package com.hsb.calchub.data.repository

import android.app.Application
import android.content.Context
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class UserDataRepositoryTest {

    private lateinit var context: Context

    private companion object {
        const val KEY_MONTHLY = "monthly"
        const val KEY_YEARS = "years"
        const val PRESET_SIP_ID = "preset_sip"
    }

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences(UserDataRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun defaultScenarios_includePopulatedInputSnapshots() {
        val repo = UserDataRepository(context)
        val scenarios = repo.savedScenarios.value
        assertEquals(4, scenarios.size)
        for (scenario in scenarios) {
            assertTrue("Expected non-empty inputs for ${scenario.id}", scenario.inputs.isNotEmpty())
        }
        val sip = scenarios.first { it.route == "sip" }
        assertEquals(10_000.0, sip.inputs[KEY_MONTHLY]!!, 0.0)
        assertEquals(12.0, sip.inputs["rate"]!!, 0.0)
        assertEquals(15.0, sip.inputs[KEY_YEARS]!!, 0.0)
    }

    @Test
    fun saveScenario_persistsFiniteInputsAndReloadsAcrossInstances() {
        val repo = UserDataRepository(context)
        repo.saveScenario(
            SavedScenario(
                id = "custom_sip_1",
                route = "sip",
                title = "Aggressive SIP",
                summary = "₹25,000/mo · 12 yrs @ 13.5%",
                resultFormatted = "₹92.00 L",
                inputs = mapOf(
                    KEY_MONTHLY to 25_000.0,
                    "rate" to 13.5,
                    KEY_YEARS to 12.0,
                    "badNaN" to Double.NaN,
                    "badInf" to Double.POSITIVE_INFINITY
                )
            )
        )
        runBlocking { repo.awaitPendingWrites() }

        val reloadedRepo = UserDataRepository(context)
        val saved = reloadedRepo.savedScenarios.value.first { it.id == "custom_sip_1" }
        assertEquals(3, saved.inputs.size)
        assertEquals(25_000.0, saved.inputs[KEY_MONTHLY]!!, 0.0)
        assertEquals(13.5, saved.inputs["rate"]!!, 0.0)
        assertEquals(12.0, saved.inputs[KEY_YEARS]!!, 0.0)
    }

    @Test
    fun legacyScenariosWithoutInputs_reloadCleanlyWithEmptyMap() {
        val legacyArray = JSONArray().put(
            JSONObject().apply {
                put("id", "legacy_1")
                put("route", "emi")
                put("title", "Legacy EMI")
                put("summary", "₹10 L @ 9% · 10 yrs")
                put("resultFormatted", "₹12,668/mo")
            }
        )
        context.getSharedPreferences(UserDataRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("saved_scenarios_json", legacyArray.toString())
            .commit()

        val repo = UserDataRepository(context)
        assertEquals(1, repo.savedScenarios.value.size)
        assertTrue(repo.savedScenarios.value.first().inputs.isEmpty())
    }

    @Test
    fun removeScenarioAndResetDefaults_updateSavedScenariosCorrectly() {
        val repo = UserDataRepository(context)
        repo.removeScenario(PRESET_SIP_ID)
        assertTrue(repo.savedScenarios.value.none { it.id == PRESET_SIP_ID })

        repo.resetDefaultScenarios()
        assertEquals(4, repo.savedScenarios.value.size)
        assertTrue(repo.savedScenarios.value.any { it.id == PRESET_SIP_ID })
    }
}
