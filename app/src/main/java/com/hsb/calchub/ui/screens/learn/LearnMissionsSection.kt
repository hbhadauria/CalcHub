package com.hsb.calchub.ui.screens.learn

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hsb.calchub.R
import com.hsb.calchub.domain.learn.LearnCategory
import com.hsb.calchub.domain.learn.LearnMission
import com.hsb.calchub.domain.learn.LearnProgress
import com.hsb.calchub.domain.learn.LearnSlugMapper
import com.hsb.calchub.domain.learn.MissionFilter
import com.hsb.calchub.domain.model.findCalculatorByRoute
import com.hsb.calchub.ui.components.CalcHubCard
import com.hsb.calchub.ui.theme.LocalCalcHubTokens

@Composable
fun LearnMissionsSection(
    missions: List<LearnMission>,
    progress: LearnProgress,
    statusFilter: MissionFilter,
    categoryFilter: LearnCategory?,
    onStatusFilterChange: (MissionFilter) -> Unit,
    onCategoryFilterChange: (LearnCategory?) -> Unit,
    onLaunchMission: (LearnMission) -> Unit
) {
    val tokens = LocalCalcHubTokens.current
    val haptic = LocalHapticFeedback.current
    val solvedSet = remember(progress.completedMissions) { progress.completedMissions.toSet() }
    val filtered = remember(missions, solvedSet, statusFilter, categoryFilter) {
        missions.filter { m ->
            val solved = solvedSet.contains(m.id)
            val statusOk = when (statusFilter) {
                MissionFilter.ALL -> true
                MissionFilter.TODO -> !solved
                MissionFilter.SOLVED -> solved
            }
            val catOk = categoryFilter == null || m.category == categoryFilter
            statusOk && catOk
        }
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = tokens.accentContainer,
        selectedLabelColor = tokens.onAccentContainer,
        containerColor = tokens.surfaceLow,
        labelColor = tokens.inkSecondary
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            item(key = "status_all") {
                FilterChip(
                    selected = statusFilter == MissionFilter.ALL,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onStatusFilterChange(MissionFilter.ALL)
                    },
                    label = { Text(stringResource(R.string.learn_missions_filter_all, missions.size)) },
                    colors = chipColors
                )
            }
            item(key = "status_todo") {
                FilterChip(
                    selected = statusFilter == MissionFilter.TODO,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onStatusFilterChange(MissionFilter.TODO)
                    },
                    label = {
                        Text(
                            stringResource(
                                R.string.learn_missions_filter_todo,
                                (missions.size - solvedSet.size).coerceAtLeast(0)
                            )
                        )
                    },
                    colors = chipColors
                )
            }
            item(key = "status_solved") {
                FilterChip(
                    selected = statusFilter == MissionFilter.SOLVED,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onStatusFilterChange(MissionFilter.SOLVED)
                    },
                    label = { Text(stringResource(R.string.learn_missions_filter_solved, solvedSet.size)) },
                    colors = chipColors
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            item(key = "cat_all") {
                FilterChip(
                    selected = categoryFilter == null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCategoryFilterChange(null)
                    },
                    label = { Text(stringResource(R.string.learn_missions_topic_all)) },
                    colors = chipColors
                )
            }
            items(LearnCategory.entries, key = { it.id }) { cat ->
                FilterChip(
                    selected = categoryFilter == cat,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCategoryFilterChange(if (categoryFilter == cat) null else cat)
                    },
                    label = { Text(cat.label) },
                    colors = chipColors
                )
            }
        }

        if (filtered.isEmpty()) {
            CalcHubCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.learn_missions_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.inkSecondary
                )
            }
        } else {
            filtered.forEach { mission ->
                val isSolved = solvedSet.contains(mission.id)
                val calcName = remember(mission.calcSlug) {
                    findCalculatorByRoute(LearnSlugMapper.slugToRoute(mission.calcSlug)).name
                }
                CalcHubCard(
                    modifier = Modifier.fillMaxWidth(),
                    useGradientBorder = isSolved
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = RoundedCornerShape(999.dp), color = tokens.accentContainer) {
                            Text(
                                text = mission.category.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = tokens.onAccentContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isSolved) tokens.gainBg else tokens.surfaceLow
                        ) {
                            Text(
                                text = if (isSolved) {
                                    stringResource(R.string.learn_missions_solved_badge)
                                } else {
                                    stringResource(R.string.learn_xp_plus, mission.xp)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (isSolved) tokens.gainInk else tokens.accentPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = mission.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.inkPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = mission.story,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = tokens.surfaceLow,
                        border = BorderStroke(1.dp, tokens.cardBorder)
                    ) {
                        Text(
                            text = stringResource(R.string.learn_missions_goal, mission.goalLabel),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.inkPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = calcName,
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.inkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        if (isSolved) {
                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onLaunchMission(mission)
                                }
                            ) {
                                Text(stringResource(R.string.learn_missions_replay))
                            }
                        } else {
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onLaunchMission(mission)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tokens.accentPrimary,
                                    contentColor = tokens.onAccent
                                )
                            ) {
                                Text(stringResource(R.string.learn_missions_launch))
                            }
                        }
                    }
                }
            }
        }
    }
}
