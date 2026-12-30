package com.kiki.app.ui.handwriting

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.kiki.app.R
import com.kiki.app.data.model.CheckboxStyle
import com.kiki.app.data.model.HandwritingStyle
import com.kiki.app.data.model.InkColor
import com.kiki.app.data.model.PaperTemplate
import com.kiki.app.data.model.TaskEntity
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class HandwritingRenderConfig(
    val heading: String,
    val subtitle: String,
    val tasks: List<TaskEntity>,
    val customText: String,
    val includeTasks: Boolean,
    val style: HandwritingStyle,
    val paper: PaperTemplate,
    val ink: InkColor,
    val checkboxStyle: CheckboxStyle,
    val fontSizeSp: Float,
    val lineSpacingMultiplier: Float,
    val marginDp: Float
)

data class ExportResult(
    val file: File,
    val shareUri: Uri,
    val mimeType: String,
    val savedToPublicGalleryOrDocs: Boolean
)

object HandwritingRenderer {

    private const val PAGE_WIDTH = 1240
    private const val PAGE_HEIGHT = 1754

    fun loadTypeface(context: Context, style: HandwritingStyle): Typeface {
        val resId = when (style) {
            HandwritingStyle.CAVEAT -> R.font.caveat
            HandwritingStyle.PATRICK_HAND -> R.font.patrick_hand
            HandwritingStyle.KALAM -> R.font.kalam
            HandwritingStyle.INDIE_FLOWER -> R.font.indie_flower
            HandwritingStyle.SHADOWS_INTO_LIGHT -> R.font.shadows_into_light
        }
        return ResourcesCompat.getFont(context, resId) ?: Typeface.SERIF
    }

    fun renderPreviewBitmap(context: Context, config: HandwritingRenderConfig): Bitmap {
        val bitmap = Bitmap.createBitmap(PAGE_WIDTH, PAGE_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawPageBackground(canvas, config)
        drawContent(context, canvas, config, startLineIndex = 0)
        return bitmap
    }

    fun exportPng(context: Context, config: HandwritingRenderConfig): Result<ExportResult> = runCatching {
        val bitmap = renderPreviewBitmap(context, config)
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val fileName = "kiki_planner_${System.currentTimeMillis()}.png"
        val outFile = File(exportsDir, fileName)
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        val savedPublic = saveBitmapToMediaStore(context, bitmap, fileName)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        ExportResult(outFile, uri, "image/png", savedPublic)
    }

    fun exportPdf(context: Context, config: HandwritingRenderConfig): Result<ExportResult> = runCatching {
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = pdf.startPage(pageInfo)
        drawPageBackground(page.canvas, config)
        drawContent(context, page.canvas, config, startLineIndex = 0)
        pdf.finishPage(page)

        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val fileName = "kiki_planner_${System.currentTimeMillis()}.pdf"
        val outFile = File(exportsDir, fileName)
        FileOutputStream(outFile).use { fos ->
            pdf.writeTo(fos)
        }
        pdf.close()

        val savedPublic = savePdfToMediaStore(context, outFile, fileName)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        ExportResult(outFile, uri, "application/pdf", savedPublic)
    }

    fun buildShareIntent(result: ExportResult): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = result.mimeType
            putExtra(Intent.EXTRA_STREAM, result.shareUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun drawPageBackground(canvas: Canvas, config: HandwritingRenderConfig) {
        canvas.drawColor(config.paper.paperColorHex.toInt())

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.paper.lineColorHex.toInt()
            strokeWidth = 2f
        }
        val marginPx = (config.marginDp * 2.5f).coerceIn(40f, 160f)
        val step = (config.fontSizeSp * 2.1f * config.lineSpacingMultiplier).coerceIn(44f, 120f)

        when (config.paper) {
            PaperTemplate.RULED_CREAM, PaperTemplate.RULED_SAGE -> {
                var y = 210f
                while (y < PAGE_HEIGHT - 80f) {
                    canvas.drawLine(marginPx, y, PAGE_WIDTH - marginPx, y, linePaint)
                    y += step
                }
                val marginLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(120, 216, 108, 150)
                    strokeWidth = 2.5f
                }
                canvas.drawLine(marginPx + 24f, 90f, marginPx + 24f, PAGE_HEIGHT - 70f, marginLinePaint)
            }
            PaperTemplate.GRID_LAVENDER -> {
                val gridStep = 44f
                var x = marginPx
                while (x <= PAGE_WIDTH - marginPx) {
                    canvas.drawLine(x, 80f, x, PAGE_HEIGHT - 70f, linePaint)
                    x += gridStep
                }
                var y = 80f
                while (y <= PAGE_HEIGHT - 70f) {
                    canvas.drawLine(marginPx, y, PAGE_WIDTH - marginPx, y, linePaint)
                    y += gridStep
                }
            }
            PaperTemplate.PLAIN_BLUSH -> {
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = config.paper.lineColorHex.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = 4f
                }
                canvas.drawRoundRect(
                    marginPx,
                    70f,
                    PAGE_WIDTH - marginPx,
                    PAGE_HEIGHT - 70f,
                    32f,
                    32f,
                    borderPaint
                )
            }
        }
    }

    private fun drawContent(
        context: Context,
        canvas: Canvas,
        config: HandwritingRenderConfig,
        startLineIndex: Int
    ) {
        val typeface = loadTypeface(context, config.style)
        val marginPx = (config.marginDp * 2.5f).coerceIn(40f, 160f)
        val textLeft = marginPx + 42f
        val availableWidth = (PAGE_WIDTH - textLeft - marginPx).toInt().coerceAtLeast(300)

        val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = config.ink.colorHex.toInt()
            textSize = config.fontSizeSp * 2.8f
            isFakeBoldText = true
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = Color.argb(180, Color.red(config.ink.colorHex.toInt()), Color.green(config.ink.colorHex.toInt()), Color.blue(config.ink.colorHex.toInt()))
            textSize = config.fontSizeSp * 1.65f
        }

        var cursorY = 125f
        canvas.drawText(config.heading, textLeft, cursorY, headingPaint)
        cursorY += config.fontSizeSp * 2.1f
        canvas.drawText(config.subtitle, textLeft, cursorY, subtitlePaint)
        cursorY += config.fontSizeSp * 2.4f

        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = config.ink.colorHex.toInt()
            textSize = config.fontSizeSp * 2.0f
        }
        val donePaint = TextPaint(bodyPaint).apply {
            alpha = 145
            isStrikeThruText = true
        }
        val dateFmt = DateTimeFormatter.ofPattern("MMM d")

        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.ink.colorHex.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.ink.colorHex.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 4.5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val boxSize = (config.fontSizeSp * 1.45f).coerceIn(26f, 44f)
        val boxOffset = boxSize + 20f
        val taskWidth = (availableWidth - boxOffset.toInt()).coerceAtLeast(240)

        if (config.includeTasks && config.tasks.isNotEmpty()) {
            config.tasks.drop(startLineIndex).forEach { task ->
                if (cursorY > PAGE_HEIGHT - 120f) return@forEach
                val dateTag = LocalDate.ofEpochDay(task.dueDateEpochDay).format(dateFmt)
                val lineText = "${task.title}  ·  ${task.category.label} ($dateTag)"
                val paint = if (task.isCompleted) donePaint else bodyPaint
                val layout = StaticLayout.Builder
                    .obtain(lineText, 0, lineText.length, paint, taskWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(0f, config.lineSpacingMultiplier)
                    .build()

                // Draw hand-sketched checkbox
                val bx = textLeft
                val by = cursorY + 6f
                drawHandwrittenCheckbox(
                    canvas = canvas,
                    x = bx,
                    y = by,
                    size = boxSize,
                    checked = task.isCompleted,
                    style = config.checkboxStyle,
                    boxPaint = boxPaint,
                    tickPaint = tickPaint
                )

                canvas.save()
                canvas.translate(textLeft + boxOffset, cursorY)
                layout.draw(canvas)
                canvas.restore()

                cursorY += layout.height + (config.fontSizeSp * 0.7f * config.lineSpacingMultiplier)
            }
        }

        if (config.customText.isNotBlank() && cursorY < PAGE_HEIGHT - 120f) {
            if (config.includeTasks && config.tasks.isNotEmpty()) {
                cursorY += config.fontSizeSp * 0.8f
            }
            val layout = StaticLayout.Builder
                .obtain(config.customText, 0, config.customText.length, bodyPaint, availableWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, config.lineSpacingMultiplier)
                .build()
            canvas.save()
            canvas.translate(textLeft, cursorY)
            layout.draw(canvas)
            canvas.restore()
        }
    }

    private fun drawHandwrittenCheckbox(
        canvas: Canvas,
        x: Float,
        y: Float,
        size: Float,
        checked: Boolean,
        style: CheckboxStyle,
        boxPaint: Paint,
        tickPaint: Paint
    ) {
        val path = android.graphics.Path()
        when (style) {
            CheckboxStyle.CIRCLE -> {
                path.addOval(x, y, x + size, y + size, android.graphics.Path.Direction.CW)
                canvas.drawPath(path, boxPaint)
            }
            CheckboxStyle.DASH -> {
                path.moveTo(x + 2f, y + size * 0.55f)
                path.quadTo(x + size * 0.5f, y + size * 0.48f, x + size - 2f, y + size * 0.54f)
                if (!checked) canvas.drawPath(path, boxPaint)
            }
            else -> {
                // Organic slightly hand-sketched rounded square
                path.moveTo(x + 3f, y + 4f)
                path.quadTo(x + size * 0.5f, y + 1f, x + size - 2f, y + 3f)
                path.quadTo(x + size + 1f, y + size * 0.5f, x + size - 3f, y + size - 2f)
                path.quadTo(x + size * 0.5f, y + size + 1f, x + 2f, y + size - 3f)
                path.quadTo(x - 1f, y + size * 0.5f, x + 3f, y + 4f)
                canvas.drawPath(path, boxPaint)
            }
        }

        if (checked) {
            // Flowing handwritten pen tick mark extending slightly past the corner
            val tick = android.graphics.Path().apply {
                moveTo(x + size * 0.16f, y + size * 0.52f)
                quadTo(x + size * 0.34f, y + size * 0.72f, x + size * 0.42f, y + size * 0.80f)
                quadTo(x + size * 0.68f, y + size * 0.40f, x + size * 1.12f, y + size * 0.08f)
            }
            canvas.drawPath(tick, tickPaint)
        }
    }

    private fun saveBitmapToMediaStore(context: Context, bitmap: Bitmap, fileName: String): Boolean {
        return runCatching {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Kiki")
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            true
        }.getOrDefault(false)
    }

    private fun savePdfToMediaStore(context: Context, file: File, fileName: String): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Files.FileColumns.DISPLAY_NAME, fileName)
                put(MediaStore.Files.FileColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.Files.FileColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS + "/Kiki")
            }
            val uri = resolver.insert(MediaStore.Files.getContentUri("external"), values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { input -> input.copyTo(out) }
            }
            true
        }.getOrDefault(false)
    }
}
