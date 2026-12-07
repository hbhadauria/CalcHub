package com.hsb.calchub.ui.screens.credit_card_emi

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hsb.calchub.R
import com.hsb.calchub.domain.logic.CalculatorLogic
import com.hsb.calchub.ui.components.CalculatorInput
import com.hsb.calchub.ui.components.CalculatorScrollScaffold
import com.hsb.calchub.ui.components.DonutChartData
import com.hsb.calchub.ui.components.CalcHubCard
import com.hsb.calchub.ui.components.LearnPresetEffect
import com.hsb.calchub.ui.components.ResultRow
import com.hsb.calchub.ui.components.StandardDonutCard
import com.hsb.calchub.ui.components.rememberInrFormat
import com.hsb.calchub.ui.theme.LocalCalcHubTokens

/**
 * Screen comparing fixed monthly Credit Card payoff vs. paying only minimum due (5%).
 */
@Composable
fun CreditCardEmiCalculatorScreen(onBackClick: () -> Unit) {
    var balance by rememberSaveable { mutableDoubleStateOf(100_000.0) }
    var annualRate by rememberSaveable { mutableDoubleStateOf(36.0) }
    var monthlyPayment by rememberSaveable { mutableDoubleStateOf(10_000.0) }

    LearnPresetEffect(calculatorId = "credit_card_emi") { inputs ->
        inputs["balance"]?.let { balance = it.coerceIn(5_000.0, 2_000_000.0) }
        inputs["rate"]?.let { annualRate = it.coerceIn(12.0, 48.0) }
        inputs["payment"]?.let { monthlyPayment = it.coerceIn(1_000.0, 200_000.0) }
    }

    val result = remember(balance, annualRate, monthlyPayment) {
        CalculatorLogic.calculateCreditCardPayoff(balance, annualRate, monthlyPayment)
    }
    val currencyFormat = rememberInrFormat()

    CalculatorScrollScaffold(
        title = stringResource(R.string.cc_title),
        onBackClick = onBackClick,
        calculatorId = "credit_card_emi",
        learnMetrics = result.interestSaved to 0.0
    ) {
        val tokens = LocalCalcHubTokens.current
        CalcHubCard(modifier = Modifier.fillMaxWidth(), useGradientBorder = true) {
            if (result.willPayOffFixed) {
                ResultRow(
                    stringResource(R.string.cc_payoff_fixed),
                    stringResource(R.string.cc_months_format, result.fixedMonths),
                    isTotal = true
                )
                ResultRow(stringResource(R.string.cc_fixed_interest), currencyFormat.format(result.fixedTotalInterest))
                HorizontalDivider(color = tokens.cardBorder, modifier = Modifier.padding(vertical = 6.dp))
                ResultRow(
                    stringResource(R.string.cc_min_due_time),
                    stringResource(R.string.cc_months_format, result.minDueMonths)
                )
                ResultRow(stringResource(R.string.cc_min_due_interest), currencyFormat.format(result.minDueTotalInterest))
                ResultRow(stringResource(R.string.cc_interest_saved), currencyFormat.format(result.interestSaved))
            } else {
                Text(
                    text = stringResource(
                        R.string.cc_insufficient_warning,
                        currencyFormat.format(balance * annualRate / 1200.0)
                    ),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = tokens.lossInk
                )
            }
        }

        CalcHubCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CalculatorInput(stringResource(R.string.cc_card_balance), balance, { balance = it }, 5_000.0..2_000_000.0, "₹")
                CalculatorInput(stringResource(R.string.cc_annual_apr), annualRate, { annualRate = it }, 12.0..48.0, "%")
                CalculatorInput(stringResource(R.string.cc_monthly_payment), monthlyPayment, { monthlyPayment = it }, 1_000.0..200_000.0, "₹")
            }
        }

        if (result.willPayOffFixed) {
            StandardDonutCard(
                data = listOf(
                    DonutChartData(balance, tokens.chartStart, stringResource(R.string.label_principal)),
                    DonutChartData(result.fixedTotalInterest, tokens.lossInk, stringResource(R.string.label_interest))
                ),
                centerLabelText = stringResource(R.string.cc_donut_center)
            )
        }
    }
}
