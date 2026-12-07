package com.hsb.calchub.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hsb.calchub.R
import com.hsb.calchub.di.LocalAppContainer
import com.hsb.calchub.domain.learn.LearnEngine
import com.hsb.calchub.ui.theme.LocalCalcHubTokens

/**
 * Observes [LearnSessionStore] and applies any pending zero-typing preset for [calculatorId] once.
 */
@Composable
fun LearnPresetEffect(
    calculatorId: String,
    onApply: (Map<String, Double>) -> Unit
) {
    val sessionStore = LocalAppContainer.current.learnSessionStore
    val sessionState by sessionStore.state.collectAsStateWithLifecycle()
    val pending = sessionState.pendingPreset

    LaunchedEffect(calculatorId, pending?.nonce) {
        if (pending != null && pending.route == calculatorId) {
            onApply(pending.inputs)
            sessionStore.consumePreset(calculatorId, pending.nonce)
        }
    }
}

/**
 * Live Sandbox Mission HUD shown at the top of a calculator only when a mission targeting
 * [calculatorId] is active. Automatically marks the mission solved once [metrics] satisfy the goal.
 */
@Composable
fun ActiveMissionHudBanner(
    calculatorId: String,
    metrics: Pair<Double, Double>?,
    onBackToLearn: () -> Unit
) {
    val appContainer = LocalAppContainer.current
    val sessionStore = appContainer.learnSessionStore
    val progressRepo = appContainer.learnProgressRepository
    val sessionState by sessionStore.state.collectAsStateWithLifecycle()

    if (sessionState.activeMissionRoute != calculatorId) return
    val mission = remember(appContainer.learnCatalog, sessionState.activeMissionId) {
        LearnEngine.findMissionById(appContainer.learnCatalog, sessionState.activeMissionId)
    } ?: return

    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val primary = metrics?.first ?: 0.0
    val secondary = metrics?.second ?: 0.0
    val eval = remember(mission, primary, secondary) {
        LearnEngine.evaluateMission(
            mission = mission,
            primaryValue = primary,
            donutSecondary = secondary
        )
    }

    LaunchedEffect(mission.id, eval.solved) {
        if (eval.solved) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            progressRepo.markMissionCompleted(mission.id)
        }
    }

    val tokens = LocalCalcHubTokens.current
    val containerColor = if (eval.solved) tokens.gainBg else tokens.surfaceLowest
    val borderColor = if (eval.solved) tokens.gainInk else tokens.accentPrimary

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (eval.solved) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier
            ),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        color = containerColor,
        border = BorderStroke(1.5.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = null,
                        tint = if (eval.solved) tokens.gainInk else tokens.accentPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (eval.solved) {
                            stringResource(R.string.learn_mission_hud_solved, mission.xp)
                        } else {
                            stringResource(R.string.learn_mission_hud_badge)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (eval.solved) tokens.gainInk else tokens.accentPrimary
                    )
                }
                IconButton(
                    onClick = { sessionStore.clearActiveMission() }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.learn_mission_hud_close_cd),
                        tint = tokens.inkMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = mission.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = tokens.inkPrimary
            )
            Text(
                text = mission.goalLabel,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary
            )

            LinearProgressIndicator(
                progress = { eval.progressPct / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (eval.solved) tokens.gainInk else tokens.accentPrimary,
                trackColor = tokens.trackBg
            )

            if (eval.solved) {
                Text(
                    text = mission.takeaway,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkPrimary
                )
                Button(
                    onClick = {
                        sessionStore.clearActiveMission()
                        onBackToLearn()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.gainInk,
                        contentColor = tokens.onAccent
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.learn_mission_hud_back))
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            sessionStore.launchPreset(calculatorId, mission.hint.applyInputs)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(mission.hint.label)
                    }
                }
            }
        }
    }
}

/**
 * Low-intrusiveness 1-tap inline Aha! insight pill shown inside every calculator.
 * Tapping applies curated sliders with zero typing and unlocks local XP.
 */
@Composable
fun InlineAhaInsightCard(calculatorId: String) {
    val appContainer = LocalAppContainer.current
    val progressRepo = appContainer.learnProgressRepository
    val sessionStore = appContainer.learnSessionStore
    val progress by progressRepo.progress.collectAsStateWithLifecycle()

    val insight = remember(appContainer.learnCatalog, calculatorId) {
        LearnEngine.findInsightForRoute(appContainer.learnCatalog, calculatorId)
    } ?: return

    val unlocked = progress.completedInsights.contains(insight.calcSlug)
    val tokens = LocalCalcHubTokens.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        color = if (unlocked) tokens.gainBg else tokens.surfaceLowest,
        border = BorderStroke(
            1.dp,
            if (unlocked) tokens.gainInk.copy(alpha = 0.45f) else tokens.cardBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = if (unlocked) tokens.gainInk else tokens.accentPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.learn_aha_badge),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (unlocked) tokens.gainInk else tokens.accentPrimary
                    )
                }
                Text(
                    text = if (unlocked) {
                        stringResource(R.string.learn_aha_unlocked, insight.xp)
                    } else {
                        stringResource(R.string.learn_xp_plus, insight.xp)
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (unlocked) tokens.gainInk else tokens.inkMuted
                )
            }

            Text(
                text = insight.prompt,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = tokens.inkPrimary
            )

            AnimatedVisibility(visible = unlocked) {
                Text(
                    text = insight.takeaway,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
            }

            OutlinedButton(
                onClick = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    sessionStore.launchPreset(calculatorId, insight.applyInputs)
                    progressRepo.markInsightCompleted(insight.calcSlug)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(insight.actionLabel)
            }
        }
    }
}
