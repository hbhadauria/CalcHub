package com.hsb.calchub.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.hsb.calchub.domain.learn.GuessGrade
import com.hsb.calchub.domain.learn.LearnGuessRecord
import com.hsb.calchub.domain.learn.LearnMythRecord
import com.hsb.calchub.domain.learn.LearnProgress
import com.hsb.calchub.domain.learn.LearnSlugMapper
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
import kotlin.math.roundToInt

/**
 * Strictly offline Jetpack DataStore persistence for CalcHub Learn Lab progress.
 * Gracefully recovers to defaults on corrupt or malformed stored JSON.
 */
class LearnProgressRepository(context: Context) {

    private val dataStore: DataStore<Preferences> = context.applicationContext.learnProgressDataStore
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()
    @Volatile
    private var lastWriteJob: Job? = null

    private val _progress = MutableStateFlow(readProgress())
    val progress: StateFlow<LearnProgress> = _progress.asStateFlow()

    fun markInsightCompleted(routeOrSlug: String) {
        val slug = LearnSlugMapper.routeToSlug(routeOrSlug)
        if (slug.isBlank()) return
        val current = _progress.value
        if (current.completedInsights.contains(slug)) return
        updateProgress(current.copy(completedInsights = current.completedInsights + slug))
    }

    fun markMissionCompleted(missionId: String) {
        if (missionId.isBlank()) return
        val current = _progress.value
        if (current.completedMissions.contains(missionId)) return
        updateProgress(current.copy(completedMissions = current.completedMissions + missionId))
    }

    fun recordGuess(
        guessId: String,
        guessValue: Double,
        accuracyPct: Int,
        grade: GuessGrade
    ) {
        if (guessId.isBlank() || !guessValue.isFinite()) return
        val clampedAccuracy = accuracyPct.coerceIn(0, 100)
        val current = _progress.value
        val updatedGuesses = current.completedGuesses.toMutableMap()
        updatedGuesses[guessId] = LearnGuessRecord(
            guess = guessValue,
            accuracyPct = clampedAccuracy,
            grade = grade
        )
        updateProgress(current.copy(completedGuesses = updatedGuesses))
    }

    fun recordMythAnswer(
        mythId: String,
        choiceId: String,
        correct: Boolean
    ) {
        if (mythId.isBlank() || choiceId.isBlank()) return
        val current = _progress.value
        val updatedMyths = current.answeredMyths.toMutableMap()
        updatedMyths[mythId] = LearnMythRecord(choiceId = choiceId, correct = correct)
        updateProgress(current.copy(answeredMyths = updatedMyths))
    }

    fun dismissHomeSpotlight() {
        val current = _progress.value
        if (current.homeStripDismissed) return
        updateProgress(current.copy(homeStripDismissed = true))
    }

    fun resetProgress() {
        updateProgress(LearnProgress())
    }

    fun reloadFromPrefs() {
        _progress.value = readProgress()
    }

    internal suspend fun awaitPendingWrites() {
        lastWriteJob?.join()
    }

    private fun updateProgress(next: LearnProgress) {
        _progress.value = next
        persistProgress(next)
    }

    private fun readProgress(): LearnProgress {
        val raw = dataStore.readInitialSnapshot()[KEY_PROGRESS_JSON] ?: return LearnProgress()
        return runCatching {
            val root = JSONObject(raw)
            LearnProgress(
                completedInsights = parseUniqueStrings(root.optJSONArray("completedInsights")),
                completedMissions = parseUniqueStrings(root.optJSONArray("completedMissions")),
                answeredMyths = parseMythsMap(root.optJSONObject("answeredMyths")),
                completedGuesses = parseGuessesMap(root.optJSONObject("completedGuesses")),
                homeStripDismissed = root.optBoolean("homeStripDismissed", false)
            )
        }.getOrElse { LearnProgress() }
    }

    private fun persistProgress(progress: LearnProgress) {
        val root = JSONObject().apply {
            put("completedInsights", JSONArray(progress.completedInsights.distinct()))
            put("completedMissions", JSONArray(progress.completedMissions.distinct()))
            put(
                "answeredMyths",
                JSONObject().apply {
                    progress.answeredMyths.forEach { (id, rec) ->
                        put(
                            id,
                            JSONObject().apply {
                                put("choiceId", rec.choiceId)
                                put(KEY_CORRECT, rec.correct)
                            }
                        )
                    }
                }
            )
            put(
                "completedGuesses",
                JSONObject().apply {
                    progress.completedGuesses.forEach { (id, rec) ->
                        put(
                            id,
                            JSONObject().apply {
                                put("guess", rec.guess)
                                put("accuracyPct", rec.accuracyPct)
                                put("grade", rec.grade.id)
                            }
                        )
                    }
                }
            )
            put("homeStripDismissed", progress.homeStripDismissed)
        }
        val serialized = root.toString()
        lastWriteJob = launchOrderedEdit(ioScope, writeMutex, dataStore) { prefs ->
            prefs[KEY_PROGRESS_JSON] = serialized
        }
    }

    private fun parseUniqueStrings(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val seen = linkedSetOf<String>()
        for (i in 0 until arr.length()) {
            val v = arr.optString(i, "").trim()
            if (v.isNotEmpty()) seen.add(v)
        }
        return seen.toList()
    }

    private fun parseMythsMap(obj: JSONObject?): Map<String, LearnMythRecord> {
        if (obj == null) return emptyMap()
        val out = linkedMapOf<String, LearnMythRecord>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val id = keys.next()
            val item = obj.optJSONObject(id) ?: continue
            val choiceId = item.optString("choiceId", "")
            if (choiceId.isNotBlank() && item.has(KEY_CORRECT)) {
                out[id] = LearnMythRecord(choiceId = choiceId, correct = item.optBoolean(KEY_CORRECT))
            }
        }
        return out
    }

    private fun parseGuessesMap(obj: JSONObject?): Map<String, LearnGuessRecord> {
        if (obj == null) return emptyMap()
        val out = linkedMapOf<String, LearnGuessRecord>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val id = keys.next()
            val item = obj.optJSONObject(id) ?: continue
            val guess = item.optDouble("guess", Double.NaN)
            val acc = item.optDouble("accuracyPct", Double.NaN)
            val grade = GuessGrade.fromId(item.optString("grade", ""))
            if (guess.isFinite() && acc.isFinite() && grade != null) {
                out[id] = LearnGuessRecord(
                    guess = guess,
                    accuracyPct = acc.roundToInt().coerceIn(0, 100),
                    grade = grade
                )
            }
        }
        return out
    }

    companion object {
        const val PREFS_NAME = "calc_learn_progress"
        private val KEY_PROGRESS_JSON = stringPreferencesKey("learn_progress_v1")
        private const val KEY_CORRECT = "correct"
    }
}
