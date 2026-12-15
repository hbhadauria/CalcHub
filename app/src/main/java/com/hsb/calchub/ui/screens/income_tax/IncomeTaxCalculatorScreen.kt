package com.hsb.calchub.ui.screens.income_tax

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hsb.calchub.R
import com.hsb.calchub.data.repository.RecentCalculation
import com.hsb.calchub.domain.logic.VerdictCardData
import com.hsb.calchub.data.repository.SavedScenario
import com.hsb.calchub.di.LocalAppContainer
import com.hsb.calchub.domain.logic.CalculatorLogic
import com.hsb.calchub.ui.components.CalculatorInput
import com.hsb.calchub.ui.components.CalculatorScrollScaffold
import com.hsb.calchub.ui.components.InvestedReturnsDonutCard
import com.hsb.calchub.ui.components.CalcHubCard
import com.hsb.calchub.ui.components.LearnPresetEffect
import com.hsb.calchub.ui.components.OdometerText
import com.hsb.calchub.ui.components.ResultRow
import com.hsb.calchub.ui.components.SegmentedPillGroup
import com.hsb.calchub.ui.components.formatCompactINR
import com.hsb.calchub.ui.components.rememberInrFormat
import com.hsb.calchub.ui.theme.LocalCalcHubTokens
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

private const val ROUTE_INCOME_TAX = "income_tax"
private const val KEY_INCOME = "income"

private enum class TaxRegimeTab(@StringRes val labelRes: Int) {
    NEW_FY26(R.string.tax_mode_new),
    OLD_REGIME(R.string.tax_mode_old)
}

/**
 * Interactive Income Tax Calculator featuring FY26 New Regime vs Old Regime face-off comparison,
 * winner savings banner, Donut outflow chart, and Vault persistence.
 */
@Composable
fun IncomeTaxCalculatorScreen(onBackClick: () -> Unit) {
    val userDataRepository = LocalAppContainer.current.userDataRepository
    val resources = LocalResources.current

    var selectedRegime by rememberSaveable { mutableStateOf(TaxRegimeTab.NEW_FY26) }
    var annualIncome by rememberSaveable { mutableDoubleStateOf(1_800_000.0) }
    var deductions by rememberSaveable { mutableDoubleStateOf(250_000.0) }

    LearnPresetEffect(calculatorId = ROUTE_INCOME_TAX) { inputs ->
        inputs[KEY_INCOME]?.let { annualIncome = it.coerceIn(300_000.0, 10_000_000.0) }
        inputs["deductions"]?.let {
            deductions = it.coerceIn(0.0, 2_000_000.0)
            if (it > 300_000.0) selectedRegime = TaxRegimeTab.OLD_REGIME
        }
    }

    val (_, oldTax, oldNetIncome) = remember(annualIncome, deductions) {
        CalculatorLogic.calculateIncomeTax(annualIncome, deductions)
    }
    val (_, newTax, newNetIncome) = remember(annualIncome) {
        CalculatorLogic.calculateIncomeTaxNewRegimeFy26(annualIncome)
    }

    val newRegimeWins = newTax <= oldTax
    val savingsDelta = abs(oldTax - newTax)

    val shownTax = if (selectedRegime == TaxRegimeTab.NEW_FY26) newTax else oldTax
    val shownNet = if (selectedRegime == TaxRegimeTab.NEW_FY26) newNetIncome else oldNetIncome
    val effectiveRate = if (annualIncome > 0.0) (shownTax / annualIncome) * 100.0 else 0.0

    val inrFormat = rememberInrFormat()
    val compactIncome = remember(annualIncome) { formatCompactINR(annualIncome, inrFormat) }
    val compactTax = remember(shownTax) { formatCompactINR(shownTax, inrFormat) }
    val compactDelta = remember(savingsDelta) { formatCompactINR(savingsDelta, inrFormat) }
    val compactNewTax = remember(newTax) { formatCompactINR(newTax, inrFormat) }
    val compactOldTax = remember(oldTax) { formatCompactINR(oldTax, inrFormat) }
    val compactNet = remember(shownNet) { formatCompactINR(shownNet, inrFormat) }
    val bestTaxLabel = if (newRegimeWins) compactNewTax else compactOldTax
    val verdictHeadline = remember(bestTaxLabel, compactNewTax, compactOldTax, newRegimeWins, compactDelta) {
        val winner = if (newRegimeWins) "New Regime" else "Old Regime"
        "$winner saves $compactDelta (New: $compactNewTax vs Old: $compactOldTax)."
    }
    val verdictCardData = remember(verdictHeadline, compactTax, compactNewTax, compactOldTax, compactNet) {
        VerdictCardData(
            calculatorTitle = resources.getString(R.string.tax_title),
            categoryLabel = "Tax",
            verdictHeadline = verdictHeadline,
            primaryLabel = "Estimated Tax",
            primaryValue = compactTax,
            kpis = listOf(
                "New Regime" to compactNewTax,
                "Old Regime" to compactOldTax,
                "Net Take-Home" to compactNet
            )
        )
    }

    LaunchedEffect(annualIncome, deductions, selectedRegime, compactTax, resources) {
        val regimeLabel = resources.getString(selectedRegime.labelRes)
        userDataRepository.updateLastUsed(
            RecentCalculation(
                route = ROUTE_INCOME_TAX,
                calculatorName = resources.getString(R.string.tax_title),
                paramsSummary = resources.getString(R.string.tax_recent_params, compactIncome, regimeLabel),
                formattedValue = compactTax,
                secondarySummary = if (newRegimeWins) {
                    resources.getString(R.string.tax_new_saves, compactDelta)
                } else {
                    resources.getString(R.string.tax_old_saves, compactDelta)
                }
            )
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val saveToVault: () -> Unit = {
        val regimeLabel = resources.getString(selectedRegime.labelRes)
        userDataRepository.saveScenario(
            SavedScenario(
                id = "tax_${System.currentTimeMillis()}",
                route = ROUTE_INCOME_TAX,
                title = resources.getString(R.string.tax_vault_title, compactIncome),
                summary = resources.getString(
                    R.string.tax_vault_summary,
                    regimeLabel,
                    formatCompactINR(deductions, inrFormat)
                ),
                resultFormatted = compactTax,
                inputs = mapOf(KEY_INCOME to annualIncome, "deductions" to deductions)
            )
        )
        scope.launch {
            snackbarHostState.showSnackbar(resources.getString(R.string.tax_vault_snackbar, compactTax))
        }
    }

    CalculatorScrollScaffold(
        title = stringResource(R.string.tax_title),
        onBackClick = onBackClick,
        calculatorId = ROUTE_INCOME_TAX,
        onSaveScenario = saveToVault,
        verticalSpacing = 14.dp,
        bottomSpacerHeight = 24.dp,
        learnMetrics = minOf(oldTax, newTax) to 0.0,
        verdictHeadline = verdictHeadline,
        verdictCardData = verdictCardData,
        chainInputs = mapOf(KEY_INCOME to annualIncome)
    ) {
        val tokens = LocalCalcHubTokens.current
        val newLabel = stringResource(TaxRegimeTab.NEW_FY26.labelRes)
        val oldLabel = stringResource(TaxRegimeTab.OLD_REGIME.labelRes)
        val selectedLabel = if (selectedRegime == TaxRegimeTab.NEW_FY26) newLabel else oldLabel

        SegmentedPillGroup(
            options = TaxRegimeTab.entries,
            selectedOption = selectedRegime,
            onOptionSelected = { selectedRegime = it },
            labelProvider = { if (it == TaxRegimeTab.NEW_FY26) newLabel else oldLabel },
            modifier = Modifier.fillMaxWidth()
        )

        CalcHubCard(useGradientBorder = true) {
            Text(
                text = stringResource(R.string.tax_estimated_header, selectedLabel.uppercase()),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.accentPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            OdometerText(
                text = inrFormat.format(shownTax),
                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = tokens.inkPrimary,
                highlightLedger = true,
                useDotMatrixInMatrixSkin = true
            )
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = tokens.cardBorder)
            Spacer(modifier = Modifier.height(10.dp))
            ResultRow(stringResource(R.string.tax_net_take_home), inrFormat.format(shownNet), isTotal = true)
            ResultRow(stringResource(R.string.tax_effective_rate), String.format(Locale.US, "%.1f%%", effectiveRate))
        }

        // Face-Off Comparison Banner
        Surface(
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = tokens.gainBg,
            border = BorderStroke(1.dp, tokens.gainInk.copy(alpha = 0.30f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (newRegimeWins) {
                            stringResource(R.string.tax_winner_new)
                        } else {
                            stringResource(R.string.tax_winner_old)
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.gainInk
                    )
                    Text(
                        text = stringResource(R.string.tax_saves_badge, compactDelta),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = tokens.gainInk
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = tokens.surfaceLowest
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = stringResource(R.string.tax_new_fy26_card),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.inkSecondary
                            )
                            Text(
                                text = formatCompactINR(newTax, inrFormat),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                color = tokens.inkPrimary
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = tokens.surfaceLowest
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = stringResource(R.string.tax_old_slabs_card),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.inkSecondary
                            )
                            Text(
                                text = formatCompactINR(oldTax, inrFormat),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                color = tokens.inkPrimary
                            )
                        }
                    }
                }
            }
        }

        CalcHubCard {
            CalculatorInput(
                label = stringResource(R.string.tax_gross_annual_income),
                value = annualIncome,
                onValueChange = { annualIncome = it },
                range = 300_000.0..10_000_000.0,
                symbol = "₹"
            )
            Spacer(modifier = Modifier.height(10.dp))
            CalculatorInput(
                label = stringResource(R.string.tax_old_deductions),
                value = deductions,
                onValueChange = { deductions = it },
                range = 0.0..1_000_000.0,
                symbol = "₹"
            )
        }

        InvestedReturnsDonutCard(
            invested = shownNet,
            returns = shownTax,
            investedLabel = stringResource(R.string.tax_donut_net_pay),
            returnsLabel = stringResource(R.string.label_tax),
            centerLabelText = stringResource(R.string.tax_donut_center),
            useGainLossColors = true
        )

        SnackbarHost(hostState = snackbarHostState)
    }
}
