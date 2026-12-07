package com.hsb.calchub.domain.learn

enum class LearnCategory(val id: String, val label: String) {
    INVESTMENT("investment", "Investment"),
    LOAN("loan", "Loan"),
    TAX("tax", "Tax"),
    RETIREMENT("retirement", "Retirement"),
    TRADING("trading", "Trading"),
    OTHER("other", "Other");

    companion object {
        fun fromId(raw: String): LearnCategory =
            entries.firstOrNull { it.id == raw } ?: OTHER
    }
}

enum class LearnMetricKey(val id: String) {
    PRIMARY("primary"),
    DONUT_PRIMARY("donutPrimary"),
    DONUT_SECONDARY("donutSecondary");

    companion object {
        fun fromId(raw: String): LearnMetricKey =
            entries.firstOrNull { it.id == raw } ?: PRIMARY
    }
}

enum class PlaybookStepKind(val id: String) {
    MISSION("mission"),
    GUESS("guess"),
    MYTH("myth"),
    INSIGHT("insight");

    companion object {
        fun fromId(raw: String): PlaybookStepKind =
            entries.firstOrNull { it.id == raw } ?: INSIGHT
    }
}

enum class GuessGrade(val id: String, val label: String) {
    BULLSEYE("bullseye", "Bullseye Intuition!"),
    CLOSE("close", "Sharp Intuition!"),
    SURPRISE("surprise", "Compounding Surprise!");

    companion object {
        fun fromId(raw: String): GuessGrade? =
            entries.firstOrNull { it.id == raw }
    }
}

enum class LearnMedalKind(val id: String) {
    INSIGHTS("insights"),
    MYTHS_CORRECT("mythsCorrect"),
    GUESSES("guesses"),
    MISSIONS("missions"),
    PLAYBOOKS("playbooks");

    companion object {
        fun fromId(raw: String): LearnMedalKind =
            entries.firstOrNull { it.id == raw } ?: INSIGHTS
    }
}

enum class LearnTab(val label: String) {
    PLAYBOOKS("Playbooks"),
    GUESSES("Guess First"),
    MYTHS("Myth vs. Math"),
    MISSIONS("Missions")
}

enum class MissionFilter {
    ALL,
    TODO,
    SOLVED
}

enum class MissionTargetOp(val id: String) {
    GTE("gte"),
    LTE("lte");

    companion object {
        fun fromId(raw: String): MissionTargetOp =
            entries.firstOrNull { it.id == raw } ?: GTE
    }
}

enum class GuessUnit(val id: String) {
    CURRENCY("currency"),
    PERCENT("percent");

    companion object {
        fun fromId(raw: String): GuessUnit =
            entries.firstOrNull { it.id == raw } ?: CURRENCY
    }
}

enum class MythFormat(val id: String) {
    MYTH_FACT("myth_fact"),
    VERSUS("versus");

    companion object {
        fun fromId(raw: String): MythFormat =
            entries.firstOrNull { it.id == raw } ?: MYTH_FACT
    }
}

data class LearnRank(
    val id: String,
    val title: String,
    val minXp: Int,
    val tagline: String
)

data class LearnMedal(
    val id: String,
    val title: String,
    val description: String,
    val kind: LearnMedalKind,
    val threshold: Int
)

data class LearnPlaybookStep(
    val kind: PlaybookStepKind,
    val refId: String,
    val label: String
)

data class LearnPlaybook(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentCategory: LearnCategory,
    val estimatedMins: Int,
    val steps: List<LearnPlaybookStep>,
    val cheatSheet: List<String>
)

data class LearnGuessSnapPill(
    val label: String,
    val value: Double
)

data class LearnGuessSlider(
    val min: Double,
    val max: Double,
    val step: Double,
    val defaultValue: Double,
    val snapPills: List<LearnGuessSnapPill>
)

data class LearnGuess(
    val id: String,
    val category: LearnCategory,
    val calcSlug: String,
    val title: String,
    val prompt: String,
    val metric: LearnMetricKey,
    val unit: GuessUnit,
    val slider: LearnGuessSlider,
    val inputs: Map<String, Double>,
    val actualValue: Double,
    val tolerancePct: Double,
    val revealHeadline: String,
    val explanation: String,
    val xp: Int
)

data class LearnMythChoice(
    val id: String,
    val label: String,
    val sublabel: String
)

data class LearnMyth(
    val id: String,
    val category: LearnCategory,
    val calcSlug: String,
    val format: MythFormat,
    val hook: String,
    val choices: List<LearnMythChoice>,
    val correctChoiceId: String,
    val verdictTitle: String,
    val explanation: String,
    val proofInputs: Map<String, Double>,
    val xp: Int
)

data class LearnMissionTarget(
    val metric: LearnMetricKey,
    val op: MissionTargetOp,
    val value: Double
)

data class LearnMissionHint(
    val label: String,
    val applyInputs: Map<String, Double>
)

data class LearnMission(
    val id: String,
    val category: LearnCategory,
    val calcSlug: String,
    val title: String,
    val story: String,
    val goalLabel: String,
    val startInputs: Map<String, Double>,
    val focusFields: List<String>,
    val target: LearnMissionTarget,
    val hint: LearnMissionHint,
    val takeaway: String,
    val xp: Int
)

data class LearnInsight(
    val id: String,
    val calcSlug: String,
    val category: LearnCategory,
    val prompt: String,
    val actionLabel: String,
    val applyInputs: Map<String, Double>,
    val takeaway: String,
    val xp: Int
)

data class LearnCatalog(
    val schemaVersion: Int = 1,
    val ranks: List<LearnRank> = emptyList(),
    val medals: List<LearnMedal> = emptyList(),
    val playbooks: List<LearnPlaybook> = emptyList(),
    val guesses: List<LearnGuess> = emptyList(),
    val myths: List<LearnMyth> = emptyList(),
    val missions: List<LearnMission> = emptyList(),
    val insights: List<LearnInsight> = emptyList()
)

data class LearnMythRecord(
    val choiceId: String,
    val correct: Boolean
)

data class LearnGuessRecord(
    val guess: Double,
    val accuracyPct: Int,
    val grade: GuessGrade
)

data class LearnProgress(
    val completedInsights: List<String> = emptyList(),
    val completedMissions: List<String> = emptyList(),
    val answeredMyths: Map<String, LearnMythRecord> = emptyMap(),
    val completedGuesses: Map<String, LearnGuessRecord> = emptyMap(),
    val homeStripDismissed: Boolean = false
)

data class MissionEvaluation(
    val solved: Boolean,
    val currentValue: Double,
    val progressPct: Int
)

data class GuessGrading(
    val actualValue: Double,
    val errorPct: Double,
    val accuracyPct: Int,
    val grade: GuessGrade,
    val label: String
)

data class PlaybookProgress(
    val completed: Int,
    val total: Int,
    val done: Boolean
)

data class CategoryMastery(
    val category: LearnCategory,
    val label: String,
    val completed: Int,
    val total: Int,
    val pct: Int
)

data class UnlockedMedalStatus(
    val medal: LearnMedal,
    val unlocked: Boolean,
    val current: Int,
    val threshold: Int
)

data class LearnSummary(
    val totalXp: Int,
    val maxXp: Int,
    val rank: LearnRank,
    val nextRank: LearnRank?,
    val rankProgressPct: Int,
    val insightsDone: Int,
    val insightsTotal: Int,
    val missionsDone: Int,
    val missionsTotal: Int,
    val guessesDone: Int,
    val guessesTotal: Int,
    val mythsDone: Int,
    val mythsTotal: Int,
    val mythsCorrect: Int,
    val playbooksDone: Int,
    val playbooksTotal: Int,
    val overallPct: Int,
    val medals: List<UnlockedMedalStatus>
)

data class DailySpotlight(
    val kind: PlaybookStepKind,
    val id: String,
    val category: LearnCategory,
    val label: String,
    val prompt: String,
    val tab: LearnTab
)

object LearnSlugMapper {
    fun slugToRoute(slug: String): String = slug.trim().replace('-', '_')
    fun routeToSlug(route: String): String = route.trim().replace('_', '-')
}
