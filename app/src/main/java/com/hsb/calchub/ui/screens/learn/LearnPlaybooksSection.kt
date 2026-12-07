package com.hsb.calchub.ui.screens.learn

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hsb.calchub.R
import com.hsb.calchub.domain.learn.LearnEngine
import com.hsb.calchub.domain.learn.LearnPlaybook
import com.hsb.calchub.domain.learn.LearnPlaybookStep
import com.hsb.calchub.domain.learn.LearnProgress
import com.hsb.calchub.domain.learn.PlaybookStepKind
import com.hsb.calchub.ui.components.CalcHubCard
import com.hsb.calchub.ui.theme.LocalCalcHubTokens

@Composable
fun LearnPlaybooksSection(
    playbooks: List<LearnPlaybook>,
    progress: LearnProgress,
    onStepClick: (LearnPlaybookStep) -> Unit
) {
    val tokens = LocalCalcHubTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        playbooks.forEach { playbook ->
            val stats = LearnEngine.getPlaybookProgress(playbook, progress)
            val pct = if (stats.total > 0) stats.completed.toFloat() / stats.total else 0f

            CalcHubCard(modifier = Modifier.fillMaxWidth(), useGradientBorder = stats.done) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = tokens.accentContainer
                    ) {
                        Text(
                            text = playbook.accentCategory.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.onAccentContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.learn_playbook_time,
                            playbook.estimatedMins,
                            stats.completed,
                            stats.total
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = tokens.inkSecondary
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = playbook.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = tokens.inkPrimary,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = playbook.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )

                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { pct },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = if (stats.done) tokens.gainInk else tokens.accentPrimary,
                    trackColor = tokens.trackBg
                )

                Spacer(modifier = Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    playbook.steps.forEachIndexed { idx, step ->
                        val done = LearnEngine.isPlaybookStepComplete(step, progress)
                        PlaybookStepRow(
                            index = idx + 1,
                            step = step,
                            done = done,
                            onClick = { onStepClick(step) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                if (stats.done) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.gainBg,
                        border = BorderStroke(1.dp, tokens.gainInk.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.learn_playbook_unlocked),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = tokens.gainInk
                            )
                            playbook.cheatSheet.forEach { tip ->
                                Text(
                                    text = "• $tip",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.inkPrimary
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.learn_playbook_locked, stats.total),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaybookStepRow(
    index: Int,
    step: LearnPlaybookStep,
    done: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalCalcHubTokens.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (done) tokens.gainBg else tokens.surfaceLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (done) tokens.gainInk.copy(alpha = 0.4f) else tokens.cardBorder
        ),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (done) tokens.gainInk else tokens.surfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (done) "✓" else index.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (done) tokens.onAccent else tokens.inkPrimary
                )
            }
            Text(
                text = step.label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = tokens.inkPrimary,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = tokens.surfaceLowest
            ) {
                val kindLabel = stringResource(
                    when (step.kind) {
                        PlaybookStepKind.INSIGHT -> R.string.learn_step_kind_insight
                        PlaybookStepKind.MISSION -> R.string.learn_step_kind_mission
                        PlaybookStepKind.GUESS -> R.string.learn_step_kind_guess
                        PlaybookStepKind.MYTH -> R.string.learn_step_kind_myth
                    }
                )
                Text(
                    text = kindLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkSecondary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}
