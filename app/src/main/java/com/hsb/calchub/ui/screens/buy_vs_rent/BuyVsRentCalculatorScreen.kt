package com.hsb.calchub.ui.screens.buy_vs_rent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import com.hsb.calchub.domain.logic.loan.BuyVsRentCalculator
import com.hsb.calchub.ui.components.CalculatorInput
import com.hsb.calchub.ui.components.CalculatorScrollScaffold
import com.hsb.calchub.ui.components.FinanceTermTooltip
import com.hsb.calchub.ui.components.InvestedReturnsDonutCard
import com.hsb.calchub.ui.components.CalcHubCard
import com.hsb.calchub.ui.components.LearnPresetEffect
import com.hsb.calchub.ui.components.ResultRow
import com.hsb.calchub.ui.components.StarterPreset
import com.hsb.calchub.ui.components.StarterPresetChips
import com.hsb.calchub.ui.components.formatCompactINR
import com.hsb.calchub.ui.components.rememberInrFormat
import com.hsb.calchub.ui.theme.LocalCalcHubTokens
import kotlin.math.roundToInt

/**
 * Screen comparing home purchase wealth against renting + investing down payment and EMI surplus in a SIP.
 */
@Composable
fun BuyVsRentCalculatorScreen(onBackClick: () -> Unit) {
    val resources = LocalResources.current
    var propertyPrice by rememberSaveable { mutableDoubleStateOf(10_000_000.0) }
    var downPaymentPct by rememberSaveable { mutableDoubleStateOf(20.0) }
    var loanRatePct by rememberSaveable { mutableDoubleStateOf(8.5) }
    var tenureYears by rememberSaveable { mutableDoubleStateOf(20.0) }
    var monthlyRent by rememberSaveable { mutableDoubleStateOf(30_000.0) }
    var rentEscalationPct by rememberSaveable { mutableDoubleStateOf(6.0) }
    var propertyAppreciationPct by rememberSaveable { mutableDoubleStateOf(6.0) }
    var sipReturnPct by rememberSaveable { mutableDoubleStateOf(12.0) }

    LearnPresetEffect(calculatorId = "buy_vs_rent") { inputs ->
        inputs["price"]?.let { propertyPrice = it.coerceIn(2_000_000.0, 50_000_000.0) }
        inputs["rent"]?.let { monthlyRent = it.coerceIn(5_000.0, 250_000.0) }
        inputs["loanRate"]?.let { loanRatePct = it.coerceIn(6.0, 15.0) }
        inputs["appreciation"]?.let { propertyAppreciationPct = it.coerceIn(0.0, 15.0) }
        inputs["sipRate"]?.let { sipReturnPct = it.coerceIn(4.0, 20.0) }
        inputs["years"]?.let { tenureYears = it.coerceIn(5.0, 30.0) }
    }

    val result = remember(
        propertyPrice,
        downPaymentPct,
        loanRatePct,
        tenureYears,
        monthlyRent,
        rentEscalationPct,
        propertyAppreciationPct,
        sipReturnPct
    ) {
        CalculatorLogic.calculateBuyVsRent(
            BuyVsRentCalculator.BuyVsRentInput(
                propertyPrice = propertyPrice,
                downPaymentPct = downPaymentPct,
                loanRatePct = loanRatePct,
                tenureYears = tenureYears.roundToInt(),
                monthlyRent = monthlyRent,
                rentEscalationPct = rentEscalationPct,
                propertyAppreciationPct = propertyAppreciationPct,
                sipReturnPct = sipReturnPct
            )
        )
    }

    val currencyFormat = rememberInrFormat()

    val verdictText = if (result.isBuyingBetter) {
        stringResource(R.string.buy_vs_rent_buying_leads, formatCompactINR(result.wealthDifference, currencyFormat))
    } else {
        stringResource(R.string.buy_vs_rent_rent_leads, formatCompactINR(result.wealthDifference, currencyFormat))
    }

    val shareSummary = remember(propertyPrice, tenureYears, monthlyRent, result, verdictText, resources) {
        resources.getString(
            R.string.buy_vs_rent_share_body,
            formatCompactINR(propertyPrice, currencyFormat),
            currencyFormat.format(monthlyRent),
            tenureYears.roundToInt(),
            verdictText,
            formatCompactINR(result.buyNetWealth, currencyFormat),
            formatCompactINR(result.rentInvestNetWealth, currencyFormat)
        )
    }

    CalculatorScrollScaffold(
        title = stringResource(R.string.buy_vs_rent_title),
        onBackClick = onBackClick,
        calculatorId = "buy_vs_rent",
        shareSummary = shareSummary
    ) {
        val tokens = LocalCalcHubTokens.current
        CalcHubCard(modifier = Modifier.fillMaxWidth(), useGradientBorder = true) {
            Text(
                text = verdictText,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = tokens.accentPrimary
            )
            HorizontalDivider(color = tokens.cardBorder, modifier = Modifier.padding(vertical = 6.dp))
            ResultRow(
                stringResource(R.string.buy_vs_rent_buy_equity_row),
                formatCompactINR(result.buyNetWealth, currencyFormat),
                isTotal = result.isBuyingBetter
            )
            ResultRow(
                stringResource(R.string.buy_vs_rent_rent_sip_row),
                formatCompactINR(result.rentInvestNetWealth, currencyFormat),
                isTotal = !result.isBuyingBetter
            )
            ResultRow(stringResource(R.string.buy_vs_rent_monthly_emi_row), currencyFormat.format(result.monthlyEmi))
            ResultRow(stringResource(R.string.buy_vs_rent_total_rent_row), formatCompactINR(result.totalRentPaid, currencyFormat))
        }

        StarterPresetChips(
            presets = listOf(
                StarterPreset(stringResource(R.string.buy_vs_rent_preset_60l)) {
                    propertyPrice = 6_000_000.0
                    monthlyRent = 20_000.0
                },
                StarterPreset(stringResource(R.string.buy_vs_rent_preset_1_2cr)) {
                    propertyPrice = 12_000_000.0
                    monthlyRent = 38_000.0
                },
                StarterPreset(stringResource(R.string.buy_vs_rent_preset_2cr)) {
                    propertyPrice = 20_000_000.0
                    monthlyRent = 60_000.0
                }
            )
        )

        CalcHubCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CalculatorInput(stringResource(R.string.buy_vs_rent_property_price), propertyPrice, { propertyPrice = it }, 2_000_000.0..50_000_000.0, "₹")
                CalculatorInput(stringResource(R.string.buy_vs_rent_down_payment), downPaymentPct, { downPaymentPct = it }, 10.0..50.0, "%")
                CalculatorInput(stringResource(R.string.buy_vs_rent_loan_rate), loanRatePct, { loanRatePct = it }, 6.0..15.0, "%")
                CalculatorInput(stringResource(R.string.buy_vs_rent_horizon_tenure), tenureYears, { tenureYears = it }, 5.0..30.0, "Yr")
                CalculatorInput(stringResource(R.string.buy_vs_rent_monthly_rent), monthlyRent, { monthlyRent = it }, 5_000.0..250_000.0, "₹")
                CalculatorInput(stringResource(R.string.buy_vs_rent_rent_hike), rentEscalationPct, { rentEscalationPct = it }, 0.0..15.0, "%")
                CalculatorInput(stringResource(R.string.buy_vs_rent_appreciation), propertyAppreciationPct, { propertyAppreciationPct = it }, 0.0..15.0, "%")
                CalculatorInput(stringResource(R.string.buy_vs_rent_sip_return), sipReturnPct, { sipReturnPct = it }, 4.0..20.0, "%")
                FinanceTermTooltip(
                    term = stringResource(R.string.spend_vs_invest_tooltip_term),
                    explanation = stringResource(R.string.buy_vs_rent_tooltip_body)
                )
            }
        }

        InvestedReturnsDonutCard(
            invested = result.buyNetWealth,
            returns = result.rentInvestNetWealth,
            investedLabel = stringResource(R.string.buy_vs_rent_donut_buy),
            returnsLabel = stringResource(R.string.buy_vs_rent_donut_rent),
            centerLabelText = stringResource(R.string.buy_vs_rent_donut_center)
        )
    }
}
