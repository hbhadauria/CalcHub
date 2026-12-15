package com.hsb.calchub.ui.learn

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.hsb.calchub.R
import com.hsb.calchub.domain.learn.CategoryMastery
import com.hsb.calchub.domain.learn.LearnCategory
import com.hsb.calchub.domain.learn.LearnSummary
import com.hsb.calchub.ui.theme.CalcHubSkin
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * Generates and shares an offline 1080×600 Money IQ Card PNG via Android [Canvas] and [FileProvider].
 * Adapts to neutral monochrome in [CalcHubSkin.MINIMAL_BLACK] and Obsidian Aurora otherwise.
 */
object MoneyIqCardRenderer {

    private const val WIDTH = 1080f
    private const val HEIGHT = 600f
    private const val HEX_WHITE = "#FFFFFF"
    private const val HEX_AURORA_INK = "#F5F7FF"

    private fun primaryTextColor(monochrome: Boolean): Int =
        Color.parseColor(if (monochrome) HEX_WHITE else HEX_AURORA_INK)

    private fun categoryAccentColor(cat: LearnCategory, monochrome: Boolean): Int {
        if (monochrome) return Color.parseColor("#E5E5E5")
        return when (cat) {
            LearnCategory.INVESTMENT -> Color.parseColor("#2DD4BF")
            LearnCategory.LOAN -> Color.parseColor("#F59E0B")
            LearnCategory.TAX -> Color.parseColor("#38BDF8")
            LearnCategory.RETIREMENT -> Color.parseColor("#FB7185")
            LearnCategory.TRADING -> Color.parseColor("#A3E635")
            LearnCategory.OTHER -> Color.parseColor("#60A5FA")
        }
    }

    fun renderBitmap(
        summary: LearnSummary,
        mastery: List<CategoryMastery>,
        skin: CalcHubSkin
    ): Bitmap {
        val monochrome = skin == CalcHubSkin.MINIMAL_BLACK
        val bitmap = Bitmap.createBitmap(WIDTH.toInt(), HEIGHT.toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        drawBackground(canvas, monochrome)
        drawHeaderAndXp(canvas, summary, monochrome)
        drawStatBoxes(canvas, summary, monochrome)
        drawMasteryRings(canvas, mastery, monochrome)
        drawFooter(canvas, summary, monochrome)

        return bitmap
    }

    internal fun writeCardPng(bitmap: Bitmap, targetFile: File) {
        try {
            targetFile.parentFile?.mkdirs()
            FileOutputStream(targetFile).use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    throw IOException("Failed to compress Money IQ card PNG")
                }
            }
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    fun shareCard(
        context: Context,
        summary: LearnSummary,
        mastery: List<CategoryMastery>,
        skin: CalcHubSkin
    ): Boolean = runCatching {
        val bitmap = renderBitmap(summary, mastery, skin)
        val shareDir = File(context.cacheDir, "share")
        val file = File(shareDir, "calchub-money-iq.png")
        writeCardPng(bitmap, file)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val text = context.getString(
            R.string.learn_share_card_text,
            summary.rank.title,
            summary.totalXp,
            summary.overallPct
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.learn_share_card_subject))
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(
            shareIntent,
            context.getString(R.string.learn_share_card_chooser)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.getOrElse { false }

    private fun drawBackground(canvas: Canvas, monochrome: Boolean) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        if (monochrome) {
            bgPaint.color = Color.parseColor("#000000")
            canvas.drawRect(0f, 0f, WIDTH, HEIGHT, bgPaint)
        } else {
            bgPaint.shader = LinearGradient(
                0f,
                0f,
                WIDTH,
                HEIGHT,
                intArrayOf(
                    Color.parseColor("#06080E"),
                    Color.parseColor("#0D1322"),
                    Color.parseColor("#12182E")
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, WIDTH, HEIGHT, bgPaint)

            val orb1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    160f,
                    110f,
                    280f,
                    Color.argb(61, 45, 212, 191),
                    Color.argb(0, 45, 212, 191),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, 600f, 420f, orb1)

            val orb2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    920f,
                    480f,
                    300f,
                    Color.argb(61, 139, 92, 246),
                    Color.argb(0, 139, 92, 246),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(520f, 180f, WIDTH, HEIGHT, orb2)
        }

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(42, 255, 255, 255)
        }
        canvas.drawRoundRect(RectF(28f, 28f, WIDTH - 28f, HEIGHT - 28f), 28f, 28f, borderPaint)
    }

    private fun drawHeaderAndXp(canvas: Canvas, summary: LearnSummary, monochrome: Boolean) {
        val accent = if (monochrome) Color.parseColor("#F5F5F5") else Color.parseColor("#34D399")
        val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 17f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("CALCHUB LEARN LAB · 100% OFFLINE CARD", 64f, 82f, eyebrowPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryTextColor(monochrome)
            textSize = 44f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(summary.rank.title, 64f, 138f, titlePaint)

        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (monochrome) Color.parseColor("#B3B3B3") else Color.parseColor("#B6C0D9")
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(summary.rank.tagline, 64f, 174f, tagPaint)

        val xpRect = RectF(820f, 64f, 1016f, 126f)
        val xpFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (monochrome) Color.argb(26, 255, 255, 255) else Color.argb(36, 52, 211, 153)
        }
        val xpStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            color = if (monochrome) Color.argb(95, 255, 255, 255) else Color.argb(115, 52, 211, 153)
        }
        canvas.drawRoundRect(xpRect, 18f, 18f, xpFill)
        canvas.drawRoundRect(xpRect, 18f, 18f, xpStroke)

        val xpTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("${summary.totalXp} XP", xpRect.centerX(), 104f, xpTextPaint)
    }

    private fun drawStatBoxes(canvas: Canvas, summary: LearnSummary, monochrome: Boolean) {
        val stats = listOf(
            "INSIGHTS" to "${summary.insightsDone}/${summary.insightsTotal}",
            "MISSIONS" to "${summary.missionsDone}/${summary.missionsTotal}",
            "MYTHS" to "${summary.mythsDone}/${summary.mythsTotal}",
            "GUESSES" to "${summary.guessesDone}/${summary.guessesTotal}"
        )
        val boxFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(15, 255, 255, 255)
        }
        val boxStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = Color.argb(30, 255, 255, 255)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (monochrome) Color.parseColor("#9A9A9A") else Color.parseColor("#8C97B4")
            textSize = 15f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryTextColor(monochrome)
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        stats.forEachIndexed { idx, (label, value) ->
            val x = 64f + idx * 242f
            val y = 212f
            val rect = RectF(x, y, x + 224f, y + 92f)
            canvas.drawRoundRect(rect, 18f, 18f, boxFill)
            canvas.drawRoundRect(rect, 18f, 18f, boxStroke)
            canvas.drawText(label, x + 20f, y + 34f, labelPaint)
            canvas.drawText(value, x + 20f, y + 72f, valPaint)
        }
    }

    private fun drawMasteryRings(
        canvas: Canvas,
        mastery: List<CategoryMastery>,
        monochrome: Boolean
    ) {
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 9f
            color = Color.argb(32, 255, 255, 255)
        }
        val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryTextColor(monochrome)
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (monochrome) Color.parseColor("#B3B3B3") else Color.parseColor("#B6C0D9")
            textSize = 15f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        mastery.take(6).forEachIndexed { idx, cat ->
            val cx = 136f + idx * 160f
            val cy = 408f
            val r = 44f
            val oval = RectF(cx - r, cy - r, cx + r, cy + r)
            canvas.drawArc(oval, 0f, 360f, false, trackPaint)
            if (cat.pct > 0) {
                val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 9f
                    strokeCap = Paint.Cap.ROUND
                    color = categoryAccentColor(cat.category, monochrome)
                }
                canvas.drawArc(oval, -90f, (360f * cat.pct) / 100f, false, arcPaint)
            }
            canvas.drawText("${cat.pct}%", cx, cy + 7f, pctPaint)
            canvas.drawText(cat.label, cx, cy + 72f, lblPaint)
        }
    }

    private fun drawFooter(canvas: Canvas, summary: LearnSummary, monochrome: Boolean) {
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (monochrome) Color.parseColor("#8A8A8A") else Color.parseColor("#8C97B4")
            textSize = 15f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(
            "Playbooks: ${summary.playbooksDone}/${summary.playbooksTotal} · Overall Mastery: ${summary.overallPct}% · Educational Math Only",
            64f,
            538f,
            footerPaint
        )
    }
}
