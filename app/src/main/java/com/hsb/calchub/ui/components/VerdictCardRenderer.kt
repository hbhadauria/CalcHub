package com.hsb.calchub.ui.components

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
import com.hsb.calchub.domain.logic.VerdictCardData
import com.hsb.calchub.ui.theme.CalcHubSkin
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * Generates and shares an offline 1080x600 financial summary card PNG via Android [Canvas]
 * and non-exported [FileProvider]. Adapts strictly to monochrome in [CalcHubSkin.MINIMAL_BLACK]
 * and warm paper in [CalcHubSkin.LEDGER].
 */
object VerdictCardRenderer {

    private const val WIDTH = 1080f
    private const val HEIGHT = 600f
    private const val MAX_HEADLINE_WIDTH = 948f

    private data class CardColors(
        val bgStart: Int,
        val bgEnd: Int,
        val panelBg: Int,
        val border: Int,
        val inkPrimary: Int,
        val inkSecondary: Int,
        val inkMuted: Int,
        val accent: Int,
        val glow: Boolean
    )

    private fun resolveColors(skin: CalcHubSkin): CardColors = when (skin) {
        CalcHubSkin.MINIMAL_BLACK -> CardColors(
            bgStart = Color.BLACK,
            bgEnd = Color.BLACK,
            panelBg = Color.argb(18, 255, 255, 255),
            border = Color.argb(46, 255, 255, 255),
            inkPrimary = Color.WHITE,
            inkSecondary = Color.parseColor("#D4D4D4"),
            inkMuted = Color.parseColor("#9E9E9E"),
            accent = Color.WHITE,
            glow = false
        )
        CalcHubSkin.LEDGER -> CardColors(
            bgStart = Color.parseColor("#F6F2E9"),
            bgEnd = Color.parseColor("#EFEAE0"),
            panelBg = Color.parseColor("#FFFDF8"),
            border = Color.parseColor("#DDD5C5"),
            inkPrimary = Color.parseColor("#171614"),
            inkSecondary = Color.parseColor("#57534E"),
            inkMuted = Color.parseColor("#635E54"),
            accent = Color.parseColor("#0F5C44"),
            glow = false
        )
        else -> CardColors(
            bgStart = Color.parseColor("#06080E"),
            bgEnd = Color.parseColor("#12182E"),
            panelBg = Color.argb(16, 255, 255, 255),
            border = Color.argb(42, 255, 255, 255),
            inkPrimary = Color.parseColor("#F5F7FF"),
            inkSecondary = Color.parseColor("#B6C0D9"),
            inkMuted = Color.parseColor("#8C97B4"),
            accent = Color.parseColor("#34D399"),
            glow = true
        )
    }

    fun renderBitmap(data: VerdictCardData, skin: CalcHubSkin): Bitmap {
        val colors = resolveColors(skin)
        val bitmap = Bitmap.createBitmap(WIDTH.toInt(), HEIGHT.toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        drawBackground(canvas, colors)
        drawHeader(canvas, data, colors)
        drawPrimaryAndKpis(canvas, data, colors)
        drawFooter(canvas, colors)

        return bitmap
    }

    internal fun writeCardPng(bitmap: Bitmap, targetFile: File) {
        try {
            targetFile.parentFile?.mkdirs()
            FileOutputStream(targetFile).use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    throw IOException("Failed to compress verdict card PNG")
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
        data: VerdictCardData,
        skin: CalcHubSkin
    ): Boolean = runCatching {
        val bitmap = renderBitmap(data, skin)
        val shareDir = File(context.cacheDir, "share")
        val file = File(shareDir, "calchub-verdict.png")
        writeCardPng(bitmap, file)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_SUBJECT,
                context.getString(R.string.verdict_share_subject, data.calculatorTitle)
            )
            putExtra(Intent.EXTRA_TEXT, data.verdictHeadline)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(
            shareIntent,
            context.getString(R.string.verdict_share_chooser)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.getOrElse { false }

    private fun drawBackground(canvas: Canvas, colors: CardColors) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        if (colors.bgStart == colors.bgEnd) {
            bgPaint.color = colors.bgStart
        } else {
            bgPaint.shader = LinearGradient(
                0f,
                0f,
                WIDTH,
                HEIGHT,
                colors.bgStart,
                colors.bgEnd,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH, HEIGHT, bgPaint)

        if (colors.glow) {
            val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    160f,
                    110f,
                    280f,
                    Color.argb(56, 45, 212, 191),
                    Color.argb(0, 45, 212, 191),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, 620f, 420f, orbPaint)
        }

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = colors.border
        }
        canvas.drawRoundRect(RectF(28f, 28f, WIDTH - 28f, HEIGHT - 28f), 26f, 26f, borderPaint)
    }

    private fun drawHeader(canvas: Canvas, data: VerdictCardData, colors: CardColors) {
        val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.accent
            textSize = 15f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("CALCHUB · OFFLINE FINANCIAL SUMMARY", 64f, 78f, eyebrowPaint)

        val pillRect = RectF(852f, 52f, 1016f, 88f)
        canvas.drawRoundRect(pillRect, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.panelBg })
        canvas.drawRoundRect(
            pillRect,
            18f,
            18f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1f
                color = colors.border
            }
        )
        val catPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.inkSecondary
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(data.categoryLabel.uppercase().take(16), pillRect.centerX(), 75f, catPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.inkPrimary
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(data.calculatorTitle, 64f, 128f, titlePaint)

        val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.inkSecondary
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        drawWrappedHeadline(canvas, data.verdictHeadline, headlinePaint)
    }

    private fun drawWrappedHeadline(canvas: Canvas, text: String, paint: Paint) {
        val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
        var line = ""
        var row = 0
        for (word in words) {
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(candidate) > MAX_HEADLINE_WIDTH && line.isNotEmpty()) {
                if (row == 1) {
                    canvas.drawText("$line...", 64f, 194f, paint)
                    return
                }
                canvas.drawText(line, 64f, 166f, paint)
                line = word
                row = 1
            } else {
                line = candidate
            }
        }
        if (line.isNotEmpty() && row < 2) {
            canvas.drawText(line, 64f, 166f + row * 28f, paint)
        }
    }

    private fun drawPrimaryAndKpis(canvas: Canvas, data: VerdictCardData, colors: CardColors) {
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.inkMuted
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(data.primaryLabel.uppercase(), 64f, 246f, labelPaint)

        val primaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.accent
            textSize = 48f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(data.primaryValue, 64f, 300f, primaryPaint)

        val boxFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.panelBg }
        val boxStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = colors.border
        }
        val kpiValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.inkPrimary
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        data.kpis.take(3).forEachIndexed { idx, (label, value) ->
            val x = 64f + idx * 324f
            val y = 344f
            val rect = RectF(x, y, x + 304f, y + 110f)
            canvas.drawRoundRect(rect, 16f, 16f, boxFill)
            canvas.drawRoundRect(rect, 16f, 16f, boxStroke)
            canvas.drawText(label.uppercase().take(24), x + 20f, y + 36f, labelPaint)
            canvas.drawText(value.take(20), x + 20f, y + 80f, kpiValPaint)
        }
    }

    private fun drawFooter(canvas: Canvas, colors: CardColors) {
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.inkMuted
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(
            "CalcHub · 100% Offline Financial Calculator · Educational Estimate Only",
            64f,
            538f,
            footerPaint
        )
    }
}
