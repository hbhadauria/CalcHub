package com.hsb.calchub.data.repository

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class RecentCalculation(
    val route: String = "sip",
    val calculatorName: String = "SIP",
    val paramsSummary: String = UserDataRepository.DEFAULT_LAST_PARAMS,
    val formattedValue: String = UserDataRepository.DEFAULT_LAST_VALUE,
    val secondarySummary: String = UserDataRepository.DEFAULT_LAST_SUB
)

@Immutable
data class SavedScenario(
    val id: String,
    val route: String,
    val title: String,
    val summary: String,
    val resultFormatted: String,
    val inputs: Map<String, Double> = emptyMap()
)

/**
 * Offline persistence for the Home "Continue" banner and Tools Vault saved scenarios via DataStore.
 */
class UserDataRepository(context: Context) {
    private val dataStore: DataStore<Preferences> = context.applicationContext.userDataStore
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()
    @Volatile
    private var lastWriteJob: Job? = null

    private val initialSnapshot = dataStore.readInitialSnapshot()

    private val _lastUsed = MutableStateFlow(readLastUsed(initialSnapshot))
    val lastUsed: StateFlow<RecentCalculation> = _lastUsed.asStateFlow()

    private val _savedScenarios = MutableStateFlow(readSavedScenarios(initialSnapshot))
    val savedScenarios: StateFlow<List<SavedScenario>> = _savedScenarios.asStateFlow()

    private val _selectedToolsTab = MutableStateFlow((initialSnapshot[KEY_TOOLS_TAB] ?: 0).coerceIn(0, 3))
    val selectedToolsTab: StateFlow<Int> = _selectedToolsTab.asStateFlow()

    fun setSelectedToolsTab(index: Int) {
        val clamped = index.coerceIn(0, 3)
        if (_selectedToolsTab.value == clamped) return
        _selectedToolsTab.value = clamped
        lastWriteJob = launchOrderedEdit(ioScope, writeMutex, dataStore) { prefs ->
            prefs[KEY_TOOLS_TAB] = clamped
        }
    }

    private fun readLastUsed(snapshot: Preferences): RecentCalculation {
        val route = snapshot[KEY_LAST_ROUTE] ?: return RecentCalculation()
        return RecentCalculation(
            route = route,
            calculatorName = snapshot[KEY_LAST_NAME] ?: "SIP",
            paramsSummary = snapshot[KEY_LAST_PARAMS] ?: DEFAULT_LAST_PARAMS,
            formattedValue = snapshot[KEY_LAST_VALUE] ?: DEFAULT_LAST_VALUE,
            secondarySummary = snapshot[KEY_LAST_SUB] ?: DEFAULT_LAST_SUB
        )
    }

    private fun readSavedScenarios(snapshot: Preferences): List<SavedScenario> {
        val raw = snapshot[KEY_VAULT] ?: return DEFAULT_SCENARIOS
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        SavedScenario(
                            id = obj.getString("id"),
                            route = obj.getString("route"),
                            title = obj.getString("title"),
                            summary = obj.getString("summary"),
                            resultFormatted = obj.getString("resultFormatted"),
                            inputs = parseScenarioInputs(obj.optJSONObject(KEY_JSON_INPUTS))
                        )
                    )
                }
            }
        } catch (_: Exception) {
            DEFAULT_SCENARIOS
        }
    }

    fun updateLastUsed(recent: RecentCalculation) {
        if (_lastUsed.value == recent) return
        _lastUsed.value = recent
        lastWriteJob = launchOrderedEdit(ioScope, writeMutex, dataStore) { prefs ->
            prefs[KEY_LAST_ROUTE] = recent.route
            prefs[KEY_LAST_NAME] = recent.calculatorName
            prefs[KEY_LAST_PARAMS] = recent.paramsSummary
            prefs[KEY_LAST_VALUE] = recent.formattedValue
            prefs[KEY_LAST_SUB] = recent.secondarySummary
        }
    }

    fun saveScenario(scenario: SavedScenario) {
        val updated = listOf(scenario) + _savedScenarios.value.filterNot { it.id == scenario.id }
        persistScenarios(updated.take(20))
    }

    fun removeScenario(id: String) {
        persistScenarios(_savedScenarios.value.filterNot { it.id == id })
    }

    fun resetDefaultScenarios() {
        persistScenarios(DEFAULT_SCENARIOS)
    }

    private fun persistScenarios(list: List<SavedScenario>) {
        _savedScenarios.value = list
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("route", item.route)
                    put("title", item.title)
                    put("summary", item.summary)
                    put("resultFormatted", item.resultFormatted)
                    val inputsJson = serializeScenarioInputs(item.inputs)
                    if (inputsJson != null) {
                        put(KEY_JSON_INPUTS, inputsJson)
                    }
                }
            )
        }
        val serialized = arr.toString()
        lastWriteJob = launchOrderedEdit(ioScope, writeMutex, dataStore) { prefs ->
            prefs[KEY_VAULT] = serialized
        }
    }

    internal suspend fun awaitPendingWrites() {
        lastWriteJob?.join()
    }

    private fun parseScenarioInputs(obj: JSONObject?): Map<String, Double> {
        if (obj == null || obj.length() == 0) return emptyMap()
        return buildMap {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val rawVal = obj.optDouble(key, Double.NaN)
                if (rawVal.isFinite()) {
                    put(key, rawVal)
                }
            }
        }
    }

    private fun serializeScenarioInputs(inputs: Map<String, Double>): JSONObject? {
        if (inputs.isEmpty()) return null
        val json = JSONObject()
        inputs.forEach { (key, value) ->
            if (value.isFinite()) {
                json.put(key, value)
            }
        }
        return if (json.length() > 0) json else null
    }

    companion object {
        const val PREFS_NAME = "calc_user_data"
        private val KEY_LAST_ROUTE = stringPreferencesKey("last_route")
        private val KEY_LAST_NAME = stringPreferencesKey("last_name")
        private val KEY_LAST_PARAMS = stringPreferencesKey("last_params")
        private val KEY_LAST_VALUE = stringPreferencesKey("last_value")
        private val KEY_LAST_SUB = stringPreferencesKey("last_sub")
        private val KEY_VAULT = stringPreferencesKey("saved_scenarios_json")
        private val KEY_TOOLS_TAB = intPreferencesKey("selected_tools_tab")
        private const val KEY_JSON_INPUTS = "inputs"
        const val DEFAULT_LAST_PARAMS = "₹10,000/mo · 15 yrs · 12%"
        const val DEFAULT_LAST_VALUE = "₹50.46 L"
        const val DEFAULT_LAST_SUB = "+₹32.46 L est. wealth gain"

        val DEFAULT_SCENARIOS = listOf(
            SavedScenario(
                id = "preset_sip",
                route = "sip",
                title = "Wealth SIP Plan",
                summary = "₹10,000/mo · 15 yrs @ 12%",
                resultFormatted = DEFAULT_LAST_VALUE,
                inputs = mapOf("monthly" to 10_000.0, "rate" to 12.0, "years" to 15.0)
            ),
            SavedScenario(
                id = "preset_home_loan",
                route = "home_loan_emi",
                title = "Dream Home EMI",
                summary = "₹50 L @ 8.5% · 20 yrs",
                resultFormatted = "₹43,391/mo",
                inputs = mapOf("principal" to 5_000_000.0, "rate" to 8.5, "years" to 20.0)
            ),
            SavedScenario(
                id = "preset_fire",
                route = "retirement",
                title = "FIRE Target @ 55",
                summary = "₹60,000/mo expense · 25x corpus",
                resultFormatted = "₹7.73 Cr",
                inputs = mapOf(
                    "age" to 28.0,
                    "retireAge" to 55.0,
                    "expense" to 60_000.0,
                    "inflation" to 6.0,
                    "rate" to 12.0
                )
            ),
            SavedScenario(
                id = "preset_tax",
                route = "income_tax",
                title = "FY26 Tax Check",
                summary = "₹18 L CTC · New vs Old",
                resultFormatted = "₹1.51 L",
                inputs = mapOf("income" to 1_800_000.0, "deductions" to 250_000.0)
            )
        )
    }
}
