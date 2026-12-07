package com.hsb.calchub.ui.screens.learn

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hsb.calchub.R
import com.hsb.calchub.domain.learn.LearnMyth
import com.hsb.calchub.domain.learn.LearnMythChoice
import com.hsb.calchub.domain.learn.LearnMythRecord
import com.hsb.calchub.domain.learn.LearnProgress
import com.hsb.calchub.domain.learn.LearnSlugMapper
import com.hsb.calchub.domain.learn.MythFormat
import com.hsb.calchub.domain.model.findCalculatorByRoute
import com.hsb.calchub.ui.components.CalcHubCard
import com.hsb.calchub.ui.theme.LocalCalcHubTokens
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun LearnMythSection(
    myths: List<LearnMyth>,
    progress: LearnProgress,
    activeIndex: Int,
    onSelectIndex: (Int) -> Unit,
    onAnswerMyth: (LearnMyth, LearnMythChoice) -> Unit,
    onProveInCalc: (LearnMyth) -> Unit
) {
    if (myths.isEmpty()) return
    val safeIdx = ((activeIndex % myths.size) + myths.size) % myths.size
    val correctCount = progress.answeredMyths.values.count { it.correct }
    val answeredCount = progress.answeredMyths.size
    val pagerState = rememberPagerState(initialPage = safeIdx, pageCount = { myths.size })
    val latestActive by rememberUpdatedState(safeIdx)

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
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
            total = myths.size,
            activeIndex = pagerState.currentPage,
            isDoneAt = { i -> progress.answeredMyths.containsKey(myths[i].id) },
            onJump = onSelectIndex
        )

        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            beyondViewportPageCount = 0,
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("learn_myth_pager")
        ) { page ->
            val myth = myths[page]
            MythDeckCard(
                myth = myth,
                answered = progress.answeredMyths[myth.id],
                correctCount = correctCount,
                answeredCount = answeredCount,
                onAnswerMyth = { choice -> onAnswerMyth(myth, choice) },
                onProveInCalc = { onProveInCalc(myth) },
                onNext = { onSelectIndex((page + 1) % myths.size) }
            )
        }
    }
}

@Composable
private fun MythDeckCard(
    myth: LearnMyth,
    answered: LearnMythRecord?,
    correctCount: Int,
    answeredCount: Int,
    onAnswerMyth: (LearnMythChoice) -> Unit,
    onProveInCalc: () -> Unit,
    onNext: () -> Unit
) {
    val tokens = LocalCalcHubTokens.current
    val haptic = LocalHapticFeedback.current
    val calcName = remember(myth.calcSlug) {
        findCalculatorByRoute(LearnSlugMapper.slugToRoute(myth.calcSlug)).name
    }

    CalcHubCard(modifier = Modifier.fillMaxWidth(), useGradientBorder = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = RoundedCornerShape(999.dp), color = tokens.accentContainer) {
                        Text(
                            text = myth.category.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.onAccentContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = stringResource(
                            if (myth.format == MythFormat.MYTH_FACT) {
                                R.string.learn_myth_fact_tag
                            } else {
                                R.string.learn_myth_versus_tag
                            }
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkSecondary
                    )
                }

                Surface(shape = RoundedCornerShape(999.dp), color = tokens.surfaceLow) {
                    Text(
                        text = stringResource(R.string.learn_xp_plus, myth.xp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = tokens.accentPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = myth.hook,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.inkPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.learn_myth_score, correctCount, answeredCount),
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = tokens.inkMuted
            )

            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                myth.choices.forEach { choice ->
                    val isSelected = answered?.choiceId == choice.id
                    val isCorrectChoice = myth.correctChoiceId == choice.id
                    val bg = when {
                        answered == null -> tokens.surfaceLow
                        isCorrectChoice -> tokens.gainBg
                        isSelected -> tokens.lossBg
                        else -> tokens.surfaceLow
                    }
                    val border = when {
                        answered == null -> tokens.cardBorder
                        isCorrectChoice -> tokens.gainInk
                        isSelected -> tokens.lossInk
                        else -> tokens.cardBorder
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = bg,
                        border = BorderStroke(if (answered != null && (isCorrectChoice || isSelected)) 1.5.dp else 1.dp, border),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAnswerMyth(choice)
                        }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = choice.label,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = tokens.inkPrimary
                            )
                            if (choice.sublabel.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = choice.sublabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.inkSecondary
                                )
                            }
                        }
                    }
                }
            }

            if (answered != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    shape = RoundedCornerShape(16.dp),
                    color = if (answered.correct) tokens.gainBg else tokens.surfaceLow,
                    border = BorderStroke(
                        1.dp,
                        if (answered.correct) tokens.gainInk.copy(alpha = 0.4f) else tokens.cardBorder
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(
                                if (answered.correct) R.string.learn_myth_right else R.string.learn_myth_busted
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (answered.correct) tokens.gainInk else tokens.accentPrimary
                        )
                        Text(
                            text = myth.verdictTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = myth.explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onProveInCalc,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tokens.accentPrimary,
                                    contentColor = tokens.onAccent
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.learn_myth_prove, calcName))
                            }
                            OutlinedButton(onClick = onNext) {
                                Text(stringResource(R.string.learn_myth_next))
                            }
                        }
                    }
                }
            }
        }
}
