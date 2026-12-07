package com.hsb.calchub.ui.components

import android.content.Intent
import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hsb.calchub.R
import com.hsb.calchub.data.repository.RecentCalculation
import com.hsb.calchub.data.repository.SavedScenario
import com.hsb.calchub.di.LocalAppContainer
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
                    }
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
                            Surface(
                                modifier = Modifier.size(48.dp),
                                shape = CircleShape,
                                color = tokens.surfaceLowest,
                                border = BorderStroke(1.dp, tokens.cardBorder),
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_SUBJECT,
                                            resources.getString(R.string.scaffold_share_subject, title)
                                        )
                                        putExtra(Intent.EXTRA_TEXT, resolvedShareText)
                                    }
                                    val chooser = Intent.createChooser(
                                        shareIntent,
                                        resources.getString(R.string.scaffold_share_chooser)
                                    ).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    runCatching { context.startActivity(chooser) }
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
    content: @Composable ColumnScope.() -> Unit
) {
    CalculatorScaffold(
        title = title,
        onBackClick = onBackClick,
        calculatorId = calculatorId,
        subtitle = subtitle,
        onSaveScenario = onSaveScenario,
        shareSummary = shareSummary
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing)
        ) {
            ActiveMissionHudBanner(
                calculatorId = calculatorId,
                metrics = learnMetrics,
                onBackToLearn = onBackClick
            )
            content()
            InlineAhaInsightCard(calculatorId = calculatorId)
            Spacer(modifier = Modifier.height(bottomSpacerHeight))
        }
    }
}
