package com.hsb.calchub.data.learn

import androidx.compose.runtime.Immutable
import com.hsb.calchub.domain.learn.LearnMission
import com.hsb.calchub.domain.learn.LearnSlugMapper
import com.hsb.calchub.domain.learn.LearnTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

@Immutable
data class PendingLearnPreset(
    val route: String,
    val inputs: Map<String, Double>,
    val nonce: Long
)

@Immutable
data class LearnTargetRequest(
    val tab: LearnTab,
    val itemId: String? = null,
    val nonce: Long
)

@Immutable
data class LearnSessionState(
    val activeMissionId: String? = null,
    val activeMissionRoute: String? = null,
    val pendingPreset: PendingLearnPreset? = null,
    val pendingLearnTarget: LearnTargetRequest? = null
)

/**
 * In-memory reactive session bridge between [LearnScreen], [HomeScreen], and the 42 calculators.
 */
class LearnSessionStore {

    private val nonceGen = AtomicLong(1L)
    private val _state = MutableStateFlow(LearnSessionState())
    val state: StateFlow<LearnSessionState> = _state.asStateFlow()

    fun launchMission(mission: LearnMission) {
        val route = LearnSlugMapper.slugToRoute(mission.calcSlug)
        _state.value = _state.value.copy(
            activeMissionId = mission.id,
            activeMissionRoute = route,
            pendingPreset = PendingLearnPreset(
                route = route,
                inputs = mission.startInputs,
                nonce = nonceGen.getAndIncrement()
            )
        )
    }

    fun launchPreset(routeOrSlug: String, inputs: Map<String, Double>) {
        val route = LearnSlugMapper.slugToRoute(routeOrSlug)
        _state.value = _state.value.copy(
            pendingPreset = PendingLearnPreset(
                route = route,
                inputs = inputs,
                nonce = nonceGen.getAndIncrement()
            )
        )
    }

    fun consumePreset(route: String, nonce: Long) {
        val pending = _state.value.pendingPreset ?: return
        if (pending.route == route && pending.nonce == nonce) {
            _state.value = _state.value.copy(pendingPreset = null)
        }
    }

    fun clearActiveMission() {
        if (_state.value.activeMissionId == null) return
        _state.value = _state.value.copy(activeMissionId = null, activeMissionRoute = null)
    }

    fun requestLearnTarget(tab: LearnTab, itemId: String? = null) {
        _state.value = _state.value.copy(
            pendingLearnTarget = LearnTargetRequest(
                tab = tab,
                itemId = itemId,
                nonce = nonceGen.getAndIncrement()
            )
        )
    }

    fun consumeLearnTarget(nonce: Long) {
        val target = _state.value.pendingLearnTarget ?: return
        if (target.nonce == nonce) {
            _state.value = _state.value.copy(pendingLearnTarget = null)
        }
    }
}
