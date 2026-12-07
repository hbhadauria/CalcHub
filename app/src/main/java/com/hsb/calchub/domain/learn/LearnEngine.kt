package com.hsb.calchub.domain.learn

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure-Kotlin gamification evaluation and aggregation engine mirroring CalcHub Web's `learnEngine.ts`.
 * Contains zero Android framework dependencies for fast deterministic JVM testing.
 */
object LearnEngine {

    private val FALLBACK_RANK = LearnRank(
        id = "curious_explorer",
        title = "Curious Explorer",
        minXp = 0,
        tagline = "Every wealth journey starts with asking how the math works."
    )

    fun extractMetricValue(
        metric: LearnMetricKey,
        primaryValue: Double,
        donutPrimary: Double = 0.0,
        donutSecondary: Double = 0.0
    ): Double {
        val raw = when (metric) {
            LearnMetricKey.PRIMARY -> primaryValue
            LearnMetricKey.DONUT_PRIMARY -> donutPrimary
            LearnMetricKey.DONUT_SECONDARY -> donutSecondary
        }
        return if (raw.isFinite()) raw else 0.0
    }

    fun evaluateMission(
        mission: LearnMission,
        primaryValue: Double,
        donutPrimary: Double = 0.0,
        donutSecondary: Double = 0.0
    ): MissionEvaluation {
        val current = extractMetricValue(
            metric = mission.target.metric,
            primaryValue = primaryValue,
            donutPrimary = donutPrimary,
            donutSecondary = donutSecondary
        )
        val targetVal = mission.target.value
        if (mission.target.op == MissionTargetOp.GTE) {
            val solved = current >= targetVal
            val pct = if (targetVal > 0.0) {
                ((current / targetVal) * 100.0).roundToInt().coerceIn(0, 100)
            } else {
                100
            }
            return MissionEvaluation(solved = solved, currentValue = current, progressPct = pct)
        }
        val solved = current <= targetVal
        if (solved) {
            return MissionEvaluation(solved = true, currentValue = current, progressPct = 100)
        }
        val ratio = if (current > 0.0) targetVal / current else 0.0
        val pct = (ratio * 100.0).roundToInt().coerceIn(4, 99)
        return MissionEvaluation(solved = false, currentValue = current, progressPct = pct)
    }

    fun gradeGuess(guess: LearnGuess, userGuess: Double): GuessGrading {
        val actual = guess.actualValue
        val safeGuess = if (userGuess.isFinite()) userGuess else guess.slider.defaultValue
        val denom = max(1.0, abs(actual))
        val errorPct = (abs(safeGuess - actual) / denom) * 100.0
        val accuracyPct = (100.0 - errorPct).roundToInt().coerceIn(0, 100)

        val grade = when {
            errorPct <= 5.0 -> GuessGrade.BULLSEYE
            errorPct <= max(5.0, guess.tolerancePct) -> GuessGrade.CLOSE
            else -> GuessGrade.SURPRISE
        }
        return GuessGrading(
            actualValue = actual,
            errorPct = errorPct,
            accuracyPct = accuracyPct,
            grade = grade,
            label = grade.label
        )
    }

    fun isPlaybookStepComplete(step: LearnPlaybookStep, progress: LearnProgress): Boolean =
        when (step.kind) {
            PlaybookStepKind.INSIGHT -> {
                val slug = LearnSlugMapper.routeToSlug(step.refId)
                progress.completedInsights.contains(slug) || progress.completedInsights.contains(step.refId)
            }
            PlaybookStepKind.MISSION -> progress.completedMissions.contains(step.refId)
            PlaybookStepKind.GUESS -> progress.completedGuesses.containsKey(step.refId)
            PlaybookStepKind.MYTH -> progress.answeredMyths.containsKey(step.refId)
        }

    fun getPlaybookProgress(playbook: LearnPlaybook, progress: LearnProgress): PlaybookProgress {
        val total = playbook.steps.size
        val completed = playbook.steps.count { isPlaybookStepComplete(it, progress) }
        return PlaybookProgress(
            completed = completed,
            total = total,
            done = total > 0 && completed >= total
        )
    }

    fun computeCategoryMastery(
        catalog: LearnCatalog,
        progress: LearnProgress
    ): List<CategoryMastery> {
        val insightsSet = progress.completedInsights.map(LearnSlugMapper::routeToSlug).toSet()
        val missionsSet = progress.completedMissions.toSet()

        return LearnCategory.entries.map { cat ->
            val catInsights = catalog.insights.filter { it.category == cat }
            val catMissions = catalog.missions.filter { it.category == cat }
            val catGuesses = catalog.guesses.filter { it.category == cat }
            val catMyths = catalog.myths.filter { it.category == cat }

            val total = catInsights.size + catMissions.size + catGuesses.size + catMyths.size
            val completed = catInsights.count { insightsSet.contains(it.calcSlug) } +
                catMissions.count { missionsSet.contains(it.id) } +
                catGuesses.count { progress.completedGuesses.containsKey(it.id) } +
                catMyths.count { progress.answeredMyths.containsKey(it.id) }

            val pct = if (total > 0) ((completed.toDouble() / total) * 100.0).roundToInt() else 0
            CategoryMastery(
                category = cat,
                label = cat.label,
                completed = completed,
                total = total,
                pct = pct.coerceIn(0, 100)
            )
        }
    }

    private data class XpTally(val done: Int, val earnedXp: Int, val maxXp: Int)

    private inline fun <T> tallyXp(
        items: List<T>,
        xpOf: (T) -> Int,
        isDone: (T) -> Boolean
    ): XpTally {
        var done = 0
        var earned = 0
        var max = 0
        for (item in items) {
            val xp = xpOf(item)
            max += xp
            if (isDone(item)) {
                earned += xp
                done += 1
            }
        }
        return XpTally(done, earned, max)
    }

    fun computeLearnSummary(catalog: LearnCatalog, progress: LearnProgress): LearnSummary {
        val insightsSet = progress.completedInsights.map(LearnSlugMapper::routeToSlug).toSet()
        val missionsSet = progress.completedMissions.toSet()

        val insights = tallyXp(catalog.insights, { it.xp }) { insightsSet.contains(it.calcSlug) }
        val missions = tallyXp(catalog.missions, { it.xp }) { missionsSet.contains(it.id) }
        val guesses = tallyXp(catalog.guesses, { it.xp }) { progress.completedGuesses.containsKey(it.id) }
        val myths = tallyXp(catalog.myths, { it.xp }) { progress.answeredMyths.containsKey(it.id) }
        val mythsCorrect = catalog.myths.count { progress.answeredMyths[it.id]?.correct == true }

        val insightsDone = insights.done
        val missionsDone = missions.done
        val guessesDone = guesses.done
        val mythsDone = myths.done
        val totalXp = insights.earnedXp + missions.earnedXp + guesses.earnedXp + myths.earnedXp
        val maxXp = insights.maxXp + missions.maxXp + guesses.maxXp + myths.maxXp

        val playbooksDone = catalog.playbooks.count { getPlaybookProgress(it, progress).done }
        val (rank, nextRank, rankProgressPct) = resolveRankProgress(catalog.ranks, totalXp)

        val medals = buildMedalStatuses(
            catalog = catalog,
            counts = mapOf(
                LearnMedalKind.INSIGHTS to insightsDone,
                LearnMedalKind.MYTHS_CORRECT to mythsCorrect,
                LearnMedalKind.GUESSES to guessesDone,
                LearnMedalKind.MISSIONS to missionsDone,
                LearnMedalKind.PLAYBOOKS to playbooksDone
            )
        )

        val totalItems = catalog.insights.size + catalog.missions.size + catalog.guesses.size + catalog.myths.size
        val doneItems = insightsDone + missionsDone + guessesDone + mythsDone
        val overallPct = if (totalItems > 0) ((doneItems.toDouble() / totalItems) * 100.0).roundToInt() else 0

        return LearnSummary(
            totalXp = totalXp,
            maxXp = maxXp,
            rank = rank,
            nextRank = nextRank,
            rankProgressPct = rankProgressPct,
            insightsDone = insightsDone,
            insightsTotal = catalog.insights.size,
            missionsDone = missionsDone,
            missionsTotal = catalog.missions.size,
            guessesDone = guessesDone,
            guessesTotal = catalog.guesses.size,
            mythsDone = mythsDone,
            mythsTotal = catalog.myths.size,
            mythsCorrect = mythsCorrect,
            playbooksDone = playbooksDone,
            playbooksTotal = catalog.playbooks.size,
            overallPct = overallPct.coerceIn(0, 100),
            medals = medals
        )
    }

    private fun resolveRankProgress(
        ranks: List<LearnRank>,
        totalXp: Int
    ): Triple<LearnRank, LearnRank?, Int> {
        val sorted = ranks.sortedBy { it.minXp }
        if (sorted.isEmpty()) return Triple(FALLBACK_RANK, null, 100)
        var current = sorted.first()
        var next: LearnRank? = null
        for (i in sorted.indices) {
            if (totalXp >= sorted[i].minXp) {
                current = sorted[i]
                next = sorted.getOrNull(i + 1)
            }
        }
        val pct = if (next != null) {
            val span = max(1, next.minXp - current.minXp)
            (((totalXp - current.minXp).toDouble() / span) * 100.0).roundToInt().coerceIn(0, 100)
        } else {
            100
        }
        return Triple(current, next, pct)
    }

    private fun buildMedalStatuses(
        catalog: LearnCatalog,
        counts: Map<LearnMedalKind, Int>
    ): List<UnlockedMedalStatus> = catalog.medals.map { medal ->
        val current = counts[medal.kind] ?: 0
        UnlockedMedalStatus(
            medal = medal,
            unlocked = current >= medal.threshold,
            current = current,
            threshold = medal.threshold
        )
    }

    fun findInsightForRoute(catalog: LearnCatalog, route: String): LearnInsight? {
        val slug = LearnSlugMapper.routeToSlug(route)
        return catalog.insights.firstOrNull { it.calcSlug == slug }
    }

    fun findMissionById(catalog: LearnCatalog, missionId: String?): LearnMission? =
        if (missionId.isNullOrBlank()) null else catalog.missions.firstOrNull { it.id == missionId }

    fun pickDailySpotlight(catalog: LearnCatalog, progress: LearnProgress): DailySpotlight? {
        val nextMyth = catalog.myths.firstOrNull { !progress.answeredMyths.containsKey(it.id) }
        if (nextMyth != null) {
            return DailySpotlight(
                kind = PlaybookStepKind.MYTH,
                id = nextMyth.id,
                category = nextMyth.category,
                label = "Quick Myth Check",
                prompt = nextMyth.hook,
                tab = LearnTab.MYTHS
            )
        }
        val nextGuess = catalog.guesses.firstOrNull { !progress.completedGuesses.containsKey(it.id) }
        if (nextGuess != null) {
            return DailySpotlight(
                kind = PlaybookStepKind.GUESS,
                id = nextGuess.id,
                category = nextGuess.category,
                label = "Guess First",
                prompt = nextGuess.prompt,
                tab = LearnTab.GUESSES
            )
        }
        val fallback = catalog.myths.firstOrNull() ?: return null
        return DailySpotlight(
            kind = PlaybookStepKind.MYTH,
            id = fallback.id,
            category = fallback.category,
            label = "Myth Replay",
            prompt = fallback.hook,
            tab = LearnTab.MYTHS
        )
    }
}
