package com.hsb.calchub.ui.screens.learn

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hsb.calchub.R
import com.hsb.calchub.di.LocalAppContainer
import com.hsb.calchub.domain.learn.CategoryMastery
import com.hsb.calchub.domain.learn.LearnCategory
import com.hsb.calchub.domain.learn.LearnEngine
import com.hsb.calchub.domain.learn.LearnProgress
import com.hsb.calchub.domain.learn.LearnSlugMapper
import com.hsb.calchub.domain.learn.LearnSummary
import com.hsb.calchub.domain.learn.LearnTab
import com.hsb.calchub.domain.learn.MissionFilter
import com.hsb.calchub.domain.learn.PlaybookStepKind
import com.hsb.calchub.domain.model.CalculatorCategory
import com.hsb.calchub.ui.components.CalcHubCard
import com.hsb.calchub.ui.components.floatingNavBottomPadding
import com.hsb.calchub.ui.learn.MoneyIqCardRenderer
import com.hsb.calchub.ui.theme.CalcHubSkin
import com.hsb.calchub.ui.theme.CategoryPalettes
import com.hsb.calchub.ui.theme.LocalCalcHubTokens

/**
 * Interactive zero-typing Learn Lab hosting Playbooks, Guess First, Myth vs. Math,
 * Sandbox Missions, 6 category mastery rings, milestone medals, and Money IQ Card export.
 */
@Composable
fun LearnScreen(
    onCalculatorClick: (String) -> Unit
) {
    val appContainer = LocalAppContainer.current
    val catalog = appContainer.learnCatalog
    val progressRepo = appContainer.learnProgressRepository
    val sessionStore = appContainer.learnSessionStore
    val tokens = LocalCalcHubTokens.current
    val context = LocalContext.current

    val progress by progressRepo.progress.collectAsStateWithLifecycle()
    val sessionState by sessionStore.state.collectAsStateWithLifecycle()
    val themePrefs by appContainer.themeRepository.preferences.collectAsStateWithLifecycle()

    var activeTab by rememberSaveable { mutableStateOf(LearnTab.PLAYBOOKS) }
    var guessIndex by rememberSaveable { mutableIntStateOf(0) }
    var mythIndex by rememberSaveable { mutableIntStateOf(0) }
    var missionFilter by rememberSaveable { mutableStateOf(MissionFilter.ALL) }
    var missionCategory by rememberSaveable { mutableStateOf<LearnCategory?>(null) }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(sessionState.pendingLearnTarget?.nonce) {
        val target = sessionState.pendingLearnTarget ?: return@LaunchedEffect
        activeTab = target.tab
        val itemId = target.itemId
        if (!itemId.isNullOrBlank()) {
            when (target.tab) {
                LearnTab.GUESSES -> {
                    val idx = catalog.guesses.indexOfFirst { it.id == itemId }
                    if (idx >= 0) guessIndex = idx
                }
                LearnTab.MYTHS -> {
                    val idx = catalog.myths.indexOfFirst { it.id == itemId }
                    if (idx >= 0) mythIndex = idx
                }
                else -> Unit
            }
        }
        sessionStore.consumeLearnTarget(target.nonce)
    }

    val summary = remember(catalog, progress) {
        LearnEngine.computeLearnSummary(catalog, progress)
    }
    val mastery = remember(catalog, progress) {
        LearnEngine.computeCategoryMastery(catalog, progress)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 6.dp,
            bottom = floatingNavBottomPadding()
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "learn_hero") {
            LearnHeroCard(
                summary = summary,
                mastery = mastery,
                onShareCard = {
                    MoneyIqCardRenderer.shareCard(
                        context = context,
                        summary = summary,
                        mastery = mastery,
                        skin = themePrefs.skin
                    )
                },
                onRequestReset = { showResetDialog = true }
            )
        }

        item(key = "learn_mode_tabs") {
            LearnModeTabsRow(
                activeTab = activeTab,
                summary = summary,
                onSelectTab = { activeTab = it }
            )
        }

        item(key = "learn_tab_body") {
            when (activeTab) {
                LearnTab.PLAYBOOKS -> LearnPlaybooksSection(
                    playbooks = catalog.playbooks,
                    progress = progress,
                    onStepClick = { step ->
                        handlePlaybookStep(
                            step = step,
                            catalog = catalog,
                            sessionStore = sessionStore,
                            progressRepo = progressRepo,
                            onCalculatorClick = onCalculatorClick,
                            onJumpToGuess = { idx ->
                                if (idx >= 0) guessIndex = idx
                                activeTab = LearnTab.GUESSES
                            },
                            onJumpToMyth = { idx ->
                                if (idx >= 0) mythIndex = idx
                                activeTab = LearnTab.MYTHS
                            }
                        )
                    }
                )

                LearnTab.GUESSES -> LearnGuessSection(
                    guesses = catalog.guesses,
                    progress = progress,
                    activeIndex = guessIndex,
                    onSelectIndex = { guessIndex = it },
                    onLockGuess = { guess, value, grading ->
                        progressRepo.recordGuess(guess.id, value, grading.accuracyPct, grading.grade)
                    },
                    onExploreCalc = { guess ->
                        sessionStore.launchPreset(guess.calcSlug, guess.inputs)
                        onCalculatorClick(LearnSlugMapper.slugToRoute(guess.calcSlug))
                    }
                )

                LearnTab.MYTHS -> LearnMythSection(
                    myths = catalog.myths,
                    progress = progress,
                    activeIndex = mythIndex,
                    onSelectIndex = { mythIndex = it },
                    onAnswerMyth = { myth, choice ->
                        progressRepo.recordMythAnswer(
                            mythId = myth.id,
                            choiceId = choice.id,
                            correct = choice.id == myth.correctChoiceId
                        )
                    },
                    onProveInCalc = { myth ->
                        sessionStore.launchPreset(myth.calcSlug, myth.proofInputs)
                        onCalculatorClick(LearnSlugMapper.slugToRoute(myth.calcSlug))
                    }
                )

                LearnTab.MISSIONS -> LearnMissionsSection(
                    missions = catalog.missions,
                    progress = progress,
                    statusFilter = missionFilter,
                    categoryFilter = missionCategory,
                    onStatusFilterChange = { missionFilter = it },
                    onCategoryFilterChange = { missionCategory = it },
                    onLaunchMission = { mission ->
                        sessionStore.launchMission(mission)
                        onCalculatorClick(LearnSlugMapper.slugToRoute(mission.calcSlug))
                    }
                )
            }
        }
    }

    if (showResetDialog) {
        LearnResetProgressDialog(
            onConfirm = {
                progressRepo.resetProgress()
                sessionStore.clearActiveMission()
                showResetDialog = false
            },
            onDismiss = { showResetDialog = false }
        )
    }
}

private fun handlePlaybookStep(
    step: com.hsb.calchub.domain.learn.LearnPlaybookStep,
    catalog: com.hsb.calchub.domain.learn.LearnCatalog,
    sessionStore: com.hsb.calchub.data.learn.LearnSessionStore,
    progressRepo: com.hsb.calchub.data.repository.LearnProgressRepository,
    onCalculatorClick: (String) -> Unit,
    onJumpToGuess: (Int) -> Unit,
    onJumpToMyth: (Int) -> Unit
) {
    when (step.kind) {
        PlaybookStepKind.INSIGHT -> {
            val insight = catalog.insights.firstOrNull { it.calcSlug == step.refId }
            if (insight != null) {
                sessionStore.launchPreset(insight.calcSlug, insight.applyInputs)
                progressRepo.markInsightCompleted(insight.calcSlug)
            }
            onCalculatorClick(LearnSlugMapper.slugToRoute(step.refId))
        }
        PlaybookStepKind.MISSION -> {
            val mission = catalog.missions.firstOrNull { it.id == step.refId }
            if (mission != null) {
                sessionStore.launchMission(mission)
                onCalculatorClick(LearnSlugMapper.slugToRoute(mission.calcSlug))
            }
        }
        PlaybookStepKind.GUESS -> onJumpToGuess(catalog.guesses.indexOfFirst { it.id == step.refId })
        PlaybookStepKind.MYTH -> onJumpToMyth(catalog.myths.indexOfFirst { it.id == step.refId })
    }
}

@Composable
private fun LearnResetProgressDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalCalcHubTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.surfaceLowest,
        title = {
            Text(
                text = stringResource(R.string.learn_reset_dialog_title),
                color = tokens.inkPrimary
            )
        },
        text = {
            Text(
                text = stringResource(R.string.learn_reset_dialog_body),
                color = tokens.inkSecondary
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.learn_reset_confirm),
                    color = tokens.lossInk,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = tokens.inkSecondary
                )
            }
        }
    )
}

@Composable
private fun LearnHeroCard(
    summary: LearnSummary,
    mastery: List<CategoryMastery>,
    onShareCard: () -> Unit,
    onRequestReset: () -> Unit
) {
    val tokens = LocalCalcHubTokens.current
    CalcHubCard(modifier = Modifier.fillMaxWidth(), useGradientBorder = true) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = tokens.accentContainer
        ) {
            Text(
                text = stringResource(R.string.learn_eyebrow_mastery, summary.overallPct),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = tokens.onAccentContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = summary.rank.title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = tokens.inkPrimary,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() }
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = tokens.gainBg,
                border = BorderStroke(1.dp, tokens.gainInk.copy(alpha = 0.35f))
            ) {
                Text(
                    text = stringResource(R.string.learn_xp_pill, summary.totalXp),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = tokens.gainInk,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = summary.rank.tagline,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.inkSecondary
        )

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (summary.nextRank != null) {
                    stringResource(
                        R.string.learn_next_rank,
                        summary.nextRank.title,
                        (summary.nextRank.minXp - summary.totalXp).coerceAtLeast(0)
                    )
                } else {
                    stringResource(R.string.learn_top_rank)
                },
                style = MaterialTheme.typography.labelSmall,
                color = tokens.inkSecondary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(
                    R.string.learn_insights_unlocked,
                    summary.insightsDone,
                    summary.insightsTotal
                ),
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = tokens.inkMuted
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { summary.rankProgressPct / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = tokens.accentPrimary,
            trackColor = tokens.trackBg
        )

        Spacer(modifier = Modifier.height(14.dp))
        MasteryRingsGrid(mastery = mastery)

        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(summary.medals, key = { it.medal.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (item.unlocked) tokens.gainBg else tokens.surfaceLow,
                    border = BorderStroke(
                        1.dp,
                        if (item.unlocked) tokens.gainInk.copy(alpha = 0.45f) else tokens.cardBorder
                    )
                ) {
                    Text(
                        text = "${if (item.unlocked) "★" else "☆"} ${item.medal.title} (${minOf(item.current, item.threshold)}/${item.threshold})",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (item.unlocked) tokens.gainInk else tokens.inkSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onShareCard,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.accentPrimary,
                    contentColor = tokens.onAccent
                ),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(stringResource(R.string.learn_share_card))
            }
            OutlinedButton(onClick = onRequestReset) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.size(4.dp))
                Text(stringResource(R.string.learn_reset_progress))
            }
        }
    }
}

@Composable
private fun MasteryRingsGrid(mastery: List<CategoryMastery>) {
    val rows = remember(mastery) { mastery.chunked(3) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { item ->
                    MasteryRingTile(
                        item = item,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MasteryRingTile(
    item: CategoryMastery,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCalcHubTokens.current
    val ringColor = if (tokens.skin == CalcHubSkin.MINIMAL_BLACK) {
        tokens.accentPrimary
    } else {
        categoryRingColor(item.category)
    }
    val cd = stringResource(
        R.string.learn_ring_a11y,
        item.label,
        item.pct,
        item.completed,
        item.total
    )

    Surface(
        modifier = modifier.clearAndSetSemantics { contentDescription = cd },
        shape = RoundedCornerShape(14.dp),
        color = tokens.surfaceLow,
        border = BorderStroke(1.dp, tokens.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier.size(54.dp),
                contentAlignment = Alignment.Center
            ) {
                val track = tokens.trackBg
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = track,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke
                    )
                    if (item.pct > 0) {
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = (360f * item.pct) / 100f,
                            useCenter = false,
                            style = stroke
                        )
                    }
                }
                Text(
                    text = "${item.pct}%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = tokens.inkPrimary
                )
            }
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = tokens.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun categoryRingColor(category: LearnCategory): Color {
    val calcCat = when (category) {
        LearnCategory.INVESTMENT -> CalculatorCategory.INVESTMENT
        LearnCategory.LOAN -> CalculatorCategory.LOAN
        LearnCategory.TAX -> CalculatorCategory.TAX
        LearnCategory.RETIREMENT -> CalculatorCategory.RETIREMENT
        LearnCategory.TRADING -> CalculatorCategory.TRADING
        LearnCategory.OTHER -> CalculatorCategory.OTHER
    }
    return CategoryPalettes.forCategory(calcCat).gradStart
}

@Composable
private fun LearnModeTabsRow(
    activeTab: LearnTab,
    summary: LearnSummary,
    onSelectTab: (LearnTab) -> Unit
) {
    val tokens = LocalCalcHubTokens.current
    val haptic = LocalHapticFeedback.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LearnTab.entries.forEach { tab ->
                val isSelected = tab == activeTab
                val (labelRes, done, total) = when (tab) {
                    LearnTab.PLAYBOOKS -> Triple(R.string.learn_tab_playbooks, summary.playbooksDone, summary.playbooksTotal)
                    LearnTab.GUESSES -> Triple(R.string.learn_tab_guesses, summary.guessesDone, summary.guessesTotal)
                    LearnTab.MYTHS -> Triple(R.string.learn_tab_myths, summary.mythsDone, summary.mythsTotal)
                    LearnTab.MISSIONS -> Triple(R.string.learn_tab_missions, summary.missionsDone, summary.missionsTotal)
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .semantics { this.selected = isSelected }
                        .clickable(role = Role.Tab) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTab(tab)
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) tokens.accentContainer else tokens.surfaceLow,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) tokens.accentPrimary else tokens.cardBorder
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            color = if (isSelected) tokens.onAccentContainer else tokens.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.learn_tab_count, done, total),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = if (isSelected) tokens.onAccentContainer else tokens.inkMuted
                        )
                    }
                }
            }
        }
    }
}
