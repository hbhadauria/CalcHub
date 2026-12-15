package com.hsb.calchub.ui.screens

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hsb.calchub.R
import com.hsb.calchub.data.repository.SavedScenario
import com.hsb.calchub.di.LocalAppContainer
import com.hsb.calchub.domain.logic.CalculatorLogic
import com.hsb.calchub.domain.model.CalculatorCategory
import com.hsb.calchub.domain.model.allCalculators
import com.hsb.calchub.domain.model.categoryForRoute
import com.hsb.calchub.ui.components.CalculatorInput
import com.hsb.calchub.ui.components.CalcHubCard
import com.hsb.calchub.ui.components.CalcHubSearch
import com.hsb.calchub.ui.components.ResultRow
import com.hsb.calchub.ui.components.floatingNavBottomPadding
import com.hsb.calchub.ui.components.formatCompactINR
import com.hsb.calchub.ui.components.label
import com.hsb.calchub.ui.theme.CalcHubSkin
import com.hsb.calchub.ui.theme.CategoryPalettes
import com.hsb.calchub.ui.theme.LocalCalcHubTokens
import java.text.NumberFormat
import java.util.Locale

private enum class ToolsLabTab(@StringRes val labelRes: Int) {
    UTILITIES(R.string.tools_tab_utilities),
    COMPARE(R.string.tools_tab_compare),
    VAULT(R.string.tools_tab_vault),
    FORMULAS(R.string.tools_tab_formulas)
}

/**
 * Distinct Tools Lab implementing all 4 approved Decision D8 sub-tabs:
 * 1. Utilities (INR Words/Units converter, Rule of 72/114/144, Inflation-adjusted real return)
 * 2. Compare (Monthly Surplus Face-Off: Invest in SIP vs Prepay Home Loan)
 * 3. Vault (Saved Offline Scenarios with 1-tap open, delete, & reset)
 * 4. Formulas (Searchable 34-calculator formula directory with direct launch)
 */
@Composable
fun ToolsScreen(
    onCalculatorClick: (String) -> Unit
) {
    val tokens = LocalCalcHubTokens.current
    val userDataRepository = LocalAppContainer.current.userDataRepository
    val selectedToolsIdx by userDataRepository.selectedToolsTab.collectAsStateWithLifecycle()
    val activeTab = ToolsLabTab.entries.getOrElse(selectedToolsIdx) { ToolsLabTab.UTILITIES }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(R.string.tools_title),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = tokens.inkPrimary,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = stringResource(R.string.tools_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = tokens.inkSecondary
        )

        Spacer(modifier = Modifier.height(12.dp))

        ToolsUnderlineTabBar(
            activeTab = activeTab,
            onTabSelected = { tab -> userDataRepository.setSelectedToolsTab(tab.ordinal) }
        )

        Spacer(modifier = Modifier.height(12.dp))

        when (activeTab) {
            ToolsLabTab.UTILITIES -> ToolsUtilitiesSection()
            ToolsLabTab.COMPARE -> ToolsCompareSection(onCalculatorClick = onCalculatorClick)
            ToolsLabTab.VAULT -> ToolsVaultSection(onCalculatorClick = onCalculatorClick)
            ToolsLabTab.FORMULAS -> ToolsFormulasSection(onCalculatorClick = onCalculatorClick)
        }
    }
}

@Composable
private fun ToolsUnderlineTabBar(
    activeTab: ToolsLabTab,
    onTabSelected: (ToolsLabTab) -> Unit
) {
    val tokens = LocalCalcHubTokens.current
    val haptic = LocalHapticFeedback.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ToolsLabTab.entries.forEach { tab ->
                val isSelected = tab == activeTab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                        .semantics { this.selected = isSelected }
                        .clickable(role = Role.Tab) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTabSelected(tab)
                        }
                        .padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = stringResource(tab.labelRes),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) tokens.accentPrimary else tokens.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isSelected) tokens.accentPrimary else Color.Transparent)
                    )
                }
            }
        }
        HorizontalDivider(color = tokens.cardBorder)
    }
}

@Composable
private fun ToolsUtilitiesSection() {
    val tokens = LocalCalcHubTokens.current
    val resources = LocalResources.current
    val inrFormat = remember {
        NumberFormat.getCurrencyInstance(Locale.Builder().setLanguage("en").setRegion("IN").build()).apply {
            maximumFractionDigits = 0
        }
    }

    var amountInr by rememberSaveable { mutableDoubleStateOf(2_500_000.0) }
    var expectedReturn by rememberSaveable { mutableDoubleStateOf(12.0) }
    var inflationRate by rememberSaveable { mutableDoubleStateOf(6.0) }

    val lakhs = amountInr / 100_000.0
    val crores = amountInr / 10_000_000.0
    val millions = amountInr / 1_000_000.0
    val usdApprox = amountInr / 84.0
    val indianWords = remember(amountInr, resources) { formatIndianWords(resources, amountInr) }

    val safeRate = expectedReturn.coerceAtLeast(0.5)
    val years2x = 72.0 / safeRate
    val years3x = 114.0 / safeRate
    val years4x = 144.0 / safeRate

    val realReturnPct = (((1.0 + expectedReturn / 100.0) / (1.0 + inflationRate / 100.0)) - 1.0) * 100.0

    val bottomNavClearance = floatingNavBottomPadding()

    LazyColumn(
        contentPadding = PaddingValues(bottom = bottomNavClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "util_inr_converter") {
            CalcHubCard(useGradientBorder = true) {
                Text(
                    text = stringResource(R.string.tools_inr_units_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = tokens.inkPrimary,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(modifier = Modifier.height(10.dp))
                CalculatorInput(
                    label = stringResource(R.string.tools_amount_inr),
                    value = amountInr,
                    onValueChange = { amountInr = it },
                    range = 1_000.0..50_000_000.0,
                    symbol = "₹"
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.surfaceLow,
                    border = BorderStroke(1.dp, tokens.cardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = indianWords,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.accentPrimary
                        )
                        ResultRow(stringResource(R.string.tools_lakhs), String.format(Locale.US, "%.2f L", lakhs))
                        ResultRow(stringResource(R.string.tools_crores), String.format(Locale.US, "%.3f Cr", crores))
                        ResultRow(stringResource(R.string.tools_millions), String.format(Locale.US, "%.2f M", millions))
                        ResultRow(stringResource(R.string.tools_usd_approx), String.format(Locale.US, "$%,.0f", usdApprox), isTotal = true)
                    }
                }
            }
        }

        item(key = "util_rule_72") {
            CalcHubCard {
                Text(
                    text = stringResource(R.string.tools_rule72_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = tokens.inkPrimary,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(modifier = Modifier.height(10.dp))
                CalculatorInput(
                    label = stringResource(R.string.tools_nominal_return),
                    value = expectedReturn,
                    onValueChange = { expectedReturn = it },
                    range = 4.0..24.0,
                    symbol = "%"
                )
                Spacer(modifier = Modifier.height(8.dp))
                val formatYears = { years: Double -> resources.getString(R.string.tools_years_decimal, years) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RuleStatTile(stringResource(R.string.tools_2x_money), formatYears(years2x), Modifier.weight(1f))
                    RuleStatTile(stringResource(R.string.tools_3x_money), formatYears(years3x), Modifier.weight(1f))
                    RuleStatTile(stringResource(R.string.tools_4x_money), formatYears(years4x), Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(12.dp))
                CalculatorInput(
                    label = stringResource(R.string.tools_expected_inflation),
                    value = inflationRate,
                    onValueChange = { inflationRate = it },
                    range = 2.0..12.0,
                    symbol = "%"
                )
                Spacer(modifier = Modifier.height(6.dp))
                val signedRealReturn = String.format(Locale.US, "%+.2f%%", realReturnPct)
                ResultRow(
                    label = stringResource(R.string.tools_real_return_label),
                    value = stringResource(R.string.tools_real_return_per_year, signedRealReturn),
                    isTotal = true
                )
                Text(
                    text = stringResource(
                        R.string.tools_real_return_example,
                        formatCompactINR(amountInr, inrFormat),
                        String.format(Locale.US, "%.2f%%", realReturnPct)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
            }
        }
    }
}

@Composable
private fun RuleStatTile(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCalcHubTokens.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = tokens.surfaceLow,
        border = BorderStroke(1.dp, tokens.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.inkSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = tokens.accentPrimary
            )
        }
    }
}

@Composable
private fun ToolsCompareSection(
    onCalculatorClick: (String) -> Unit
) {
    val tokens = LocalCalcHubTokens.current
    val inrFormat = remember {
        NumberFormat.getCurrencyInstance(Locale.Builder().setLanguage("en").setRegion("IN").build()).apply {
            maximumFractionDigits = 0
        }
    }

    var monthlySurplus by rememberSaveable { mutableDoubleStateOf(15_000.0) }
    var horizonYears by rememberSaveable { mutableDoubleStateOf(15.0) }
    var sipReturnRate by rememberSaveable { mutableDoubleStateOf(12.0) }
    var loanInterestRate by rememberSaveable { mutableDoubleStateOf(8.5) }

    val (investedTotal, sipGain, sipFinal) = remember(monthlySurplus, sipReturnRate, horizonYears) {
        CalculatorLogic.calculateSIP(monthlySurplus, sipReturnRate, horizonYears)
    }
    val (_, loanInterestSaved, loanTotalAvoided) = remember(monthlySurplus, loanInterestRate, horizonYears) {
        CalculatorLogic.calculateSIP(monthlySurplus, loanInterestRate, horizonYears)
    }

    val delta = sipFinal - loanTotalAvoided
    val sipWins = delta >= 0.0

    val bottomNavClearance = floatingNavBottomPadding()

    LazyColumn(
        contentPadding = PaddingValues(bottom = bottomNavClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "compare_verdict") {
            CalcHubCard(
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                useGradientBorder = true
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.tools_compare_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.inkPrimary,
                        modifier = Modifier.semantics { heading() }
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = tokens.gainBg
                    ) {
                        Text(
                            text = if (sipWins) {
                                stringResource(R.string.tools_compare_sip_leads)
                            } else {
                                stringResource(R.string.tools_compare_prepay_leads)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.gainInk,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (sipWins) {
                        stringResource(R.string.tools_compare_sip_wins, formatCompactINR(delta, inrFormat))
                    } else {
                        stringResource(R.string.tools_compare_prepay_wins, formatCompactINR(-delta, inrFormat))
                    },
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = tokens.inkPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.surfaceLow,
                        border = BorderStroke(1.dp, tokens.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = stringResource(R.string.tools_compare_invest_via_sip),
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.inkSecondary
                            )
                            Text(
                                text = formatCompactINR(sipFinal, inrFormat),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                color = tokens.gainInk
                            )
                            Text(
                                text = stringResource(
                                    R.string.tools_compare_gain_format,
                                    formatCompactINR(sipGain, inrFormat)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.inkMuted
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.surfaceLow,
                        border = BorderStroke(1.dp, tokens.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = stringResource(R.string.tools_compare_prepay_loan),
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.inkSecondary
                            )
                            Text(
                                text = formatCompactINR(loanTotalAvoided, inrFormat),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                color = tokens.accentPrimary
                            )
                            Text(
                                text = stringResource(
                                    R.string.tools_compare_int_saved,
                                    formatCompactINR(loanInterestSaved, inrFormat)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.inkMuted
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                ResultRow(
                    stringResource(R.string.tools_compare_principal_contributed),
                    formatCompactINR(investedTotal, inrFormat)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onCalculatorClick("sip") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentPrimary,
                            contentColor = tokens.onAccent
                        ),
                        shape = RoundedCornerShape(tokens.pillCornerRadius)
                    ) {
                        Text(stringResource(R.string.tools_compare_open_sip))
                    }
                    OutlinedButton(
                        onClick = { onCalculatorClick("home_loan_emi") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(tokens.pillCornerRadius)
                    ) {
                        Text(stringResource(R.string.tools_compare_home_loan), color = tokens.inkPrimary)
                    }
                }
            }
        }

        item(key = "compare_inputs") {
            CalcHubCard {
                CalculatorInput(
                    label = stringResource(R.string.tools_monthly_surplus),
                    value = monthlySurplus,
                    onValueChange = { monthlySurplus = it },
                    range = 2_000.0..100_000.0,
                    symbol = "₹"
                )
                Spacer(modifier = Modifier.height(12.dp))
                CalculatorInput(
                    label = stringResource(R.string.label_horizon),
                    value = horizonYears,
                    onValueChange = { horizonYears = it },
                    range = 5.0..25.0,
                    symbol = "Yr"
                )
                Spacer(modifier = Modifier.height(12.dp))
                CalculatorInput(
                    label = stringResource(R.string.tools_sip_return_rate),
                    value = sipReturnRate,
                    onValueChange = { sipReturnRate = it },
                    range = 8.0..18.0,
                    symbol = "%"
                )
                Spacer(modifier = Modifier.height(12.dp))
                CalculatorInput(
                    label = stringResource(R.string.tools_home_loan_rate),
                    value = loanInterestRate,
                    onValueChange = { loanInterestRate = it },
                    range = 7.0..12.0,
                    symbol = "%"
                )
            }
        }
    }
}

@Composable
private fun ToolsVaultSection(
    onCalculatorClick: (String) -> Unit
) {
    val appContainer = LocalAppContainer.current
    val userDataRepository = appContainer.userDataRepository
    val learnSessionStore = appContainer.learnSessionStore
    val tokens = LocalCalcHubTokens.current

    val scenarios by userDataRepository.savedScenarios.collectAsStateWithLifecycle()

    val bottomNavClearance = floatingNavBottomPadding()

    LazyColumn(
        contentPadding = PaddingValues(bottom = bottomNavClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "vault_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.tools_vault_saved_count, scenarios.size),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = tokens.inkPrimary,
                    modifier = Modifier.semantics { heading() }
                )
                TextButton(
                    onClick = { userDataRepository.resetDefaultScenarios() }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = tokens.accentPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.tools_vault_reset_presets), color = tokens.accentPrimary)
                }
            }
        }

        if (scenarios.isEmpty()) {
            item(key = "vault_empty") {
                CalcHubCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.tools_vault_empty_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = stringResource(R.string.tools_vault_empty_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary
                        )
                        Button(
                            onClick = { userDataRepository.resetDefaultScenarios() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.accentPrimary,
                                contentColor = tokens.onAccent
                            ),
                            shape = RoundedCornerShape(tokens.pillCornerRadius)
                        ) {
                            Text(stringResource(R.string.tools_vault_restore_defaults))
                        }
                    }
                }
            }
        } else {
            items(scenarios, key = { it.id }) { scenario ->
                VaultScenarioCard(
                    scenario = scenario,
                    onOpen = {
                        if (scenario.inputs.isNotEmpty()) {
                            learnSessionStore.launchPreset(scenario.route, scenario.inputs)
                        }
                        onCalculatorClick(scenario.route)
                    },
                    onDelete = { userDataRepository.removeScenario(scenario.id) }
                )
            }
        }
    }
}

@Composable
private fun VaultScenarioCard(
    scenario: SavedScenario,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalCalcHubTokens.current
    val cat = remember(scenario.route) { categoryForRoute(scenario.route) }
    val palette = remember(cat) { CategoryPalettes.forCategory(cat) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.cardCornerRadius)),
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        color = tokens.surfaceLowest,
        border = BorderStroke(1.dp, tokens.cardBorder),
        onClick = onOpen
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val isMinimalBlack = tokens.skin == CalcHubSkin.MINIMAL_BLACK
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(10.dp),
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
                                    listOf(palette.badgeGradStart, palette.badgeGradEnd)
                                )
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = cat.label().take(2).uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isMinimalBlack) tokens.inkPrimary else Color.White
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = scenario.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = tokens.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = scenario.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = tokens.surfaceLow
            ) {
                Text(
                    text = scenario.resultFormatted,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = tokens.accentPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            IconButton(
                onClick = onDelete
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.tools_vault_delete_cd, scenario.title),
                    tint = tokens.inkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ToolsFormulasSection(
    onCalculatorClick: (String) -> Unit
) {
    val tokens = LocalCalcHubTokens.current
    var formulaSearch by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<CalculatorCategory?>(null) }

    val categories = remember {
        listOf<CalculatorCategory?>(null) + CalculatorCategory.entries.filter { it != CalculatorCategory.POPULAR }
    }

    val filtered = remember(formulaSearch, selectedCategory) {
        allCalculators.filter { calc ->
            val matchesCat = selectedCategory == null || calc.category == selectedCategory
            val q = formulaSearch.trim()
            val matchesQ = q.isEmpty() ||
                calc.name.contains(q, ignoreCase = true) ||
                calc.formula.contains(q, ignoreCase = true) ||
                calc.subtitle.contains(q, ignoreCase = true)
            matchesCat && matchesQ
        }
    }

    val bottomNavClearance = floatingNavBottomPadding()

    LazyColumn(
        contentPadding = PaddingValues(bottom = bottomNavClearance),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "formula_search") {
            CalcHubSearch(
                query = formulaSearch,
                onQueryChange = { formulaSearch = it },
                placeholder = stringResource(R.string.tools_formulas_search)
            )
        }

        item(key = "formula_cats") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    val selected = selectedCategory == cat
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = cat },
                        label = {
                            Text(
                                text = cat?.label() ?: stringResource(R.string.tools_formulas_all_count),
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = tokens.surfaceLow,
                            labelColor = tokens.inkPrimary,
                            selectedContainerColor = tokens.accentContainer,
                            selectedLabelColor = tokens.onAccentContainer
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = tokens.cardBorder,
                            selectedBorderColor = tokens.accentPrimary
                        )
                    )
                }
            }
        }

        items(filtered, key = { it.route }) { calc ->
            val catPalette = remember(calc.category) { CategoryPalettes.forCategory(calc.category) }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(tokens.cardCornerRadius)),
                shape = RoundedCornerShape(tokens.cardCornerRadius),
                color = tokens.surfaceLowest,
                border = BorderStroke(1.dp, tokens.cardBorder),
                onClick = { onCalculatorClick(calc.route) }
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
                        val isMinimalBlack = tokens.skin == CalcHubSkin.MINIMAL_BLACK
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                modifier = Modifier.size(32.dp),
                                shape = RoundedCornerShape(8.dp),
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
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = calc.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.inkPrimary
                                )
                                Text(
                                    text = calc.category.label(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.inkMuted
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.tools_formulas_try),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = tokens.accentPrimary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = tokens.accentPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = tokens.surfaceLow
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = calc.formula.ifBlank { calc.subtitle },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = tokens.inkPrimary,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (calc.sampleValue.isNotBlank()) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = calc.sampleValue,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = tokens.gainInk
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatIndianWords(resources: Resources, amount: Double): String {
    if (!amount.isFinite() || amount <= 0.0) {
        return resources.getString(R.string.tools_words_zero_rupees)
    }
    val crores = (amount / 10_000_000.0).toInt()
    val remAfterCr = amount - crores * 10_000_000.0
    val lakhs = (remAfterCr / 100_000.0).toInt()
    val remAfterLakh = remAfterCr - lakhs * 100_000.0
    val thousands = (remAfterLakh / 1_000.0).toInt()
    val units = (remAfterLakh - thousands * 1_000.0).toInt()

    val parts = buildList {
        if (crores > 0) add(resources.getString(R.string.tools_words_crore, crores))
        if (lakhs > 0) add(resources.getString(R.string.tools_words_lakh, lakhs))
        if (thousands > 0) add(resources.getString(R.string.tools_words_thousand, thousands))
        if (units > 0 && isEmpty()) add("$units")
    }
    return resources.getString(R.string.tools_words_rupees, parts.joinToString(" "))
}
