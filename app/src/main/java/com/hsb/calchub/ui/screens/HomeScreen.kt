package com.hsb.calchub.ui.screens

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Elderly
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hsb.calchub.R
import com.hsb.calchub.data.repository.RecentCalculation
import com.hsb.calchub.di.LocalAppContainer
import com.hsb.calchub.domain.learn.DailySpotlight
import com.hsb.calchub.domain.learn.LearnEngine
import com.hsb.calchub.domain.learn.LearnTab
import com.hsb.calchub.domain.model.Calculator
import com.hsb.calchub.domain.model.CalculatorCategory
import com.hsb.calchub.domain.model.allCalculators
import com.hsb.calchub.domain.model.categoryForRoute
import com.hsb.calchub.ui.components.MiniGrowthSparkline
import com.hsb.calchub.ui.components.MorphingPolygonBadge
import com.hsb.calchub.ui.components.CalcHubCard
import com.hsb.calchub.ui.components.CalcHubSearch
import com.hsb.calchub.ui.components.OdometerText
import com.hsb.calchub.ui.components.floatingNavBottomPadding
import com.hsb.calchub.ui.components.label
import com.hsb.calchub.ui.components.shapeTypeForCategory
import com.hsb.calchub.ui.theme.CalcHubSkin
import com.hsb.calchub.ui.theme.CategoryAccentPalette
import com.hsb.calchub.ui.theme.CategoryPalettes
import com.hsb.calchub.ui.theme.LocalCalcHubTokens

private data class CategoryOrbItem(
    val category: CalculatorCategory?,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val palette: CategoryAccentPalette
)

private val HOME_ORBS = listOf(
    CategoryOrbItem(CalculatorCategory.POPULAR, R.string.category_popular, Icons.Rounded.Whatshot, CategoryPalettes.All),
    CategoryOrbItem(null, R.string.orb_all, Icons.Rounded.Apps, CategoryPalettes.All),
    CategoryOrbItem(CalculatorCategory.INVESTMENT, R.string.orb_invest, Icons.AutoMirrored.Rounded.TrendingUp, CategoryPalettes.Investment),
    CategoryOrbItem(CalculatorCategory.LOAN, R.string.category_loan, Icons.Rounded.AccountBalance, CategoryPalettes.Loan),
    CategoryOrbItem(CalculatorCategory.TAX, R.string.category_tax, Icons.AutoMirrored.Rounded.ReceiptLong, CategoryPalettes.Tax),
    CategoryOrbItem(CalculatorCategory.RETIREMENT, R.string.orb_retire, Icons.Rounded.Elderly, CategoryPalettes.Retirement),
    CategoryOrbItem(CalculatorCategory.TRADING, R.string.orb_trade, Icons.AutoMirrored.Rounded.ShowChart, CategoryPalettes.Trading),
    CategoryOrbItem(CalculatorCategory.OTHER, R.string.category_other, Icons.Rounded.Calculate, CategoryPalettes.Other)
)

/**
 * Discovery hub featuring the live Continue Hero banner, morphing category polygon orbs,
 * instant 42-tool search, and skin-adaptive calculator grid/ledger rows.
 */
@Composable
fun HomeScreen(
    onCalculatorClick: (String) -> Unit,
    activeDetailRoute: String? = null,
    onOpenLearn: (LearnTab, String) -> Unit = { _, _ -> }
) {
    val appContainer = LocalAppContainer.current
    val favoritesRepository = appContainer.favoritesRepository
    val learnProgressRepo = appContainer.learnProgressRepository

    val tokens = LocalCalcHubTokens.current
    val resources = LocalResources.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val navigateToCalculator: (String) -> Unit = { route ->
        focusManager.clearFocus()
        keyboardController?.hide()
        onCalculatorClick(route)
    }
    val favorites by favoritesRepository.favorites.collectAsStateWithLifecycle()
    val lastUsed by appContainer.userDataRepository.lastUsed.collectAsStateWithLifecycle()
    val learnProgress by learnProgressRepo.progress.collectAsStateWithLifecycle()
    val dailySpotlight = remember(appContainer.learnCatalog, learnProgress) {
        LearnEngine.pickDailySpotlight(appContainer.learnCatalog, learnProgress)
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<CalculatorCategory?>(CalculatorCategory.POPULAR) }

    val countsByCategory = remember {
        allCalculators.groupingBy { it.category }.eachCount()
    }

    val filteredCalculators = remember(searchQuery, selectedCategory, resources) {
        filterHomeCalculators(searchQuery, selectedCategory, resources)
    }

    val useTwoColumnAuroraGrid =
        (tokens.skin == CalcHubSkin.AURORA || tokens.skin == CalcHubSkin.MINIMAL_BLACK) && searchQuery.isBlank()
    val chunkedPairs = remember(filteredCalculators, useTwoColumnAuroraGrid) {
        if (useTwoColumnAuroraGrid) filteredCalculators.chunked(2) else emptyList()
    }

    val bottomNavClearance = floatingNavBottomPadding()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomNavClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (searchQuery.isBlank() && (selectedCategory == null || selectedCategory == CalculatorCategory.POPULAR)) {
            item(key = "continue_hero") {
                ContinueHeroBanner(
                    recent = lastUsed,
                    onClick = { navigateToCalculator(lastUsed.route) }
                )
            }
            if (!learnProgress.homeStripDismissed && dailySpotlight != null) {
                item(key = "daily_learn_spotlight") {
                    DailyLearnSpotlightStrip(
                        spotlight = dailySpotlight,
                        onTry = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            onOpenLearn(dailySpotlight.tab, dailySpotlight.id)
                        },
                        onDismiss = { learnProgressRepo.dismissHomeSpotlight() }
                    )
                }
            }
        }

        item(key = "search_bar") {
            CalcHubSearch(
                query = searchQuery,
                onQueryChange = { searchQuery = it }
            )
        }

        item(key = "category_orbs") {
            HomeCategoryOrbsRow(
                selectedCategory = selectedCategory,
                countsByCategory = countsByCategory,
                onSelectCategory = { cat ->
                    selectedCategory = if (selectedCategory == cat) null else cat
                }
            )
        }

        item(key = "section_header") {
            HomeCatalogHeader(
                searchQuery = searchQuery,
                selectedCategory = selectedCategory,
                resultCount = filteredCalculators.size
            )
        }

        if (filteredCalculators.isEmpty()) {
            item(key = "empty_search") {
                HomeEmptySearchCard()
            }
        } else if (useTwoColumnAuroraGrid) {
            items(
                items = chunkedPairs,
                key = { pair -> pair.joinToString("_") { it.route } }
            ) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { calc ->
                        AuroraCalculatorGridTile(
                            calculator = calc,
                            isFavorite = favorites.contains(calc.route),
                            isSelectedPane = calc.route == activeDetailRoute,
                            onToggleFavorite = { favoritesRepository.toggleFavorite(calc.route) },
                            onClick = { navigateToCalculator(calc.route) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(
                items = filteredCalculators,
                key = { it.route }
            ) { calc ->
                DenseCalculatorRowCard(
                    calculator = calc,
                    isFavorite = favorites.contains(calc.route),
                    isSelectedPane = calc.route == activeDetailRoute,
                    onToggleFavorite = { favoritesRepository.toggleFavorite(calc.route) },
                    onClick = { navigateToCalculator(calc.route) }
                )
            }
        }
    }
}

private fun filterHomeCalculators(
    query: String,
    selectedCategory: CalculatorCategory?,
    resources: Resources
): List<Calculator> {
    val q = query.trim()
    return allCalculators.filter { calc ->
        val matchesCat = q.isNotEmpty() || when (selectedCategory) {
            null -> true
            CalculatorCategory.POPULAR -> calc.isPopular
            else -> calc.category == selectedCategory
        }
        val matchesQuery = q.isEmpty() ||
            calc.name.contains(q, ignoreCase = true) ||
            calc.subtitle.contains(q, ignoreCase = true) ||
            calc.category.label(resources).contains(q, ignoreCase = true) ||
            calc.formula.contains(q, ignoreCase = true) ||
            calc.route.contains(q, ignoreCase = true)
        matchesCat && matchesQuery
    }
}

@Composable
private fun HomeCategoryOrbsRow(
    selectedCategory: CalculatorCategory?,
    countsByCategory: Map<CalculatorCategory, Int>,
    onSelectCategory: (CalculatorCategory?) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
    ) {
        items(HOME_ORBS, key = { it.labelRes }) { orb ->
            val count = when (orb.category) {
                null -> allCalculators.size
                CalculatorCategory.POPULAR -> allCalculators.count { it.isPopular }
                else -> countsByCategory[orb.category] ?: 0
            }
            MorphingPolygonBadge(
                label = stringResource(orb.labelRes),
                icon = orb.icon,
                selected = selectedCategory == orb.category,
                shapeType = shapeTypeForCategory(orb.category),
                accentPalette = orb.palette,
                count = count,
                onClick = { onSelectCategory(orb.category) }
            )
        }
    }
}

@Composable
private fun HomeCatalogHeader(
    searchQuery: String,
    selectedCategory: CalculatorCategory?,
    resultCount: Int
) {
    val tokens = LocalCalcHubTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (searchQuery.isNotBlank()) {
                stringResource(R.string.home_matching_results)
            } else {
                selectedCategory?.label() ?: stringResource(R.string.home_all_calculators)
            },
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = tokens.inkPrimary,
            modifier = Modifier.semantics { heading() }
        )
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = tokens.surfaceContainer
        ) {
            val toolsCountLabel = if (resultCount > 40) {
                stringResource(R.string.home_count_40_plus)
            } else {
                resultCount.toString()
            }
            Text(
                text = stringResource(R.string.home_tools_badge, toolsCountLabel),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = tokens.inkSecondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun HomeEmptySearchCard() {
    val tokens = LocalCalcHubTokens.current
    CalcHubCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.home_no_matching_title),
                style = MaterialTheme.typography.titleMedium,
                color = tokens.inkPrimary
            )
            Text(
                text = stringResource(R.string.home_no_matching_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary
            )
        }
    }
}

@Composable
private fun ContinueHeroBanner(
    recent: RecentCalculation,
    onClick: () -> Unit
) {
    val tokens = LocalCalcHubTokens.current
    val cat = remember(recent.route) { categoryForRoute(recent.route) }
    val palette = remember(cat) { CategoryPalettes.forCategory(cat) }

    val washBrush = if (tokens.skin == CalcHubSkin.AURORA && tokens.useGradientFill) {
        Brush.linearGradient(
            listOf(
                if (tokens.isDark) palette.darkWashStart else palette.lightWashStart,
                if (tokens.isDark) palette.darkWashEnd else palette.lightWashEnd
            )
        )
    } else {
        SolidColor(tokens.surfaceLowest)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.heroCornerRadius)),
        shape = RoundedCornerShape(tokens.heroCornerRadius),
        color = Color.Transparent,
        border = BorderStroke(1.dp, tokens.cardBorder),
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(washBrush)
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (tokens.skin == CalcHubSkin.MINIMAL_BLACK) tokens.accentPrimary else palette.gradStart
                                )
                        )
                        Text(
                            text = stringResource(R.string.home_continue_header, cat.label().uppercase()),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.inkSecondary
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = tokens.accentPrimary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.home_resume),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = tokens.onAccent
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = tokens.onAccent,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = recent.calculatorName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = tokens.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = recent.paramsSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OdometerText(
                            text = recent.formattedValue,
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = tokens.inkPrimary,
                            highlightLedger = true,
                            useDotMatrixInMatrixSkin = true
                        )
                        Text(
                            text = recent.secondarySummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.gainInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    MiniGrowthSparkline(
                        modifier = Modifier
                            .width(86.dp)
                            .height(48.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AuroraCalculatorGridTile(
    calculator: Calculator,
    isFavorite: Boolean,
    isSelectedPane: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCalcHubTokens.current
    val isMinimalBlack = tokens.skin == CalcHubSkin.MINIMAL_BLACK
    val catPalette = remember(calculator.category) { CategoryPalettes.forCategory(calculator.category) }
    val borderColor = when {
        !isSelectedPane -> tokens.cardBorder
        isMinimalBlack -> tokens.accentPrimary
        else -> catPalette.gradStart
    }

    Surface(
        modifier = modifier.clip(RoundedCornerShape(tokens.cardCornerRadius)),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        color = tokens.surfaceLowest,
        border = BorderStroke(if (isSelectedPane) 2.dp else 1.dp, borderColor),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CalculatorBadgeIcon(
                    calculator = calculator,
                    gradStart = catPalette.badgeGradStart,
                    gradEnd = catPalette.badgeGradEnd,
                    cornerRadius = 12.dp,
                    iconSize = 21.dp
                )

                CalculatorFavoriteButton(
                    calculatorName = calculator.name,
                    isFavorite = isFavorite,
                    activeTint = if (isMinimalBlack) tokens.accentPrimary else catPalette.gradEnd,
                    onToggleFavorite = onToggleFavorite
                )
            }

            CalculatorTitleSubtitle(calculator = calculator)

            CalculatorSamplePill(
                sampleValue = calculator.sampleValue,
                fontWeight = FontWeight.SemiBold,
                textColor = tokens.inkSecondary
            )
        }
    }
}

@Composable
private fun DenseCalculatorRowCard(
    calculator: Calculator,
    isFavorite: Boolean,
    isSelectedPane: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    val tokens = LocalCalcHubTokens.current
    val catPalette = remember(calculator.category) { CategoryPalettes.forCategory(calculator.category) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.cardCornerRadius)),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        color = tokens.surfaceLowest,
        border = BorderStroke(
            width = if (isSelectedPane) 2.dp else 1.dp,
            color = if (isSelectedPane) tokens.accentPrimary else tokens.cardBorder
        ),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CalculatorBadgeIcon(
                calculator = calculator,
                gradStart = catPalette.badgeGradStart,
                gradEnd = catPalette.badgeGradEnd,
                cornerRadius = 10.dp,
                iconSize = 20.dp
            )

            CalculatorTitleSubtitle(
                calculator = calculator,
                modifier = Modifier.weight(1f)
            )

            CalculatorSamplePill(
                sampleValue = calculator.sampleValue,
                fontWeight = FontWeight.Bold,
                textColor = tokens.inkPrimary
            )

            CalculatorFavoriteButton(
                calculatorName = calculator.name,
                isFavorite = isFavorite,
                activeTint = tokens.accentPrimary,
                onToggleFavorite = onToggleFavorite
            )
        }
    }
}

@Composable
private fun CalculatorBadgeIcon(
    calculator: Calculator,
    gradStart: Color,
    gradEnd: Color,
    cornerRadius: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp
) {
    val tokens = LocalCalcHubTokens.current
    val isMinimalBlack = tokens.skin == CalcHubSkin.MINIMAL_BLACK
    Surface(
        modifier = Modifier.size(40.dp),
        shape = RoundedCornerShape(cornerRadius),
        color = Color.Transparent,
        border = if (isMinimalBlack) BorderStroke(1.dp, tokens.cardBorder) else null
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isMinimalBlack) {
                        SolidColor(tokens.surfaceLow)
                    } else {
                        Brush.linearGradient(listOf(gradStart, gradEnd))
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = calculator.icon,
                contentDescription = null,
                tint = if (isMinimalBlack) tokens.inkPrimary else Color.White,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
private fun CalculatorTitleSubtitle(
    calculator: Calculator,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCalcHubTokens.current
    Column(modifier = modifier) {
        Text(
            text = calculator.name,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = tokens.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = calculator.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CalculatorSamplePill(
    sampleValue: String,
    fontWeight: FontWeight,
    textColor: Color
) {
    if (sampleValue.isBlank()) return
    val tokens = LocalCalcHubTokens.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = tokens.surfaceLow
    ) {
        Text(
            text = sampleValue,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = fontWeight,
                fontFeatureSettings = "tnum"
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun CalculatorFavoriteButton(
    calculatorName: String,
    isFavorite: Boolean,
    activeTint: Color,
    onToggleFavorite: () -> Unit
) {
    val tokens = LocalCalcHubTokens.current
    IconButton(
        onClick = onToggleFavorite
    ) {
        Icon(
            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = if (isFavorite) {
                stringResource(R.string.home_fav_remove_cd, calculatorName)
            } else {
                stringResource(R.string.home_fav_add_cd, calculatorName)
            },
            tint = if (isFavorite) activeTint else tokens.inkMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun DailyLearnSpotlightStrip(
    spotlight: DailySpotlight,
    onTry: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalCalcHubTokens.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = tokens.surfaceLowest,
        border = BorderStroke(1.dp, tokens.cardBorder),
        onClick = onTry
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.School,
                contentDescription = null,
                tint = tokens.accentPrimary,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spotlight.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = tokens.accentPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = spotlight.prompt,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = tokens.accentContainer
            ) {
                Text(
                    text = stringResource(R.string.learn_spotlight_try),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = tokens.onAccentContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.learn_spotlight_dismiss_cd),
                    tint = tokens.inkMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
