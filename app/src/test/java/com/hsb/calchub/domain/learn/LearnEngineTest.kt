package com.hsb.calchub.domain.learn

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LearnEngineTest {

    private fun sampleCatalog(): LearnCatalog {
        val ranks = listOf(
            LearnRank("curious_explorer", "Curious Explorer", 0, "Start"),
            LearnRank("compounding_scout", "Compounding Scout", 100, "Level 2")
        )
        val medals = listOf(
            LearnMedal("first-aha", "First Spark", "One insight", LearnMedalKind.INSIGHTS, 1),
            LearnMedal("quest-finisher", "Quest Finisher", "One playbook", LearnMedalKind.PLAYBOOKS, 1)
        )
        val insights = listOf(
            LearnInsight("aha-sip", "sip", LearnCategory.INVESTMENT, "Prompt", "Try", mapOf("years" to 20.0), "Takeaway", 10),
            LearnInsight("aha-emi", "emi", LearnCategory.LOAN, "Prompt", "Try", mapOf("years" to 10.0), "Takeaway", 10)
        )
        val missions = listOf(
            LearnMission(
                id = "m-sip",
                category = LearnCategory.INVESTMENT,
                calcSlug = "sip",
                title = "Cross 1Cr",
                story = "Story",
                goalLabel = "Goal",
                startInputs = mapOf("monthly" to 10_000.0),
                focusFields = listOf("monthly"),
                target = LearnMissionTarget(LearnMetricKey.PRIMARY, MissionTargetOp.GTE, 10_000_000.0),
                hint = LearnMissionHint("Hint", mapOf("monthly" to 15_000.0)),
                takeaway = "Done",
                xp = 30
            ),
            LearnMission(
                id = "m-tax",
                category = LearnCategory.TAX,
                calcSlug = "income-tax",
                title = "Lower Tax",
                story = "Story",
                goalLabel = "Goal",
                startInputs = mapOf("income" to 1_800_000.0),
                focusFields = listOf("deductions"),
                target = LearnMissionTarget(LearnMetricKey.PRIMARY, MissionTargetOp.LTE, 135_000.0),
                hint = LearnMissionHint("Hint", mapOf("deductions" to 750_000.0)),
                takeaway = "Done",
                xp = 30
            )
        )
        val guesses = listOf(
            LearnGuess(
                id = "g-sip",
                category = LearnCategory.INVESTMENT,
                calcSlug = "sip",
                title = "Guess SIP",
                prompt = "Prompt",
                metric = LearnMetricKey.PRIMARY,
                unit = GuessUnit.CURRENCY,
                slider = LearnGuessSlider(1_000_000.0, 15_000_000.0, 250_000.0, 5_000_000.0, emptyList()),
                inputs = mapOf("monthly" to 10_000.0),
                actualValue = 10_000_000.0,
                tolerancePct = 12.0,
                revealHeadline = "1 Cr",
                explanation = "Exp",
                xp = 25
            )
        )
        val myths = listOf(
            LearnMyth(
                id = "my-sip",
                category = LearnCategory.INVESTMENT,
                calcSlug = "sip",
                format = MythFormat.MYTH_FACT,
                hook = "Hook",
                choices = listOf(
                    LearnMythChoice("myth", "Myth", "Sub"),
                    LearnMythChoice("fact", "Fact", "Sub")
                ),
                correctChoiceId = "myth",
                verdictTitle = "Busted",
                explanation = "Exp",
                proofInputs = mapOf("years" to 20.0),
                xp = 15
            )
        )
        val playbooks = listOf(
            LearnPlaybook(
                id = "pb-1",
                title = "Starter",
                subtitle = "Sub",
                accentCategory = LearnCategory.INVESTMENT,
                estimatedMins = 3,
                steps = listOf(
                    LearnPlaybookStep(PlaybookStepKind.INSIGHT, "sip", "Step 1"),
                    LearnPlaybookStep(PlaybookStepKind.MISSION, "m-sip", "Step 2")
                ),
                cheatSheet = listOf("Tip 1")
            )
        )
        return LearnCatalog(
            schemaVersion = 1,
            ranks = ranks,
            medals = medals,
            playbooks = playbooks,
            guesses = guesses,
            myths = myths,
            missions = missions,
            insights = insights
        )
    }

    @Test
    fun evaluateMission_handlesGteLteAndNonFiniteInputs() {
        val catalog = sampleCatalog()
        val gteMission = catalog.missions[0]
        val lteMission = catalog.missions[1]

        assertFalse(LearnEngine.evaluateMission(gteMission, 5_000_000.0).solved)
        assertEquals(50, LearnEngine.evaluateMission(gteMission, 5_000_000.0).progressPct)
        assertTrue(LearnEngine.evaluateMission(gteMission, 10_500_000.0).solved)
        assertEquals(100, LearnEngine.evaluateMission(gteMission, 10_500_000.0).progressPct)
        assertEquals(0, LearnEngine.evaluateMission(gteMission, Double.NaN).progressPct)

        assertFalse(LearnEngine.evaluateMission(lteMission, 180_000.0).solved)
        assertTrue(LearnEngine.evaluateMission(lteMission, 132_600.0).solved)
        assertEquals(100, LearnEngine.evaluateMission(lteMission, 132_600.0).progressPct)
    }

    @Test
    fun gradeGuess_assignsBullseyeCloseAndSurprise() {
        val guess = sampleCatalog().guesses.first()
        assertEquals(GuessGrade.BULLSEYE, LearnEngine.gradeGuess(guess, 9_700_000.0).grade)
        assertEquals(GuessGrade.CLOSE, LearnEngine.gradeGuess(guess, 9_000_000.0).grade)
        assertEquals(GuessGrade.SURPRISE, LearnEngine.gradeGuess(guess, 3_000_000.0).grade)
        assertEquals(GuessGrade.SURPRISE, LearnEngine.gradeGuess(guess, Double.NaN).grade)
    }

    @Test
    fun computeSummaryAndMastery_aggregatesXpRanksMedalsAndPlaybooks() {
        val catalog = sampleCatalog()
        val progress = LearnProgress(
            completedInsights = listOf("sip"),
            completedMissions = listOf("m-sip"),
            answeredMyths = mapOf("my-sip" to LearnMythRecord("myth", true)),
            completedGuesses = mapOf("g-sip" to LearnGuessRecord(9_800_000.0, 98, GuessGrade.BULLSEYE))
        )

        val summary = LearnEngine.computeLearnSummary(catalog, progress)
        assertEquals(80, summary.totalXp)
        assertEquals(120, summary.maxXp)
        assertEquals("Curious Explorer", summary.rank.title)
        assertEquals("Compounding Scout", summary.nextRank?.title)
        assertEquals(80, summary.rankProgressPct)
        assertEquals(1, summary.playbooksDone)
        assertTrue(summary.medals.first { it.medal.id == "first-aha" }.unlocked)
        assertTrue(summary.medals.first { it.medal.id == "quest-finisher" }.unlocked)

        val mastery = LearnEngine.computeCategoryMastery(catalog, progress)
        val inv = mastery.first { it.category == LearnCategory.INVESTMENT }
        assertEquals(4, inv.completed)
        assertEquals(4, inv.total)
        assertEquals(100, inv.pct)
    }

    @Test
    fun findInsightForRoute_normalizesUnderscoreRoutesToSlugs() {
        val catalog = sampleCatalog()
        assertNotNull(LearnEngine.findInsightForRoute(catalog, "sip"))
        assertEquals("sip", LearnSlugMapper.slugToRoute("sip"))
        assertEquals("step_up_sip", LearnSlugMapper.slugToRoute("step-up-sip"))
        assertEquals("step-up-sip", LearnSlugMapper.routeToSlug("step_up_sip"))
    }
}
