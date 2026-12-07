package com.hsb.calchub.data.learn

import android.content.Context
import com.hsb.calchub.domain.learn.GuessUnit
import com.hsb.calchub.domain.learn.LearnCatalog
import com.hsb.calchub.domain.learn.LearnCategory
import com.hsb.calchub.domain.learn.LearnGuess
import com.hsb.calchub.domain.learn.LearnGuessSlider
import com.hsb.calchub.domain.learn.LearnGuessSnapPill
import com.hsb.calchub.domain.learn.LearnInsight
import com.hsb.calchub.domain.learn.LearnMedal
import com.hsb.calchub.domain.learn.LearnMedalKind
import com.hsb.calchub.domain.learn.LearnMetricKey
import com.hsb.calchub.domain.learn.LearnMission
import com.hsb.calchub.domain.learn.LearnMissionHint
import com.hsb.calchub.domain.learn.LearnMissionTarget
import com.hsb.calchub.domain.learn.LearnMyth
import com.hsb.calchub.domain.learn.LearnMythChoice
import com.hsb.calchub.domain.learn.LearnPlaybook
import com.hsb.calchub.domain.learn.LearnPlaybookStep
import com.hsb.calchub.domain.learn.LearnRank
import com.hsb.calchub.domain.learn.MissionTargetOp
import com.hsb.calchub.domain.learn.MythFormat
import com.hsb.calchub.domain.learn.PlaybookStepKind
import org.json.JSONArray
import org.json.JSONObject

/**
 * Loads and parses the cross-platform `assets/learn.json` curriculum cleanly using `org.json`.
 * Returns an empty [LearnCatalog] on missing or malformed input instead of crashing.
 */
object LearnCatalogLoader {

    private const val ASSET_NAME = "learn.json"
    private const val KEY_TITLE = "title"
    private const val KEY_LABEL = "label"
    private const val KEY_CATEGORY = "category"
    private const val KEY_CALC_SLUG = "calcSlug"

    fun loadFromAssets(context: Context): LearnCatalog = runCatching {
        val raw = context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
        parseJson(raw)
    }.getOrElse { LearnCatalog() }

    fun parseJson(rawJson: String): LearnCatalog = runCatching {
        val root = JSONObject(rawJson)
        LearnCatalog(
            schemaVersion = root.optInt("schemaVersion", 1),
            ranks = parseRanks(root.optJSONArray("ranks")),
            medals = parseMedals(root.optJSONArray("medals")),
            playbooks = parsePlaybooks(root.optJSONArray("playbooks")),
            guesses = parseGuesses(root.optJSONArray("guesses")),
            myths = parseMyths(root.optJSONArray("myths")),
            missions = parseMissions(root.optJSONArray("missions")),
            insights = parseInsights(root.optJSONArray("insights"))
        )
    }.getOrElse { LearnCatalog() }

    private fun parseRanks(arr: JSONArray?): List<LearnRank> = mapObjects(arr) { obj ->
        LearnRank(
            id = obj.getString("id"),
            title = obj.getString(KEY_TITLE),
            minXp = obj.optInt("minXp", 0),
            tagline = obj.optString("tagline")
        )
    }

    private fun parseMedals(arr: JSONArray?): List<LearnMedal> = mapObjects(arr) { obj ->
        val rule = obj.getJSONObject("rule")
        LearnMedal(
            id = obj.getString("id"),
            title = obj.getString(KEY_TITLE),
            description = obj.optString("description"),
            kind = LearnMedalKind.fromId(rule.optString("kind")),
            threshold = rule.optInt("threshold", 1)
        )
    }

    private fun parsePlaybooks(arr: JSONArray?): List<LearnPlaybook> = mapObjects(arr) { obj ->
        val steps = mapObjects(obj.optJSONArray("steps")) { st ->
            LearnPlaybookStep(
                kind = PlaybookStepKind.fromId(st.getString("kind")),
                refId = st.getString("refId"),
                label = st.getString(KEY_LABEL)
            )
        }
        val tips = mapStrings(obj.optJSONArray("cheatSheet"))
        LearnPlaybook(
            id = obj.getString("id"),
            title = obj.getString(KEY_TITLE),
            subtitle = obj.optString("subtitle"),
            accentCategory = LearnCategory.fromId(obj.optString("accentCategory")),
            estimatedMins = obj.optInt("estimatedMins", 3),
            steps = steps,
            cheatSheet = tips
        )
    }

    private fun parseGuesses(arr: JSONArray?): List<LearnGuess> = mapObjects(arr) { obj ->
        val sliderObj = obj.getJSONObject("slider")
        val snapPills = mapObjects(sliderObj.optJSONArray("snapPills")) { pill ->
            LearnGuessSnapPill(
                label = pill.getString(KEY_LABEL),
                value = pill.getDouble("value")
            )
        }
        LearnGuess(
            id = obj.getString("id"),
            category = LearnCategory.fromId(obj.optString(KEY_CATEGORY)),
            calcSlug = obj.getString(KEY_CALC_SLUG),
            title = obj.getString(KEY_TITLE),
            prompt = obj.getString("prompt"),
            metric = LearnMetricKey.fromId(obj.optString("metric")),
            unit = GuessUnit.fromId(obj.optString("unit")),
            slider = LearnGuessSlider(
                min = sliderObj.getDouble("min"),
                max = sliderObj.getDouble("max"),
                step = sliderObj.getDouble("step"),
                defaultValue = sliderObj.getDouble("defaultValue"),
                snapPills = snapPills
            ),
            inputs = parseNumberMap(obj.optJSONObject("inputs")),
            actualValue = obj.getDouble("actualValue"),
            tolerancePct = obj.optDouble("tolerancePct", 10.0),
            revealHeadline = obj.optString("revealHeadline"),
            explanation = obj.optString("explanation"),
            xp = obj.optInt("xp", 25)
        )
    }

    private fun parseMyths(arr: JSONArray?): List<LearnMyth> = mapObjects(arr) { obj ->
        val choices = mapObjects(obj.optJSONArray("choices")) { ch ->
            LearnMythChoice(
                id = ch.getString("id"),
                label = ch.getString(KEY_LABEL),
                sublabel = ch.optString("sublabel")
            )
        }
        LearnMyth(
            id = obj.getString("id"),
            category = LearnCategory.fromId(obj.optString(KEY_CATEGORY)),
            calcSlug = obj.getString(KEY_CALC_SLUG),
            format = MythFormat.fromId(obj.optString("format")),
            hook = obj.getString("hook"),
            choices = choices,
            correctChoiceId = obj.getString("correctChoiceId"),
            verdictTitle = obj.optString("verdictTitle"),
            explanation = obj.optString("explanation"),
            proofInputs = parseNumberMap(obj.optJSONObject("proofInputs")),
            xp = obj.optInt("xp", 15)
        )
    }

    private fun parseMissions(arr: JSONArray?): List<LearnMission> = mapObjects(arr) { obj ->
        val targetObj = obj.getJSONObject("target")
        val hintObj = obj.getJSONObject("hint")
        LearnMission(
            id = obj.getString("id"),
            category = LearnCategory.fromId(obj.optString(KEY_CATEGORY)),
            calcSlug = obj.getString(KEY_CALC_SLUG),
            title = obj.getString(KEY_TITLE),
            story = obj.optString("story"),
            goalLabel = obj.optString("goalLabel"),
            startInputs = parseNumberMap(obj.optJSONObject("startInputs")),
            focusFields = mapStrings(obj.optJSONArray("focusFields")),
            target = LearnMissionTarget(
                metric = LearnMetricKey.fromId(targetObj.optString("metric")),
                op = MissionTargetOp.fromId(targetObj.optString("op")),
                value = targetObj.getDouble("value")
            ),
            hint = LearnMissionHint(
                label = hintObj.optString(KEY_LABEL),
                applyInputs = parseNumberMap(hintObj.optJSONObject("applyInputs"))
            ),
            takeaway = obj.optString("takeaway"),
            xp = obj.optInt("xp", 30)
        )
    }

    private fun parseInsights(arr: JSONArray?): List<LearnInsight> = mapObjects(arr) { obj ->
        LearnInsight(
            id = obj.getString("id"),
            calcSlug = obj.getString(KEY_CALC_SLUG),
            category = LearnCategory.fromId(obj.optString(KEY_CATEGORY)),
            prompt = obj.optString("prompt"),
            actionLabel = obj.optString("actionLabel"),
            applyInputs = parseNumberMap(obj.optJSONObject("applyInputs")),
            takeaway = obj.optString("takeaway"),
            xp = obj.optInt("xp", 10)
        )
    }

    private fun parseNumberMap(obj: JSONObject?): Map<String, Double> {
        if (obj == null) return emptyMap()
        val out = linkedMapOf<String, Double>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = obj.optDouble(key, Double.NaN)
            if (value.isFinite()) {
                out[key] = value
            }
        }
        return out
    }

    private fun mapStrings(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i, "")
                if (item.isNotBlank()) add(item)
            }
        }
    }

    private inline fun <T> mapObjects(arr: JSONArray?, mapper: (JSONObject) -> T): List<T> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(mapper(obj))
            }
        }
    }
}
