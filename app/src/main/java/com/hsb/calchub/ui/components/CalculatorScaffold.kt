package com.hsb.calchub.ui.components

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hsb.calchub.R
import com.hsb.calchub.data.repository.RecentCalculation
import com.hsb.calchub.data.repository.SavedScenario
import com.hsb.calchub.di.LocalAppContainer
import com.hsb.calchub.domain.logic.VerdictAndChaining
import com.hsb.calchub.domain.logic.VerdictCardData
import com.hsb.calchub.domain.model.CalculatorCategory
import com.hsb.calchub.domain.model.categoryForRoute
import com.hsb.calchub.domain.model.findCalculatorByRoute
import com.hsb.calchub.ui.theme.LocalCalcHubTokens
import com.hsb.calchub.ui.theme.ProvideCategoryAccent
import kotlinx.coroutines.launch

/**
 * Indicates whether the calculator screen is rendered inside the persistent two-pane tablet split.
 */
val LocalIsTwoPaneLayout = staticCompositionLocalOf { false }

/**
 * Navigates to another calculator route when triggered from contextual next-step cards.
 */
val LocalNavigateToCalculator = staticCompositionLocalOf<(String) -> Unit> { {} }

@StringRes
fun CalculatorCategory.labelRes(): Int = when (this) {
    CalculatorCategory.POPULAR -> R.string.category_popular
    CalculatorCategory.INVESTMENT -> R.string.category_investment
    CalculatorCategory.LOAN -> R.string.category_loan
    CalculatorCategory.TAX -> R.string.category_tax
    CalculatorCategory.RETIREMENT -> R.string.category_retirement
    CalculatorCategory.TRADING -> R.string.category_trading
    CalculatorCategory.OTHER -> R.string.category_other
}

@Composable
fun CalculatorCategory.label(): String = stringResource(labelRes())

fun CalculatorCategory.label(resources: Resources): String = resources.getString(labelRes())

/**
 * Shared scaffold across all 34 calculator screens.
 * Automatically binds screen-scoped category accents, theme gradients, favorite state,
 * Continue-card recent tracking, and optional Vault scenario bookmarking.
 */
@Composable
fun CalculatorScaffold(
    title: String,
    onBackClick: () -> Unit,
    calculatorId: String,
    subtitle: String? = null,
    onSaveScenario: (() -> Unit)? = null,
    shareSummary: String? = null,
    verdictCardData: VerdictCardData? = null,
    saveInputs: Map<String, Double> = emptyMap(),
    content: @Composable (PaddingValues) -> Unit
) {
    val appContainer = LocalAppContainer.current
    val favoritesRepository = appContainer.favoritesRepository
    val userDataRepository = appContainer.userDataRepository

    val favorites by favoritesRepository.favorites.collectAsState()
    val isFavorite = favorites.contains(calculatorId)

    val meta = remember(calculatorId) { findCalculatorByRoute(calculatorId) }
    val category = remember(calculatorId) { categoryForRoute(calculatorId) }
    val categoryLabel = category.label()
    val resolvedSubtitle = subtitle ?: meta.subtitle.ifBlank {
        stringResource(R.string.scaffold_category_calculator, categoryLabel)
    }
    val context = LocalContext.current
    val resources = LocalResources.current
    val resolvedShareText = remember(shareSummary, meta.name, title, resolvedSubtitle, meta.formula, resources) {
        shareSummary ?: buildString {
            val displayName = meta.name.ifBlank { title }
            val formulaLine = if (meta.formula.isNotBlank()) {
                resources.getString(R.string.scaffold_share_formula_line, meta.formula)
            } else {
                ""
            }
            append(
                resources.getString(
                    R.string.scaffold_share_default,
                    displayName,
                    resolvedSubtitle,
                    formulaLine
                )
            )
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(calculatorId, resources) {
        userDataRepository.updateLastUsed(
            RecentCalculation(
                route = calculatorId,
                calculatorName = meta.name.ifBlank { title },
                paramsSummary = resolvedSubtitle,
                formattedValue = meta.sampleValue.ifBlank {
                    resources.getString(R.string.scaffold_recent_ready)
                },
                secondarySummary = meta.formula.ifBlank {
                    resources.getString(R.string.scaffold_recent_secondary)
                }
            )
        )
    }

    ProvideCategoryAccent(category = category) {
        val tokens = LocalCalcHubTokens.current

        val saveAction: () -> Unit = onSaveScenario ?: {
            val displayName = meta.name.ifBlank { title }
            userDataRepository.saveScenario(
                SavedScenario(
                    id = "${calculatorId}_${System.currentTimeMillis()}",
                    route = calculatorId,
                    title = displayName,
                    summary = resolvedSubtitle,
                    resultFormatted = meta.sampleValue.ifBlank {
                        resources.getString(R.string.scaffold_saved_status)
                    },
                    inputs = saveInputs
                )
            )
            scope.launch {
                snackbarHostState.showSnackbar(
                    resources.getString(R.string.scaffold_saved_snackbar, displayName)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .calcHubScreenBackdrop(tokens)
        ) {
            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    val isTwoPane = LocalIsTwoPaneLayout.current
                    CalcHubHeader(
                        title = title,
                        subtitle = resolvedSubtitle,
                        isFavorite = isFavorite,
                        onBackClick = onBackClick,
                        onFavoriteClick = { favoritesRepository.toggleFavorite(calculatorId) },
                        showBackButton = !isTwoPane,
                        extraActions = {
                            ShareScaffoldAction(
                                title = title,
                                resolvedShareText = resolvedShareText,
                                verdictCardData = verdictCardData
                            )
                            Surface(
                                modifier = Modifier.size(48.dp),
                                shape = CircleShape,
                                color = tokens.surfaceLowest,
                                border = BorderStroke(1.dp, tokens.cardBorder),
                                onClick = saveAction
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.BookmarkAdd,
                                        contentDescription = stringResource(R.string.scaffold_save_to_vault_cd),
                                        tint = tokens.accentPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    )
                },
                content = content
            )
        }
    }
}

/**
 * Scrollable screen container wrapping [CalculatorScaffold] with standard horizontal padding,
 * vertical spacing, and trailing bottom clearance.
 */
@Composable
fun CalculatorScrollScaffold(
    title: String,
    onBackClick: () -> Unit,
    calculatorId: String,
    subtitle: String? = null,
    onSaveScenario: (() -> Unit)? = null,
    shareSummary: String? = null,
    verticalSpacing: Dp = 12.dp,
    bottomSpacerHeight: Dp = 16.dp,
    learnMetrics: Pair<Double, Double>? = null,
    verdictHeadline: String? = null,
    verdictCardData: VerdictCardData? = null,
    chainInputs: Map<String, Double> = emptyMap(),
    content: @Composable ColumnScope.() -> Unit
) {
    CalculatorScaffold(
        title = title,
        onBackClick = onBackClick,
        calculatorId = calculatorId,
        subtitle = subtitle,
        onSaveScenario = onSaveScenario,
        shareSummary = shareSummary,
        verdictCardData = verdictCardData,
        saveInputs = chainInputs
    ) { innerPadding ->
        val scrollState = rememberScrollState()
        val showPinnedVerdict by remember(verdictCardData) {
            derivedStateOf { verdictCardData != null && scrollState.value > 180 }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            AnimatedVisibility(
                visible = showPinnedVerdict,
                enter = expandVertically(tween(180)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(150)) + fadeOut(tween(150))
            ) {
                verdictCardData?.let { PinnedVerdictStrip(data = it) }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(verticalSpacing)
            ) {
                ActiveMissionHudBanner(
                    calculatorId = calculatorId,
                    metrics = learnMetrics,
                    onBackToLearn = onBackClick
                )
                if (!verdictHeadline.isNullOrBlank()) {
                    VerdictHeadlineBanner(headline = verdictHeadline)
                }
                content()
                NextLogicalStepsSection(
                    calculatorId = calculatorId,
                    chainInputs = chainInputs
                )
                InlineAhaInsightCard(calculatorId = calculatorId)
                Spacer(modifier = Modifier.height(bottomSpacerHeight))
            }
        }
    }
}

@Composable
private fun PinnedVerdictStrip(data: VerdictCardData) {
    val tokens = LocalCalcHubTokens.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = tokens.surfaceToolbar
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = data.primaryLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkMuted
                    )
                    Text(
                        text = data.verdictHeadline,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = tokens.inkSecondary
                    )
                }
                Text(
                    text = data.primaryValue,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = tokens.accentPrimary
                )
            }
            HorizontalDivider(color = tokens.cardBorder)
        }
    }
}

private fun launchTextShare(
    context: Context,
    resources: Resources,
    title: String,
    text: String
) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(
            Intent.EXTRA_SUBJECT,
            resources.getString(R.string.scaffold_share_subject, title)
        )
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(
        shareIntent,
        resources.getString(R.string.scaffold_share_chooser)
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(chooser) }
}

@Composable
private fun ShareScaffoldAction(
    title: String,
    resolvedShareText: String,
    verdictCardData: VerdictCardData?
) {
    val tokens = LocalCalcHubTokens.current
    val context = LocalContext.current
    val resources = LocalResources.current
    var menuExpanded by remember { mutableStateOf(false) }

    Box {
        Surface(
            modifier = Modifier.size(48.dp),
            shape = CircleShape,
            color = tokens.surfaceLowest,
            border = BorderStroke(1.dp, tokens.cardBorder),
            onClick = {
                if (verdictCardData != null) {
                    menuExpanded = true
                } else {
                    launchTextShare(context, resources, title, resolvedShareText)
                }
            }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = stringResource(R.string.scaffold_share_cd),
                    tint = tokens.inkPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
        if (verdictCardData != null) {
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.scaffold_share_verdict_png)) },
                    onClick = {
                        menuExpanded = false
                        VerdictCardRenderer.shareCard(context, verdictCardData, tokens.skin)
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.scaffold_share_text)) },
                    onClick = {
                        menuExpanded = false
                        launchTextShare(context, resources, title, resolvedShareText)
                    }
                )
            }
        }
    }
}

@Composable
private fun VerdictHeadlineBanner(headline: String) {
    val tokens = LocalCalcHubTokens.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        color = tokens.surfaceLow,
        border = BorderStroke(1.dp, tokens.cardBorder)
    ) {
        Text(
            text = headline,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = tokens.inkPrimary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun NextLogicalStepsSection(
    calculatorId: String,
    chainInputs: Map<String, Double>
) {
    val steps = remember(calculatorId, chainInputs) {
        VerdictAndChaining.chainedStepsFor(calculatorId, chainInputs)
    }
    if (steps.isEmpty()) return

    val tokens = LocalCalcHubTokens.current
    val navigateToCalculator = LocalNavigateToCalculator.current
    val sessionStore = LocalAppContainer.current.learnSessionStore
    val haptic = LocalHapticFeedback.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        color = tokens.surfaceLow,
        border = BorderStroke(1.dp, tokens.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.next_steps_section_title),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = tokens.inkMuted
            )
            steps.forEach { step ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(tokens.pillCornerRadius),
                    color = tokens.surfaceLowest,
                    border = BorderStroke(1.dp, tokens.cardBorder),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        sessionStore.launchPreset(step.targetRoute, step.prefillInputs)
                        navigateToCalculator(step.targetRoute)
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.inkPrimary
                            )
                            Text(
                                text = step.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.inkSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = stringResource(R.string.next_steps_open_cd, step.title),
                            tint = tokens.accentPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
