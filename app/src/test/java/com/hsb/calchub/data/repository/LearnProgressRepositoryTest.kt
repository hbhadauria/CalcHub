package com.hsb.calchub.data.repository

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.hsb.calchub.domain.learn.GuessGrade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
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
        repo.markMissionCompleted("mission-sip-crore")
        repo.markMissionCompleted("mission-sip-crore")
        repo.recordGuess("guess-sip-20y", 9_800_000.0, 98, GuessGrade.BULLSEYE)
        repo.recordMythAnswer("myth-sip-double-time", "myth", true)
        repo.dismissHomeSpotlight()

        val reloaded = LearnProgressRepository(context).progress.value
        assertEquals(listOf("step-up-sip"), reloaded.completedInsights)
        assertEquals(listOf("mission-sip-crore"), reloaded.completedMissions)
        assertEquals(98, reloaded.completedGuesses["guess-sip-20y"]?.accuracyPct)
        assertEquals(GuessGrade.BULLSEYE, reloaded.completedGuesses["guess-sip-20y"]?.grade)
        assertTrue(reloaded.answeredMyths["myth-sip-double-time"]?.correct == true)
        assertTrue(reloaded.homeStripDismissed)

        repo.resetProgress()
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
