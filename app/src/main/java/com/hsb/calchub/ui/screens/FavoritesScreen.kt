package com.hsb.calchub.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hsb.calchub.R
import com.hsb.calchub.di.LocalAppContainer
import com.hsb.calchub.domain.model.allCalculators
import com.hsb.calchub.ui.components.CalcHubCard
import com.hsb.calchub.ui.components.CalcHubSearch
import com.hsb.calchub.ui.components.floatingNavBottomPadding
import com.hsb.calchub.ui.components.label
import com.hsb.calchub.ui.theme.CalcHubSkin
import com.hsb.calchub.ui.theme.CategoryPalettes
import com.hsb.calchub.ui.theme.LocalCalcHubTokens

/**
 * Saved / Pinned calculators tab with search filtering and one-tap starter preset pinning.
 */
@Composable
fun FavoritesScreen(
    onCalculatorClick: (String) -> Unit,
    activeDetailRoute: String? = null
) {
    val appContainer = LocalAppContainer.current
    val favoritesRepository = appContainer.favoritesRepository

    val tokens = LocalCalcHubTokens.current
    val favoriteIds by favoritesRepository.favorites.collectAsStateWithLifecycle()
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val favoriteCalculators = remember(favoriteIds, searchQuery) {
        allCalculators.filter { calc ->
            calc.route in favoriteIds && (
                searchQuery.isBlank() ||
                    calc.name.contains(searchQuery.trim(), ignoreCase = true) ||
                    calc.subtitle.contains(searchQuery.trim(), ignoreCase = true)
                )
        }
    }

    val bottomNavClearance = floatingNavBottomPadding()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomNavClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "fav_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.favorites_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = tokens.inkPrimary,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = stringResource(R.string.favorites_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = tokens.surfaceContainer
                ) {
                    Text(
                        text = stringResource(R.string.favorites_pinned_count, favoriteIds.size),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = tokens.inkPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        if (favoriteIds.isNotEmpty()) {
            item(key = "fav_search") {
                CalcHubSearch(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = stringResource(R.string.favorites_search_placeholder)
                )
            }
        }

        if (favoriteIds.isEmpty()) {
            item(key = "fav_empty") {
                CalcHubCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(56.dp),
                            shape = CircleShape,
                            color = tokens.accentContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.FavoriteBorder,
                                    contentDescription = null,
                                    tint = tokens.accentPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.favorites_empty_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = stringResource(R.string.favorites_empty_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = {
                                listOf("sip", "emi", "income_tax", "ppf").forEach { route ->
                                    if (!favoritesRepository.isFavorite(route)) {
                                        favoritesRepository.toggleFavorite(route)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.accentPrimary,
                                contentColor = tokens.onAccent
                            ),
                            shape = RoundedCornerShape(tokens.pillCornerRadius)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.favorites_pin_essentials),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        } else if (favoriteCalculators.isEmpty()) {
            item(key = "fav_no_match") {
                CalcHubCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.favorites_no_match, searchQuery),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.inkSecondary
                    )
                }
            }
        } else {
            items(
                items = favoriteCalculators,
                key = { it.route }
            ) { calc ->
                val catPalette = remember(calc.category) { CategoryPalettes.forCategory(calc.category) }
                val isMinimalBlack = tokens.skin == CalcHubSkin.MINIMAL_BLACK
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(tokens.cardCornerRadius)),
                    shape = RoundedCornerShape(tokens.cardCornerRadius),
                    color = tokens.surfaceLowest,
                    border = BorderStroke(
                        width = if (calc.route == activeDetailRoute) 2.dp else 1.dp,
                        color = if (calc.route == activeDetailRoute) tokens.accentPrimary else tokens.cardBorder
                    ),
                    onClick = { onCalculatorClick(calc.route) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(42.dp),
                            shape = RoundedCornerShape(12.dp),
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
                                            Brush.linearGradient(
                                                listOf(catPalette.badgeGradStart, catPalette.badgeGradEnd)
                                            )
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = calc.icon,
                                    contentDescription = null,
                                    tint = if (isMinimalBlack) tokens.inkPrimary else Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = calc.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = tokens.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(
                                    R.string.favorites_category_subtitle,
                                    calc.category.label(),
                                    calc.subtitle
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (calc.sampleValue.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = tokens.surfaceLow
                            ) {
                                Text(
                                    text = calc.sampleValue,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = tokens.inkPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = { favoritesRepository.toggleFavorite(calc.route) }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = stringResource(R.string.favorites_unpin_cd, calc.name),
                                tint = if (isMinimalBlack) tokens.accentPrimary else catPalette.gradEnd,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
