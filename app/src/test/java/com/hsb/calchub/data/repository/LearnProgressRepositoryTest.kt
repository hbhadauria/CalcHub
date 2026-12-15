package com.hsb.calchub.data.repository

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.hsb.calchub.domain.learn.GuessGrade
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class LearnProgressRepositoryTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext<Application>()
        context.getSharedPreferences(LearnProgressRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun recordsAllProgressTypes_deduplicates_andPersistsAcrossReloads() {
        val repo = LearnProgressRepository(context)
        repo.markInsightCompleted("step_up_sip")
        repo.markInsightCompleted("step-up-sip")
        val missionId = "mission-sip-crore"
        val mythId = "myth-sip-double-time"
        val guessId = "guess-sip-20y"
        repo.markMissionCompleted(missionId)
        repo.markMissionCompleted(missionId)
        repo.recordGuess(guessId, 9_800_000.0, 98, GuessGrade.BULLSEYE)
        repo.recordMythAnswer(mythId, "myth", true)
        repo.dismissHomeSpotlight()
        runBlocking { repo.awaitPendingWrites() }

        val reloaded = LearnProgressRepository(context).progress.value
        assertEquals(listOf("step-up-sip"), reloaded.completedInsights)
        assertEquals(listOf(missionId), reloaded.completedMissions)
        assertEquals(98, reloaded.completedGuesses[guessId]?.accuracyPct)
        assertEquals(GuessGrade.BULLSEYE, reloaded.completedGuesses[guessId]?.grade)
        assertTrue(reloaded.answeredMyths[mythId]?.correct == true)
        assertTrue(reloaded.homeStripDismissed)

        repo.resetProgress()
        runBlocking { repo.awaitPendingWrites() }
        val afterReset = LearnProgressRepository(context).progress.value
        assertTrue(afterReset.completedInsights.isEmpty())
        assertTrue(afterReset.completedMissions.isEmpty())
        assertTrue(afterReset.completedGuesses.isEmpty())
        assertTrue(afterReset.answeredMyths.isEmpty())
        assertFalse(afterReset.homeStripDismissed)
    }

    @Test
    fun recoversGracefullyFromCorruptSharedPreferencesJson() {
        context.getSharedPreferences(LearnProgressRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("learn_progress_v1", "{not valid json!!!")
            .commit()

        val repo = LearnProgressRepository(context)
        assertTrue(repo.progress.value.completedInsights.isEmpty())
        assertFalse(repo.progress.value.homeStripDismissed)
    }
}
