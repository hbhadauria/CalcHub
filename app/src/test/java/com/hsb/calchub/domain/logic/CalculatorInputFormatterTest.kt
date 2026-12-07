package com.hsb.calchub.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorInputFormatterTest {

    @Test
    fun defaultAllowDecimal_allowsOnlyPercentageByDefault() {
        assertTrue(CalculatorInputFormatter.defaultAllowDecimal("%"))
        assertFalse(CalculatorInputFormatter.defaultAllowDecimal("₹"))
        assertFalse(CalculatorInputFormatter.defaultAllowDecimal("Yr"))
        assertFalse(CalculatorInputFormatter.defaultAllowDecimal("Mo"))
        assertFalse(CalculatorInputFormatter.defaultAllowDecimal("Qty"))
        assertFalse(CalculatorInputFormatter.defaultAllowDecimal("Hr"))
        assertFalse(CalculatorInputFormatter.defaultAllowDecimal("Wk"))
        assertFalse(CalculatorInputFormatter.defaultAllowDecimal("/yr"))
        assertFalse(CalculatorInputFormatter.defaultAllowDecimal("x"))
    }

    @Test
    fun defaultStep_scalesWithRangeAndUnit() {
        assertEquals(0.01, CalculatorInputFormatter.defaultStep(0.01..1.0, "%", true), 0.0001)
        assertEquals(0.1, CalculatorInputFormatter.defaultStep(2.5..6.0, "%", true), 0.0001)
        assertEquals(0.5, CalculatorInputFormatter.defaultStep(1.0..30.0, "%", true), 0.0001)
        assertEquals(1.0, CalculatorInputFormatter.defaultStep(1.0..100_000.0, "₹", true), 0.0001)

        assertEquals(1.0, CalculatorInputFormatter.defaultStep(1.0..40.0, "Yr", false), 0.0001)
        assertEquals(10.0, CalculatorInputFormatter.defaultStep(1.0..10_000.0, "Qty", false), 0.0001)

        assertEquals(100.0, CalculatorInputFormatter.defaultStep(1_000.0..5_000.0, "₹", false), 0.0001)
        assertEquals(500.0, CalculatorInputFormatter.defaultStep(500.0..100_000.0, "₹", false), 0.0001)
        assertEquals(1_000.0, CalculatorInputFormatter.defaultStep(0.0..200_000.0, "₹", false), 0.0001)
        assertEquals(5_000.0, CalculatorInputFormatter.defaultStep(5_000.0..2_000_000.0, "₹", false), 0.0001)
        assertEquals(10_000.0, CalculatorInputFormatter.defaultStep(1_000.0..10_000_000.0, "₹", false), 0.0001)
        assertEquals(50_000.0, CalculatorInputFormatter.defaultStep(100_000.0..50_000_000.0, "₹", false), 0.0001)
    }

    @Test
    fun snapToStep_roundsCleanlyAndGuardsNonFiniteAndBounds() {
        val sipRange = 500.0..100_000.0
        assertEquals(15_000.0, CalculatorInputFormatter.snapToStep(14_783.42, sipRange, 500.0, false), 0.0001)
        assertEquals(500.0, CalculatorInputFormatter.snapToStep(Double.NaN, sipRange, 500.0, false), 0.0001)
        assertEquals(100_000.0, CalculatorInputFormatter.snapToStep(Double.POSITIVE_INFINITY, sipRange, 500.0, false), 0.0001)

        val rateRange = 1.0..30.0
        assertEquals(12.5, CalculatorInputFormatter.snapToStep(12.48, rateRange, 0.5, true), 0.0001)
        assertEquals(0.03, CalculatorInputFormatter.snapToStep(0.032, 0.01..1.0, 0.01, true), 0.0001)

        val lumpsumRange = 1_000.0..10_000_000.0
        assertEquals(1_000.0, CalculatorInputFormatter.snapToStep(1_200.0, lumpsumRange, 10_000.0, false), 0.0001)
        assertEquals(20_000.0, CalculatorInputFormatter.snapToStep(21_400.0, lumpsumRange, 10_000.0, false), 0.0001)
    }

    @Test
    fun sanitizeInputText_stripsDecimalsForIntegerFieldsAndExtraDotsForDecimalFields() {
        assertEquals("12500", CalculatorInputFormatter.sanitizeInputText("12.500", allowDecimal = false))
        assertEquals("1234", CalculatorInputFormatter.sanitizeInputText("12abc3.4", allowDecimal = false))

        assertEquals("12.5", CalculatorInputFormatter.sanitizeInputText("12.5", allowDecimal = true))
        assertEquals("12.53", CalculatorInputFormatter.sanitizeInputText("12.5.3", allowDecimal = true))
        assertEquals("12.", CalculatorInputFormatter.sanitizeInputText("12.", allowDecimal = true))
    }

    @Test
    fun formatInputNumber_formatsIntegersAndDecimalsPredictably() {
        assertEquals("0", CalculatorInputFormatter.formatInputNumber(Double.NaN, true))
        assertEquals("13", CalculatorInputFormatter.formatInputNumber(12.6, allowDecimal = false))
        assertEquals("12.5", CalculatorInputFormatter.formatInputNumber(12.50, allowDecimal = true))
        assertEquals("12", CalculatorInputFormatter.formatInputNumber(12.0, allowDecimal = true))
        assertEquals("0.03", CalculatorInputFormatter.formatInputNumber(0.03, allowDecimal = true))
    }
}
