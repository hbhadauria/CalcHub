package com.hsb.calchub.ui.screens.post_office_mis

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
import com.hsb.calchub.ui.components.LearnPresetEffect
import com.hsb.calchub.ui.components.ResultRow
import com.hsb.calchub.ui.components.StandardResultsCalculatorLayout
import com.hsb.calchub.ui.components.rememberInrFormat

/**
 * Screen for Post Office Monthly Income Scheme (MIS) calculation.
 */
@Composable
fun PostOfficeMisCalculatorScreen(onBackClick: () -> Unit) {
    var investment by rememberSaveable { mutableDoubleStateOf(450000.0) }
    var interestRate by rememberSaveable { mutableDoubleStateOf(7.4) }

    LearnPresetEffect(calculatorId = "post_office_mis") { inputs ->
        inputs["principal"]?.let { investment = it.coerceIn(1_000.0, 1_500_000.0) }
        inputs["rate"]?.let { interestRate = it.coerceIn(1.0, 15.0) }
    }
    val results = remember(investment, interestRate) {
        CalculatorLogic.calculatePostOfficeMIS(investment, interestRate)
    }
    val currencyFormat = rememberInrFormat(maxFractionDigits = 2)

    StandardResultsCalculatorLayout(
        title = stringResource(R.string.pomis_title),
        calculatorId = "post_office_mis",
        onBackClick = onBackClick,
        resultsContent = {
            ResultRow(stringResource(R.string.label_investment), currencyFormat.format(results.first))
            ResultRow(stringResource(R.string.pomis_monthly_income), currencyFormat.format(results.second), isTotal = true)
            ResultRow(stringResource(R.string.pomis_total_income), currencyFormat.format(results.third))
        },
        inputsContent = {
            CalculatorInput(stringResource(R.string.label_investment_amount), investment, { investment = it }, 1000.0..1500000.0, "₹")
            CalculatorInput(stringResource(R.string.label_interest_rate), interestRate, { interestRate = it }, 1.0..15.0, "%")
        }
    )
}
