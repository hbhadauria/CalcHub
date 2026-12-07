package com.hsb.calchub.ui.screens.stock_average

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.hsb.calchub.ui.components.CalcHubCard
import com.hsb.calchub.ui.components.LearnPresetEffect
import com.hsb.calchub.ui.components.ResultRow
import com.hsb.calchub.ui.components.rememberInrFormat
import com.hsb.calchub.ui.theme.LocalCalcHubTokens

/**
 * Screen for Stock Average calculation.
 */
@Composable
fun StockAverageCalculatorScreen(onBackClick: () -> Unit) {
    var firstQuantity by rememberSaveable { mutableDoubleStateOf(100.0) }
    var firstPrice by rememberSaveable { mutableDoubleStateOf(150.0) }
    var secondQuantity by rememberSaveable { mutableDoubleStateOf(50.0) }
    var secondPrice by rememberSaveable { mutableDoubleStateOf(120.0) }

    LearnPresetEffect(calculatorId = "stock_average") { inputs ->
        inputs["q1"]?.let { firstQuantity = it.coerceIn(1.0, 10_000.0) }
        inputs["p1"]?.let { firstPrice = it.coerceIn(1.0, 100_000.0) }
        inputs["q2"]?.let { secondQuantity = it.coerceIn(1.0, 10_000.0) }
        inputs["p2"]?.let { secondPrice = it.coerceIn(1.0, 100_000.0) }
    }
    val results = remember(firstQuantity, firstPrice, secondQuantity, secondPrice) {
        CalculatorLogic.calculateStockAverage(firstQuantity, firstPrice, secondQuantity, secondPrice)
    }
    val currencyFormat = rememberInrFormat(maxFractionDigits = 2)

    CalculatorScrollScaffold(
        title = stringResource(R.string.stock_avg_title),
        onBackClick = onBackClick,
        calculatorId = "stock_average"
    ) {
        val tokens = LocalCalcHubTokens.current
        CalcHubCard(modifier = Modifier.fillMaxWidth(), useGradientBorder = true) {
            ResultRow(
                stringResource(R.string.stock_avg_total_qty),
                stringResource(R.string.stock_avg_shares_format, results.first)
            )
            ResultRow(stringResource(R.string.stock_avg_price), currencyFormat.format(results.second), isTotal = true)
            ResultRow(stringResource(R.string.label_total_investment), currencyFormat.format(results.third))
        }

        CalcHubCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.stock_avg_first_purchase),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.accentPrimary
                )
                CalculatorInput(stringResource(R.string.label_quantity), firstQuantity, { firstQuantity = it }, 1.0..10000.0, "Qty")
                CalculatorInput(stringResource(R.string.label_price_per_share), firstPrice, { firstPrice = it }, 1.0..100000.0, "₹", allowDecimal = true)

                HorizontalDivider(color = tokens.cardBorder)

                Text(
                    text = stringResource(R.string.stock_avg_second_purchase),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = tokens.accentPrimary
                )
                CalculatorInput(stringResource(R.string.label_quantity), secondQuantity, { secondQuantity = it }, 1.0..10000.0, "Qty")
                CalculatorInput(stringResource(R.string.label_price_per_share), secondPrice, { secondPrice = it }, 1.0..100000.0, "₹", allowDecimal = true)
            }
        }
    }
}
