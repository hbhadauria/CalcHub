package com.hsb.calchub.ui.screens.capital_gains

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hsb.calchub.R
import com.hsb.calchub.domain.logic.CalculatorLogic
import com.hsb.calchub.ui.components.CalculatorInput
import com.hsb.calchub.ui.components.CalculatorScrollScaffold
import com.hsb.calchub.ui.components.FinanceTermTooltip
import com.hsb.calchub.ui.components.InvestedReturnsDonutCard
import com.hsb.calchub.ui.components.CalcHubCard
import com.hsb.calchub.ui.components.LearnPresetEffect
import com.hsb.calchub.ui.components.ResultRow
import com.hsb.calchub.ui.components.SegmentedPillGroup
import com.hsb.calchub.ui.components.rememberInrFormat
import com.hsb.calchub.ui.theme.LocalCalcHubTokens
import java.util.Locale
import kotlin.math.roundToInt

private enum class AssetTypeOption(@StringRes val labelRes: Int, val isEquity: Boolean) {
    EQUITY(R.string.cap_gains_asset_equity, true),
    OTHER(R.string.cap_gains_asset_debt, false)
}

/**
 * Screen for FY 2025-26 Short-Term and Long-Term Capital Gains Tax calculation.
 */
@Composable
fun CapitalGainsCalculatorScreen(onBackClick: () -> Unit) {
    val resources = LocalResources.current
    var assetType by rememberSaveable { mutableStateOf(AssetTypeOption.EQUITY) }
    var purchaseValue by rememberSaveable { mutableDoubleStateOf(300_000.0) }
    var saleValue by rememberSaveable { mutableDoubleStateOf(550_000.0) }
    var holdingMonths by rememberSaveable { mutableDoubleStateOf(18.0) }

    LearnPresetEffect(calculatorId = "capital_gains") { inputs ->
        inputs["buy"]?.let { purchaseValue = it.coerceIn(1_000.0, 10_000_000.0) }
        inputs["sell"]?.let { saleValue = it.coerceIn(1_000.0, 20_000_000.0) }
        inputs["months"]?.let { holdingMonths = it.coerceIn(1.0, 120.0) }
        inputs["equity"]?.let {
            assetType = if (it > 0.5) AssetTypeOption.EQUITY else AssetTypeOption.OTHER
        }
    }

    val result = remember(purchaseValue, saleValue, holdingMonths, assetType) {
        CalculatorLogic.calculateCapitalGains(
            purchaseValue = purchaseValue,
            saleValue = saleValue,
            holdingMonths = holdingMonths.roundToInt(),
            isEquity = assetType.isEquity
        )
    }
    val currencyFormat = rememberInrFormat()

    val shareSummary = remember(assetType, purchaseValue, saleValue, holdingMonths, result, resources) {
        val termLabel = resources.getString(
            if (result.isLongTerm) R.string.cap_gains_ltcg else R.string.cap_gains_stcg
        )
        val assetLabel = resources.getString(assetType.labelRes)
        resources.getString(
            R.string.cap_gains_share_body,
            assetLabel,
            termLabel,
            holdingMonths.roundToInt(),
            currencyFormat.format(result.capitalGain),
            currencyFormat.format(result.totalTax),
            currencyFormat.format(result.netProceeds)
        )
    }

    CalculatorScrollScaffold(
        title = stringResource(R.string.cap_gains_title),
        onBackClick = onBackClick,
        calculatorId = "capital_gains",
        shareSummary = shareSummary,
        learnMetrics = result.totalTax to 0.0
    ) {
        val tokens = LocalCalcHubTokens.current
        val equityLabel = stringResource(AssetTypeOption.EQUITY.labelRes)
        val debtLabel = stringResource(AssetTypeOption.OTHER.labelRes)
        SegmentedPillGroup(
            options = AssetTypeOption.entries,
            selectedOption = assetType,
            onOptionSelected = { assetType = it },
            labelProvider = { if (it == AssetTypeOption.EQUITY) equityLabel else debtLabel },
            modifier = Modifier.fillMaxWidth()
        )

        CalcHubCard(modifier = Modifier.fillMaxWidth(), useGradientBorder = true) {
            val termLabel = stringResource(
                if (result.isLongTerm) R.string.cap_gains_ltcg else R.string.cap_gains_stcg
            )
            Text(
                text = stringResource(
                    R.string.cap_gains_rate_badge,
                    termLabel,
                    String.format(Locale.US, "%.1f", result.baseRatePercent)
                ),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.accentPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            ResultRow(stringResource(R.string.cap_gains_gain_loss), currencyFormat.format(result.capitalGain))
            ResultRow(stringResource(R.string.cap_gains_taxable), currencyFormat.format(result.taxableGain))
            ResultRow(stringResource(R.string.cap_gains_tax_payable), currencyFormat.format(result.totalTax), isTotal = true)
            HorizontalDivider(color = tokens.cardBorder, modifier = Modifier.padding(vertical = 6.dp))
            ResultRow(stringResource(R.string.cap_gains_net_proceeds), currencyFormat.format(result.netProceeds))
        }

        CalcHubCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CalculatorInput(
                    label = stringResource(R.string.cap_gains_purchase_value),
                    value = purchaseValue,
                    onValueChange = { purchaseValue = it },
                    range = 1000.0..10_000_000.0,
                    symbol = "₹"
                )
                CalculatorInput(
                    label = stringResource(R.string.cap_gains_sale_value),
                    value = saleValue,
                    onValueChange = { saleValue = it },
                    range = 1000.0..20_000_000.0,
                    symbol = "₹"
                )
                CalculatorInput(
                    label = stringResource(R.string.cap_gains_holding_period),
                    value = holdingMonths,
                    onValueChange = { holdingMonths = it },
                    range = 1.0..120.0,
                    symbol = "Mo"
                )
                FinanceTermTooltip(
                    term = stringResource(R.string.cap_gains_tooltip_term),
                    explanation = stringResource(R.string.cap_gains_tooltip_body)
                )
            }
        }

        if (result.capitalGain > 0.0) {
            InvestedReturnsDonutCard(
                invested = (result.capitalGain - result.totalTax).coerceAtLeast(0.0),
                returns = result.totalTax,
                investedLabel = stringResource(R.string.cap_gains_donut_net),
                returnsLabel = stringResource(R.string.label_tax),
                centerLabelText = stringResource(R.string.cap_gains_donut_center),
                useGainLossColors = true
            )
        }
    }
}
