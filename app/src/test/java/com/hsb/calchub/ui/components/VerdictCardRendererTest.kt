package com.hsb.calchub.ui.components

import android.graphics.Color
import com.hsb.calchub.domain.logic.VerdictAndChaining
import com.hsb.calchub.domain.logic.VerdictCardData
import com.hsb.calchub.domain.model.allCalculators
import com.hsb.calchub.ui.theme.CalcHubSkin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.IOException
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
class VerdictCardRendererTest {

    private fun sampleCardData() = VerdictCardData(
        calculatorTitle = "SIP Calculator",
        categoryLabel = "Investment",
        verdictHeadline = "Investing ₹10,000/mo for 15y projects ₹50.46 L (₹32.46 L returns).",
        primaryLabel = "Estimated Value",
        primaryValue = "₹50.46 L",
        kpis = listOf(
            "Invested" to "₹18.00 L",
            "Returns" to "₹32.46 L",
            "Expected Return" to "12.0%"
        )
    )

    @Test
    fun renderBitmap_minimalBlackIsStrictlyNeutralMonochrome_andAuroraAndLedgerRenderCleanly() {
        val data = sampleCardData()

        for (skin in listOf(CalcHubSkin.AURORA, CalcHubSkin.LEDGER)) {
            val bitmap = VerdictCardRenderer.renderBitmap(data, skin)
            assertEquals(1080, bitmap.width)
            assertEquals(600, bitmap.height)
            bitmap.recycle()
        }

        val monoBitmap = VerdictCardRenderer.renderBitmap(data, CalcHubSkin.MINIMAL_BLACK)
        assertEquals(1080, monoBitmap.width)
        assertEquals(600, monoBitmap.height)

        val pixels = IntArray(monoBitmap.width * monoBitmap.height)
        monoBitmap.getPixels(pixels, 0, monoBitmap.width, 0, 0, monoBitmap.width, monoBitmap.height)
        for (px in pixels) {
            val r = Color.red(px)
            val g = Color.green(px)
            val b = Color.blue(px)
            assertTrue("Expected neutral monochrome pixel in MINIMAL_BLACK but found ($r,$g,$b)", r == g && g == b)
        }
        monoBitmap.recycle()
    }

    @Test
    fun writeCardPng_writesNonEmptyPngAndRecyclesBitmap() {
        val bitmap = VerdictCardRenderer.renderBitmap(sampleCardData(), CalcHubSkin.AURORA)
        val tempDir = Files.createTempDirectory("calchub_verdict_card_test").toFile()
        val outFile = File(tempDir, "nested/verdict.png")
        try {
            VerdictCardRenderer.writeCardPng(bitmap, outFile)
            assertTrue("Expected PNG file to exist", outFile.exists())
            assertTrue("Expected non-empty PNG output", outFile.length() > 0L)
            assertTrue("Expected bitmap to be recycled after write", bitmap.isRecycled)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun writeCardPng_recyclesBitmapEvenWhenWriteFails() {
        val bitmap = VerdictCardRenderer.renderBitmap(sampleCardData(), CalcHubSkin.LEDGER)
        val existingDir = Files.createTempDirectory("calchub_verdict_fail_test").toFile()
        try {
            try {
                VerdictCardRenderer.writeCardPng(bitmap, existingDir)
                fail("Expected IOException when target path is a directory")
            } catch (_: IOException) {
                assertTrue("Expected bitmap to be recycled even when write fails", bitmap.isRecycled)
            }
        } finally {
            existingDir.deleteRecursively()
        }
    }

    @Test
    fun chainedSteps_returnValidRoutesAndPrefillsAcrossFlagships() {
        val validRoutes = allCalculators.map { it.route }.toSet()
        val keyPrimary = "primary"
        val cases = listOf(
            "sip" to mapOf("monthly" to 15_000.0, "rate" to 12.0, "years" to 15.0),
            "home_loan_emi" to mapOf("principal" to 5_000_000.0, "rate" to 8.5, "years" to 20.0),
            "income_tax" to mapOf("income" to 1_800_000.0),
            "salary" to mapOf("ctc" to 1_500_000.0, keyPrimary to 102_000.0),
            "fire" to mapOf(keyPrimary to 30_000_000.0),
            "freelance_tax" to mapOf(keyPrimary to 120_000.0)
        )
        for ((route, inputs) in cases) {
            val steps = VerdictAndChaining.chainedStepsFor(route, inputs)
            assertTrue("Expected chained next steps for $route", steps.isNotEmpty())
            for (step in steps) {
                assertTrue(
                    "Invalid targetRoute ${step.targetRoute} from $route",
                    step.targetRoute in validRoutes
                )
                assertTrue("Expected non-blank title for $route step", step.title.isNotBlank())
                assertTrue("Expected non-empty prefillInputs for $route step", step.prefillInputs.isNotEmpty())
            }
        }
    }

    @Test
    fun defaultVerdictHeadline_returnsNonBlankForFlagshipsAndFallback() {
        assertTrue(VerdictAndChaining.defaultVerdictHeadline("sip", "SIP", "Builder").isNotBlank())
        assertTrue(VerdictAndChaining.defaultVerdictHeadline("scss", "SCSS", "Senior savings").contains("SCSS"))
    }
}
