package com.hsb.calchub.ui.learn

import android.graphics.Color
import com.hsb.calchub.domain.learn.CategoryMastery
import com.hsb.calchub.domain.learn.LearnCategory
import com.hsb.calchub.domain.learn.LearnRank
import com.hsb.calchub.domain.learn.LearnSummary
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
class MoneyIqCardRendererTest {

    private fun sampleSummary() = LearnSummary(
        totalXp = 185,
        maxXp = 1350,
        rank = LearnRank("compounding_scout", "Compounding Scout", 100, "Math beats guesswork."),
        nextRank = LearnRank("rupee_strategist", "Rupee Strategist", 300, "Level 3"),
        rankProgressPct = 43,
        insightsDone = 8,
        insightsTotal = 42,
        missionsDone = 3,
        missionsTotal = 12,
        guessesDone = 4,
        guessesTotal = 10,
        mythsDone = 5,
        mythsTotal = 12,
        mythsCorrect = 4,
        playbooksDone = 1,
        playbooksTotal = 5,
        overallPct = 26,
        medals = emptyList()
    )

    private fun sampleMastery() = listOf(
        CategoryMastery(LearnCategory.INVESTMENT, "Investment", 4, 10, 40),
        CategoryMastery(LearnCategory.LOAN, "Loan", 2, 8, 25),
        CategoryMastery(LearnCategory.TAX, "Tax", 1, 6, 17),
        CategoryMastery(LearnCategory.RETIREMENT, "Retirement", 0, 5, 0),
        CategoryMastery(LearnCategory.TRADING, "Trading", 1, 4, 25),
        CategoryMastery(LearnCategory.OTHER, "Other", 0, 5, 0)
    )

    @Test
    fun renderBitmap_minimalBlackIsStrictlyNeutralMonochrome_andAuroraRendersCleanly() {
        val summary = sampleSummary()
        val mastery = sampleMastery()

        val auroraBitmap = MoneyIqCardRenderer.renderBitmap(summary, mastery, CalcHubSkin.AURORA)
        assertEquals(1080, auroraBitmap.width)
        assertEquals(600, auroraBitmap.height)
        auroraBitmap.recycle()

        val monoBitmap = MoneyIqCardRenderer.renderBitmap(summary, mastery, CalcHubSkin.MINIMAL_BLACK)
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
        val bitmap = MoneyIqCardRenderer.renderBitmap(sampleSummary(), sampleMastery(), CalcHubSkin.AURORA)
        val tempDir = Files.createTempDirectory("calchub_card_test").toFile()
        val outFile = File(tempDir, "nested/card.png")
        try {
            MoneyIqCardRenderer.writeCardPng(bitmap, outFile)
            assertTrue("Expected PNG file to exist", outFile.exists())
            assertTrue("Expected non-empty PNG output", outFile.length() > 0L)
            assertTrue("Expected bitmap to be recycled after write", bitmap.isRecycled)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun writeCardPng_recyclesBitmapEvenWhenWriteFails() {
        val bitmap = MoneyIqCardRenderer.renderBitmap(sampleSummary(), sampleMastery(), CalcHubSkin.AURORA)
        val existingDir = Files.createTempDirectory("calchub_card_fail_test").toFile()
        try {
            try {
                MoneyIqCardRenderer.writeCardPng(bitmap, existingDir)
                fail("Expected IOException when target path is a directory")
            } catch (_: IOException) {
                assertTrue("Expected bitmap to be recycled in finally block on failure", bitmap.isRecycled)
            }
        } finally {
            existingDir.deleteRecursively()
        }
    }
}
