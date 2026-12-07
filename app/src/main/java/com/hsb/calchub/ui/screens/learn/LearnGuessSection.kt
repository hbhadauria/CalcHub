package com.hsb.calchub.ui.screens.learn

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hsb.calchub.R
import com.hsb.calchub.domain.learn.GuessGrade
import com.hsb.calchub.domain.learn.GuessGrading
import com.hsb.calchub.domain.learn.GuessUnit
import com.hsb.calchub.domain.learn.LearnEngine
import com.hsb.calchub.domain.learn.LearnGuess
import com.hsb.calchub.domain.learn.LearnGuessRecord
import com.hsb.calchub.domain.learn.LearnProgress
import com.hsb.calchub.domain.learn.LearnSlugMapper
import com.hsb.calchub.domain.logic.CalculatorInputFormatter
import com.hsb.calchub.domain.model.findCalculatorByRoute
import com.hsb.calchub.ui.components.CalcHubCard
import com.hsb.calchub.ui.components.CalcHubSlider
import com.hsb.calchub.ui.components.formatCompactINR
import com.hsb.calchub.ui.components.rememberInrFormat
import com.hsb.calchub.ui.theme.LocalCalcHubTokens
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun LearnGuessSection(
    guesses: List<LearnGuess>,
    progress: LearnProgress,
    activeIndex: Int,
    onSelectIndex: (Int) -> Unit,
    onLockGuess: (LearnGuess, Double, GuessGrading) -> Unit,
    onExploreCalc: (LearnGuess) -> Unit
) {
    if (guesses.isEmpty()) return
    val safeIdx = ((activeIndex % guesses.size) + guesses.size) % guesses.size
    val pagerState = rememberPagerState(initialPage = safeIdx, pageCount = { guesses.size })
    val latestActive by rememberUpdatedState(safeIdx)
    var isDraggingSlider by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                isDraggingSlider = false
                if (page != latestActive) {
                    onSelectIndex(page)
                }
            }
    }

    LaunchedEffect(safeIdx) {
        if (pagerState.currentPage != safeIdx) {
            pagerState.animateScrollToPage(safeIdx)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DeckProgressBar(
            total = guesses.size,
            activeIndex = pagerState.currentPage,
            isDoneAt = { i -> progress.completedGuesses.containsKey(guesses[i].id) },
            onJump = onSelectIndex
        )

        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            beyondViewportPageCount = 0,
            userScrollEnabled = !isDraggingSlider,
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("learn_guess_pager")
        ) { page ->
            val guess = guesses[page]
            GuessDeckCard(
                guess = guess,
                saved = progress.completedGuesses[guess.id],
                onSliderDragStateChange = { dragging -> isDraggingSlider = dragging },
                onLockGuess = onLockGuess,
                onExploreCalc = onExploreCalc,
                onNext = { onSelectIndex((page + 1) % guesses.size) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GuessDeckCard(
    guess: LearnGuess,
    saved: LearnGuessRecord?,
    onSliderDragStateChange: (Boolean) -> Unit,
    onLockGuess: (LearnGuess, Double, GuessGrading) -> Unit,
    onExploreCalc: (LearnGuess) -> Unit,
    onNext: () -> Unit
) {
    val tokens = LocalCalcHubTokens.current
    val haptic = LocalHapticFeedback.current
    val inr = rememberInrFormat()
    val calcName = remember(guess.calcSlug) {
        findCalculatorByRoute(LearnSlugMapper.slugToRoute(guess.calcSlug)).name
    }

    var draft by remember(guess.id, saved?.guess) {
        mutableDoubleStateOf(saved?.guess ?: guess.slider.defaultValue)
    }

    CalcHubCard(modifier = Modifier.fillMaxWidth(), useGradientBorder = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(999.dp), color = tokens.accentContainer) {
                    Text(
                        text = guess.category.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.onAccentContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(999.dp), color = tokens.surfaceLow) {
                    Text(
                        text = stringResource(R.string.learn_xp_plus, guess.xp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = tokens.accentPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = guess.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.inkPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = guess.prompt,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.inkSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = tokens.surfaceLow,
                border = BorderStroke(1.dp, tokens.cardBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = stringResource(R.string.learn_guess_your_guess),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkMuted
                    )
                    Text(
                        text = formatLearnUnit(draft, guess.unit, inr),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = tokens.accentPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            CalcHubSlider(
                value = draft.toFloat().coerceIn(guess.slider.min.toFloat(), guess.slider.max.toFloat()),
                onValueChange = { raw ->
                    onSliderDragStateChange(true)
                    val snapped = CalculatorInputFormatter.snapToStep(
                        raw = raw.toDouble(),
                        range = guess.slider.min..guess.slider.max,
                        step = guess.slider.step,
                        allowDecimal = guess.unit == GuessUnit.PERCENT
                    )
                    if (abs(snapped - draft) >= 0.0001) {
                        draft = snapped
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                },
                onValueChangeFinished = { onSliderDragStateChange(false) },
                valueRange = guess.slider.min.toFloat()..guess.slider.max.toFloat(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatLearnUnit(guess.slider.min, guess.unit, inr),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = tokens.inkMuted
                )
                Text(
                    text = formatLearnUnit(guess.slider.max, guess.unit, inr),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = tokens.inkMuted
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                guess.slider.snapPills.forEach { pill ->
                    val active = abs(draft - pill.value) < 0.001
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .semantics { this.selected = active },
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) tokens.accentContainer else tokens.surfaceLow,
                        border = BorderStroke(
                            1.dp,
                            if (active) tokens.accentPrimary else tokens.cardBorder
                        ),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            draft = pill.value
                        }
                    ) {
                        Text(
                            text = pill.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (active) tokens.onAccentContainer else tokens.inkPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            if (saved == null) {
                Text(
                    text = stringResource(R.string.learn_guess_tolerance_hint, guess.tolerancePct.toInt()),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkMuted
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLockGuess(guess, draft, LearnEngine.gradeGuess(guess, draft))
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentPrimary,
                            contentColor = tokens.onAccent
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.learn_guess_lock_reveal))
                    }
                    OutlinedButton(onClick = onNext) {
                        Text(stringResource(R.string.learn_guess_skip))
                    }
                }
            } else {
                val revealed = LearnEngine.gradeGuess(guess, saved.guess)
                GuessRevealBox(
                    guess = guess,
                    saved = saved,
                    revealed = revealed,
                    calcName = calcName,
                    onRelock = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLockGuess(guess, draft, LearnEngine.gradeGuess(guess, draft))
                    },
                    onExplore = { onExploreCalc(guess) },
                    onNext = onNext
                )
            }
        }
}

@Composable
private fun GuessRevealBox(
    guess: LearnGuess,
    saved: LearnGuessRecord,
    revealed: GuessGrading,
    calcName: String,
    onRelock: () -> Unit,
    onExplore: () -> Unit,
    onNext: () -> Unit
) {
    val tokens = LocalCalcHubTokens.current
    val inr = rememberInrFormat()
    val span = (guess.slider.max - guess.slider.min).coerceAtLeast(1.0)
    val guessFrac = ((saved.guess - guess.slider.min) / span).toFloat().coerceIn(0f, 1f)
    val actualFrac = ((guess.actualValue - guess.slider.min) / span).toFloat().coerceIn(0f, 1f)
    val isStrongMatch = revealed.grade != GuessGrade.SURPRISE

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(16.dp),
        color = if (isStrongMatch) tokens.gainBg else tokens.surfaceLow,
        border = BorderStroke(
            1.dp,
            if (isStrongMatch) tokens.gainInk.copy(alpha = 0.4f) else tokens.cardBorder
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
                Text(
                    text = revealed.label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (isStrongMatch) tokens.gainInk else tokens.accentPrimary
                )
                Text(
                    text = stringResource(R.string.learn_guess_match, revealed.accuracyPct),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = tokens.inkSecondary
                )
            }
            Text(
                text = guess.revealHeadline,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = tokens.inkPrimary
            )
            Text(
                text = guess.explanation,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary
            )

            ComparisonBarRow(
                label = stringResource(R.string.learn_guess_label_yours),
                valueText = formatLearnUnit(saved.guess, guess.unit, inr),
                fraction = guessFrac,
                barColor = tokens.accentPrimary
            )
            ComparisonBarRow(
                label = stringResource(R.string.learn_guess_label_actual),
                valueText = formatLearnUnit(guess.actualValue, guess.unit, inr),
                fraction = actualFrac,
                barColor = tokens.gainInk
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onExplore,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.accentPrimary,
                        contentColor = tokens.onAccent
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.learn_guess_explore, calcName))
                }
                OutlinedButton(onClick = onNext) {
                    Text(stringResource(R.string.learn_guess_next))
                }
            }
            OutlinedButton(
                onClick = onRelock,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.learn_guess_relock))
            }
        }
    }
}

@Composable
private fun ComparisonBarRow(
    label: String,
    valueText: String,
    fraction: Float,
    barColor: androidx.compose.ui.graphics.Color
) {
    val tokens = LocalCalcHubTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = tokens.inkPrimary
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = barColor,
            trackColor = tokens.trackBg
        )
    }
}

@Composable
internal fun DeckProgressBar(
    total: Int,
    activeIndex: Int,
    isDoneAt: (Int) -> Boolean,
    onJump: (Int) -> Unit
) {
    val tokens = LocalCalcHubTokens.current
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            for (i in 0 until total) {
                val active = i == activeIndex
                val done = isDoneAt(i)
                Box(
                    modifier = Modifier
                        .size(if (active) 20.dp else 10.dp, 10.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                active -> tokens.accentPrimary
                                done -> tokens.gainInk
                                else -> tokens.trackBg
                            }
                        )
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = {
                    if (activeIndex > 0) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onJump(activeIndex - 1)
                    }
                },
                enabled = activeIndex > 0
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.learn_deck_prev_cd),
                    tint = if (activeIndex > 0) tokens.inkPrimary else tokens.inkMuted
                )
            }
            Text(
                text = stringResource(R.string.learn_deck_counter, activeIndex + 1, total),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = tokens.inkSecondary
            )
            IconButton(
                onClick = {
                    if (activeIndex < total - 1) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onJump(activeIndex + 1)
                    }
                },
                enabled = activeIndex < total - 1
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.learn_deck_next_cd),
                    tint = if (activeIndex < total - 1) tokens.inkPrimary else tokens.inkMuted
                )
            }
        }
    }
}

internal fun formatLearnUnit(
    value: Double,
    unit: GuessUnit,
    currencyFormat: NumberFormat
): String {
    if (unit == GuessUnit.PERCENT) {
        return String.format(Locale.US, "%.1f%%", value)
    }
    return if (abs(value) >= 100_000.0) {
        formatCompactINR(value, currencyFormat)
    } else {
        currencyFormat.format(value)
    }
}
