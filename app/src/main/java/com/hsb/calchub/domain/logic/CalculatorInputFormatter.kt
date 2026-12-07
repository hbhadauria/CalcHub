package com.hsb.calchub.domain.logic

import java.util.Locale
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToLong

/**
 * Pure-Kotlin input precision, sanitization, and slider-step snapping rules for [CalculatorInput].
 * Allows decimals for `%` rate fields and explicit decimal overrides (e.g., share prices), while
 * enforcing integer precision and clean step increments across tenure/count/whole-rupee fields.
 */
object CalculatorInputFormatter {

    fun defaultAllowDecimal(symbol: String): Boolean = symbol == "%"

    fun defaultStep(
        range: ClosedFloatingPointRange<Double>,
        symbol: String,
        allowDecimal: Boolean
    ): Double {
        val span = (range.endInclusive - range.start).coerceAtLeast(0.0)
        if (allowDecimal) {
            return when {
                symbol == "%" && span <= 2.0 -> 0.01
                symbol == "%" && span <= 10.0 -> 0.1
                symbol == "%" -> 0.5
                else -> 1.0
            }
        }
        if (symbol != "₹") {
            return if (span <= 500.0) 1.0 else 10.0
        }
        return when {
            span <= 10_000.0 -> 100.0
            span <= 100_000.0 -> 500.0
            span <= 500_000.0 -> 1_000.0
            span <= 2_000_000.0 -> 5_000.0
            span <= 10_000_000.0 -> 10_000.0
            else -> 50_000.0
        }
    }

    fun snapToStep(
        raw: Double,
        range: ClosedFloatingPointRange<Double>,
        step: Double,
        allowDecimal: Boolean
    ): Double {
        if (raw.isNaN()) return range.start
        if (raw.isInfinite()) return if (raw > 0.0) range.endInclusive else range.start
        val stepped = if (step.isFinite() && step > 0.0) {
            if (raw <= range.start + step * 0.25) {
                range.start
            } else {
                round(raw / step) * step
            }
        } else {
            raw
        }
        val clamped = stepped.coerceIn(range.start, range.endInclusive)
        return if (!allowDecimal) {
            clamped.roundToLong().toDouble().coerceIn(range.start, range.endInclusive)
        } else {
            (round(clamped * 100.0) / 100.0).coerceIn(range.start, range.endInclusive)
        }
    }

    fun sanitizeInputText(raw: String, allowDecimal: Boolean): String {
        if (!allowDecimal) return raw.filter { it.isDigit() }
        val sb = StringBuilder(raw.length)
        var seenDot = false
        for (ch in raw) {
            if (ch.isDigit()) {
                sb.append(ch)
            } else if (ch == '.' && !seenDot) {
                sb.append(ch)
                seenDot = true
            }
        }
        return sb.toString()
    }

    fun formatInputNumber(value: Double, allowDecimal: Boolean = true): String {
        if (!value.isFinite()) return "0"
        if (!allowDecimal) return value.roundToLong().toString()
        val rounded = value.roundToLong().toDouble()
        return if (abs(value - rounded) < 0.005) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
    }
}
