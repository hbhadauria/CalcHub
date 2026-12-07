package com.hsb.calchub.data.learn

import com.hsb.calchub.domain.learn.LearnCategory
import com.hsb.calchub.domain.learn.LearnMetricKey
import com.hsb.calchub.domain.learn.LearnMission
import com.hsb.calchub.domain.learn.LearnMissionHint
import com.hsb.calchub.domain.learn.LearnMissionTarget
import com.hsb.calchub.domain.learn.LearnTab
import com.hsb.calchub.domain.learn.MissionTargetOp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LearnSessionStoreTest {

    @Test
    fun launchMissionAndPreset_normalizesSlugAndConsumesByMatchingNonce() {
        val store = LearnSessionStore()
        val mission = LearnMission(
            id = "mission-stepup-boost",
            category = LearnCategory.INVESTMENT,
            calcSlug = "step-up-sip",
            title = "Unlock Step-Up Magic",
            story = "Story",
            goalLabel = "Goal",
            startInputs = mapOf("monthly" to 10_000.0, "stepUp" to 0.0),
            focusFields = listOf("stepUp"),
            target = LearnMissionTarget(LearnMetricKey.PRIMARY, MissionTargetOp.GTE, 10_000_000.0),
            hint = LearnMissionHint("Hint", mapOf("stepUp" to 15.0)),
            takeaway = "Takeaway",
            xp = 30
        )

        store.launchMission(mission)
        val afterMission = store.state.value
        assertEquals("mission-stepup-boost", afterMission.activeMissionId)
        assertEquals("step_up_sip", afterMission.activeMissionRoute)
        val missionPreset = afterMission.pendingPreset!!
        assertEquals("step_up_sip", missionPreset.route)
        assertEquals(mapOf("monthly" to 10_000.0, "stepUp" to 0.0), missionPreset.inputs)

        // Mismatched route or nonce does not consume preset
        store.consumePreset("sip", missionPreset.nonce)
        store.consumePreset("step_up_sip", missionPreset.nonce + 99L)
        assertEquals(missionPreset, store.state.value.pendingPreset)

        // Matching route and nonce clears pending preset while keeping active mission HUD open
        store.consumePreset("step_up_sip", missionPreset.nonce)
        assertNull(store.state.value.pendingPreset)
        assertEquals("mission-stepup-boost", store.state.value.activeMissionId)

        // Launching a second preset generates a strictly higher nonce
        store.launchPreset("income-tax", mapOf("income" to 1_200_000.0))
        val secondPreset = store.state.value.pendingPreset!!
        assertEquals("income_tax", secondPreset.route)
        assertTrue(secondPreset.nonce > missionPreset.nonce)

        store.clearActiveMission()
        assertNull(store.state.value.activeMissionId)
        assertNull(store.state.value.activeMissionRoute)
        // Idempotent clear when no mission active
        store.clearActiveMission()
        assertNull(store.state.value.activeMissionId)
    }

    @Test
    fun requestLearnTarget_tracksAndConsumesTargetByNonce() {
        val store = LearnSessionStore()
        store.requestLearnTarget(LearnTab.MYTHS, "myth-sip-double-time")
        val target = store.state.value.pendingLearnTarget!!
        assertEquals(LearnTab.MYTHS, target.tab)
        assertEquals("myth-sip-double-time", target.itemId)

        store.consumeLearnTarget(target.nonce + 1L)
        assertEquals(target, store.state.value.pendingLearnTarget)

        store.consumeLearnTarget(target.nonce)
        assertNull(store.state.value.pendingLearnTarget)
        // Idempotent consume when nothing pending
        store.consumeLearnTarget(target.nonce)
        assertNull(store.state.value.pendingLearnTarget)
    }
}
