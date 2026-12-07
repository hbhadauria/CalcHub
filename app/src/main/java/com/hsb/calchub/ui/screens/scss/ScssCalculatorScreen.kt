package com.hsb.calchub.ui.screens.scss

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.hsb.calchub.R
import com.hsb.calchub.domain.logic.CalculatorLogic
import com.hsb.calchub.ui.components.CalculatorInput
import com.hsb.calchub.ui.components.InvestedReturnsDonutCard
import com.hsb.calchub.ui.components.LearnPresetEffect
import com.hsb.calchub.ui.components.ResultRow
import com.hsb.calchub.ui.components.StandardResultsCalculatorLayout
import com.hsb.calchub.ui.components.rememberInrFormat

/**
 * Screen for Senior Citizen Savings Scheme (SCSS) calculation.
 */
@Composable
fun ScssCalculatorScreen(onBackClick: () -> Unit) {
    var investment by rememberSaveable { mutableDoubleStateOf(500000.0) }
    var interestRate by rememberSaveable { mutableDoubleStateOf(8.2) }

    LearnPresetEffect(calculatorId = "scss") { inputs ->
        inputs["principal"]?.let { investment = it.coerceIn(1_000.0, 3_000_000.0) }
        inputs["rate"]?.let { interestRate = it.coerceIn(1.0, 15.0) }
    }
    val results = remember(investment, interestRate) {
        CalculatorLogic.calculateSCSS(investment, interestRate)
    }
    val currencyFormat = rememberInrFormat(maxFractionDigits = 2)

    StandardResultsCalculatorLayout(
        title = stringResource(R.string.scss_title),
        calculatorId = "scss",
        onBackClick = onBackClick,
        resultsContent = {
            ResultRow(stringResource(R.string.label_investment), currencyFormat.format(results.first))
            ResultRow(stringResource(R.string.scss_total_interest), currencyFormat.format(results.second))
            ResultRow(stringResource(R.string.label_maturity_value), currencyFormat.format(results.third), isTotal = true)
        },
        inputsContent = {
            CalculatorInput(stringResource(R.string.label_investment_amount), investment, { investment = it }, 1000.0..3000000.0, "₹")
            CalculatorInput(stringResource(R.string.label_interest_rate), interestRate, { interestRate = it }, 1.0..15.0, "%")
        },
        footerContent = {
            InvestedReturnsDonutCard(
                invested = investment,
                returns = results.second,
                investedLabel = stringResource(R.string.label_principal),
                returnsLabel = stringResource(R.string.label_interest)
            )
        }
    )
}
