package com.aistudio.feslibrary.data.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.aistudio.feslibrary.R
import com.aistudio.feslibrary.data.model.CoverDesignOption
import com.aistudio.feslibrary.data.model.CoverFormData
import java.io.File
import java.io.FileOutputStream

object CoverPdfRenderer {

    val COVER_DESIGNS: List<CoverDesignOption> = listOf(
        CoverDesignOption(
            id = "white-sust-signature",
            title = "White Page · SUST Logo",
            subtitle = "Crisp white A4 sheet with SUST crest & FES signature forest palette",
            badge = "White + Logo",
            swatchPrimaryHex = 0xFF19382B,
            swatchAccentHex = 0xFF987453,
            swatchPaperHex = 0xFFFFFFFF
        ),
        CoverDesignOption(
            id = "classic-academic",
            title = "Classic SUST Academic",
            subtitle = "Formal white A4 sheet with bordered course plaque & serif typography",
            badge = "Standard",
            swatchPrimaryHex = 0xFF0F172A,
            swatchAccentHex = 0xFF42684D,
            swatchPaperHex = 0xFFFFFFFF
        ),
        CoverDesignOption(
            id = "forestry-botanical",
            title = "FES Botanical Frame",
            subtitle = "Signature Forest Ink corner frames with warm paper finish",
            badge = "FES Signature",
            swatchPrimaryHex = 0xFF19382B,
            swatchAccentHex = 0xFF987453,
            swatchPaperHex = 0xFFFCFBF7
        ),
        CoverDesignOption(
            id = "emerald-banner",
            title = "Canopy Masthead Banner",
            subtitle = "Full-width deep forest masthead with warm earth trim",
            badge = "Editorial",
            swatchPrimaryHex = 0xFF19382B,
            swatchAccentHex = 0xFFBBC4A6,
            swatchPaperHex = 0xFFFFFFFF
        ),
        CoverDesignOption(
            id = "swiss-minimal",
            title = "Swiss Double-Frame Grid",
            subtitle = "Crisp architectural monochrome double frame for laser printing",
            badge = "B&W Print",
            swatchPrimaryHex = 0xFF111827,
            swatchAccentHex = 0xFF6B7280,
            swatchPaperHex = 0xFFFFFFFF
        ),
        CoverDesignOption(
            id = "royal-herbarium",
            title = "Heritage Crest & Plaque",
            subtitle = "Warm ivory paper with crimson corner brackets & framed plaque",
            badge = "Formal",
            swatchPrimaryHex = 0xFF5C1E26,
            swatchAccentHex = 0xFF987453,
            swatchPaperHex = 0xFFFAF8F2
        ),
        CoverDesignOption(
            id = "botanical-ribbon",
            title = "Editorial Margin Ribbon",
            subtitle = "Vertical canopy-moss spine stripe with structured modern blocks",
            badge = "Modern",
            swatchPrimaryHex = 0xFF19382B,
            swatchAccentHex = 0xFF8A9C74,
            swatchPaperHex = 0xFFFFFFFF
        ),
        CoverDesignOption(
            id = "navy-gold-formal",
            title = "Royal Navy & Gold",
            subtitle = "Traditional university navy and muted gold double plaque",
            badge = "Classic",
            swatchPrimaryHex = 0xFF0F2942,
            swatchAccentHex = 0xFFA67C37,
            swatchPaperHex = 0xFFFFFFFF
        ),
        CoverDesignOption(
            id = "minimal-studio",
            title = "Minimalist Monograph",
            subtitle = "Airy thesis-inspired layout with hairline dividers",
            badge = "Clean",
            swatchPrimaryHex = 0xFF19382B,
            swatchAccentHex = 0xFF42684D,
            swatchPaperHex = 0xFFFFFFFF
        )
    )

    data class Palette(
        val paper: Int,
        val primary: Int,
        val secondary: Int,
        val accent: Int,
        val ink: Int,
        val mutedInk: Int,
        val plaqueBg: Int,
        val plaqueBorder: Int,
        val headerBg: Int? = null,
        val headerText: Int? = null
    )

    fun resolvePalette(designId: String, monochrome: Boolean): Palette {
        if (monochrome) {
            return Palette(
                paper = Color.WHITE,
                primary = Color.parseColor("#111111"),
                secondary = Color.parseColor("#374151"),
                accent = Color.parseColor("#1F2937"),
                ink = Color.parseColor("#111111"),
                mutedInk = Color.parseColor("#374151"),
                plaqueBg = Color.parseColor("#F9FAFB"),
                plaqueBorder = Color.parseColor("#111111"),
                headerBg = if (designId == "emerald-banner") Color.parseColor("#111111") else null,
                headerText = if (designId == "emerald-banner") Color.WHITE else null
            )
        }
        return when (designId) {
            "white-sust-signature" -> Palette(
                paper = Color.WHITE,
                primary = Color.parseColor("#19382B"),
                secondary = Color.parseColor("#42684D"),
                accent = Color.parseColor("#987453"),
                ink = Color.parseColor("#19382B"),
                mutedInk = Color.parseColor("#42684D"),
                plaqueBg = Color.WHITE,
                plaqueBorder = Color.parseColor("#19382B")
            )
            "forestry-botanical" -> Palette(
                paper = Color.parseColor("#FCFBF7"),
                primary = Color.parseColor("#19382B"),
                secondary = Color.parseColor("#42684D"),
                accent = Color.parseColor("#987453"),
                ink = Color.parseColor("#19382B"),
                mutedInk = Color.parseColor("#42684D"),
                plaqueBg = Color.parseColor("#F3F1E8"),
                plaqueBorder = Color.parseColor("#42684D")
            )
            "emerald-banner" -> Palette(
                paper = Color.WHITE,
                primary = Color.parseColor("#19382B"),
                secondary = Color.parseColor("#42684D"),
                accent = Color.parseColor("#987453"),
                ink = Color.parseColor("#142D22"),
                mutedInk = Color.parseColor("#42684D"),
                plaqueBg = Color.parseColor("#F3F1E8"),
                plaqueBorder = Color.parseColor("#19382B"),
                headerBg = Color.parseColor("#19382B"),
                headerText = Color.parseColor("#F3F1E8")
            )
            "swiss-minimal" -> Palette(
                paper = Color.WHITE,
                primary = Color.parseColor("#0F172A"),
                secondary = Color.parseColor("#334155"),
                accent = Color.parseColor("#64748B"),
                ink = Color.parseColor("#0F172A"),
                mutedInk = Color.parseColor("#334155"),
                plaqueBg = Color.parseColor("#F8FAFC"),
                plaqueBorder = Color.parseColor("#0F172A")
            )
            "royal-herbarium" -> Palette(
                paper = Color.parseColor("#FAF8F2"),
                primary = Color.parseColor("#5C1E26"),
                secondary = Color.parseColor("#7C2D36"),
                accent = Color.parseColor("#987453"),
                ink = Color.parseColor("#1F1B18"),
                mutedInk = Color.parseColor("#5C4D46"),
                plaqueBg = Color.parseColor("#F4EFE6"),
                plaqueBorder = Color.parseColor("#5C1E26")
            )
            "botanical-ribbon" -> Palette(
                paper = Color.WHITE,
                primary = Color.parseColor("#19382B"),
                secondary = Color.parseColor("#42684D"),
                accent = Color.parseColor("#8A9C74"),
                ink = Color.parseColor("#19382B"),
                mutedInk = Color.parseColor("#42684D"),
                plaqueBg = Color.parseColor("#F6F7F3"),
                plaqueBorder = Color.parseColor("#8A9C74")
            )
            "navy-gold-formal" -> Palette(
                paper = Color.WHITE,
                primary = Color.parseColor("#0F2942"),
                secondary = Color.parseColor("#1E456E"),
                accent = Color.parseColor("#A67C37"),
                ink = Color.parseColor("#0F2942"),
                mutedInk = Color.parseColor("#3B5570"),
                plaqueBg = Color.parseColor("#F7F9FC"),
                plaqueBorder = Color.parseColor("#A67C37")
            )
            "minimal-studio" -> Palette(
                paper = Color.WHITE,
                primary = Color.parseColor("#19382B"),
                secondary = Color.parseColor("#42684D"),
                accent = Color.parseColor("#42684D"),
                ink = Color.parseColor("#19382B"),
                mutedInk = Color.parseColor("#42684D"),
                plaqueBg = Color.WHITE,
                plaqueBorder = Color.parseColor("#BBC4A6")
            )
            else -> Palette(
                paper = Color.WHITE,
                primary = Color.parseColor("#0F172A"),
                secondary = Color.parseColor("#42684D"),
                accent = Color.parseColor("#42684D"),
                ink = Color.parseColor("#0F172A"),
                mutedInk = Color.parseColor("#334155"),
                plaqueBg = Color.WHITE,
                plaqueBorder = Color.parseColor("#0F172A")
            )
        }
    }

    private fun drawCoverOnCanvas(
        context: Context,
        canvas: Canvas,
        width: Float,
        height: Float,
        data: CoverFormData
    ) {
        val scale = width / 595f // A4 portrait width = 595 pt
        canvas.save()
        canvas.scale(scale, scale)
        val w = 595f
        val h = 842f
        val pal = resolvePalette(data.designId, data.monochromePrint)

        // Background
        val bgPaint = Paint().apply { color = pal.paper; style = Paint.Style.FILL }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.primary
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val thinBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.accent
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }

        // Design-specific framing
        when (data.designId) {
            "botanical-ribbon" -> {
                val ribPaint = Paint().apply { color = pal.primary; style = Paint.Style.FILL }
                canvas.drawRect(0f, 0f, 22f, h, ribPaint)
                val accentRib = Paint().apply { color = pal.accent; style = Paint.Style.FILL }
                canvas.drawRect(22f, 0f, 28f, h, accentRib)
            }
            "emerald-banner" -> {
                val headerPaint = Paint().apply { color = pal.headerBg ?: pal.primary; style = Paint.Style.FILL }
                canvas.drawRect(0f, 0f, w, 152f, headerPaint)
                val trimPaint = Paint().apply { color = pal.accent; style = Paint.Style.FILL }
                canvas.drawRect(0f, 152f, w, 156f, trimPaint)
                canvas.drawRect(24f, 24f, w - 24f, h - 24f, thinBorderPaint)
            }
            "minimal-studio" -> {
                canvas.drawLine(48f, 44f, w - 48f, 44f, thinBorderPaint)
                canvas.drawLine(48f, h - 44f, w - 48f, h - 44f, thinBorderPaint)
            }
            else -> {
                canvas.drawRect(26f, 26f, w - 26f, h - 26f, borderPaint)
                canvas.drawRect(32f, 32f, w - 32f, h - 32f, thinBorderPaint)
            }
        }

        val leftMargin = if (data.designId == "botanical-ribbon") 56f else 48f
        val contentWidth = (w - 48f - leftMargin).toInt()
        val isBanner = data.designId == "emerald-banner"

        var y = if (isBanner) 30f else 56f

        // University & Department Header
        val uniPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isBanner) (pal.headerText ?: Color.WHITE) else pal.primary
            textSize = 15f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(data.universityName.uppercase(), w / 2f, y + 14f, uniPaint)
        y += 28f

        val deptPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isBanner) (pal.headerText ?: Color.WHITE) else pal.secondary
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Department of ${data.department}", w / 2f, y + 12f, deptPaint)
        y += if (isBanner) 108f else 36f

        // Optional SUST Logo
        if (data.showLogo) {
            val bmp = BitmapFactory.decodeResource(context.resources, R.drawable.sust_logo)
            if (bmp != null) {
                val logoSize = 76f
                val dest = RectF((w - logoSize) / 2f, y, (w + logoSize) / 2f, y + logoSize)
                canvas.drawBitmap(bmp, null, dest, Paint(Paint.FILTER_BITMAP_FLAG))
                y += logoSize + 18f
            }
        }

        // Cover Type Pill
        val pillWidth = 190f
        val pillHeight = 28f
        val pillRect = RectF((w - pillWidth) / 2f, y, (w + pillWidth) / 2f, y + pillHeight)
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.primary
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(pillRect, 6f, 6f, pillPaint)
        val pillTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.12f
        }
        canvas.drawText(data.coverType.uppercase(), w / 2f, y + 18.5f, pillTextPaint)
        y += 48f

        // Course Plaque
        val plaqueTop = y
        val plaqueFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.plaqueBg; style = Paint.Style.FILL }
        val plaqueStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.plaqueBorder
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
        }
        val courseTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.ink
            textSize = 16f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val courseTitleLayout = StaticLayout.Builder
            .obtain(data.courseTitle, 0, data.courseTitle.length, courseTitlePaint, contentWidth - 40)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()

        val plaqueHeight = 52f + courseTitleLayout.height
        val plaqueRect = RectF(leftMargin, plaqueTop, w - 48f, plaqueTop + plaqueHeight)
        canvas.drawRoundRect(plaqueRect, 8f, 8f, plaqueFill)
        canvas.drawRoundRect(plaqueRect, 8f, 8f, plaqueStroke)

        val codePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.accent
            textSize = 12.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("COURSE CODE: ${data.courseCode}", w / 2f, plaqueTop + 26f, codePaint)
        canvas.save()
        canvas.translate(leftMargin + 20f, plaqueTop + 36f)
        courseTitleLayout.draw(canvas)
        canvas.restore()
        y += plaqueHeight + 28f

        // Topic or Lab Experiment Block
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.mutedInk
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        val topicLabel = if (data.coverType == "Lab Report") {
            "EXPERIMENT NO. ${data.experimentNo.ifBlank { "01" }}"
        } else {
            "TOPIC / TITLE"
        }
        canvas.drawText(topicLabel, w / 2f, y, labelPaint)
        y += 14f

        val topicText = if (data.coverType == "Lab Report") data.experimentName else data.topicTitle
        val topicPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.ink
            textSize = 15f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val topicLayout = StaticLayout.Builder
            .obtain(topicText, 0, topicText.length, topicPaint, contentWidth - 20)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
        canvas.save()
        canvas.translate(leftMargin + 10f, y)
        topicLayout.draw(canvas)
        canvas.restore()
        y += topicLayout.height + 24f

        // Dates line
        val dateText = if (data.coverType == "Lab Report") {
            "Date of Experiment: ${data.experimentDate}    |    Date of Submission: ${data.reportSubmissionDate}"
        } else {
            "Date of Submission: ${data.submissionDate}"
        }
        val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.mutedInk
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(dateText, w / 2f, y, datePaint)

        // Bottom Two-Column Submission Boxes (Submitted To / Submitted By)
        val boxTop = h - 225f
        val boxHeight = 165f
        val boxGap = 16f
        val colWidth = (contentWidth - boxGap) / 2f

        val boxLeft1 = RectF(leftMargin, boxTop, leftMargin + colWidth, boxTop + boxHeight)
        val boxLeft2 = RectF(leftMargin + colWidth + boxGap, boxTop, w - 48f, boxTop + boxHeight)

        canvas.drawRoundRect(boxLeft1, 8f, 8f, plaqueFill)
        canvas.drawRoundRect(boxLeft1, 8f, 8f, thinBorderPaint)
        canvas.drawRoundRect(boxLeft2, 8f, 8f, plaqueFill)
        canvas.drawRoundRect(boxLeft2, 8f, 8f, thinBorderPaint)

        val boxHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.primary
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        val boxValueBold = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.ink
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val boxValueNormal = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.mutedInk
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        // Submitted To
        canvas.drawText("SUBMITTED TO", boxLeft1.left + 14f, boxTop + 22f, boxHeaderPaint)
        canvas.drawLine(boxLeft1.left + 14f, boxTop + 29f, boxLeft1.right - 14f, boxTop + 29f, thinBorderPaint)
        var ty = boxTop + 46f
        canvas.drawText(data.teacherName, boxLeft1.left + 14f, ty, boxValueBold); ty += 16f
        canvas.drawText(data.teacherDesignation, boxLeft1.left + 14f, ty, boxValueNormal); ty += 14f
        canvas.drawText("Dept. of ${data.teacherDepartment}", boxLeft1.left + 14f, ty, boxValueNormal); ty += 14f
        canvas.drawText("SUST, Sylhet", boxLeft1.left + 14f, ty, boxValueNormal)

        if (data.hasSecondTeacher && data.teacher2Name.isNotBlank()) {
            ty += 22f
            canvas.drawText(data.teacher2Name, boxLeft1.left + 14f, ty, boxValueBold); ty += 15f
            canvas.drawText(data.teacher2Designation, boxLeft1.left + 14f, ty, boxValueNormal)
        }

        // Submitted By
        canvas.drawText("SUBMITTED BY", boxLeft2.left + 14f, boxTop + 22f, boxHeaderPaint)
        canvas.drawLine(boxLeft2.left + 14f, boxTop + 29f, boxLeft2.right - 14f, boxTop + 29f, thinBorderPaint)
        var sy = boxTop + 46f
        canvas.drawText(data.studentName, boxLeft2.left + 14f, sy, boxValueBold); sy += 17f
        canvas.drawText("Reg. No: ${data.registrationNo}", boxLeft2.left + 14f, sy, boxValueNormal); sy += 15f
        if (data.group.isNotBlank()) {
            canvas.drawText("Group: ${data.group}", boxLeft2.left + 14f, sy, boxValueNormal); sy += 15f
        }
        if (data.batch.isNotBlank()) {
            canvas.drawText("Batch: ${data.batch}", boxLeft2.left + 14f, sy, boxValueNormal); sy += 15f
        }
        canvas.drawText(data.semester, boxLeft2.left + 14f, sy, boxValueNormal); sy += 15f
        canvas.drawText("Session: ${data.session}", boxLeft2.left + 14f, sy, boxValueNormal)

        canvas.restore()
    }

    fun exportAndSharePdf(context: Context, data: CoverFormData): Result<File> = runCatching {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        drawCoverOnCanvas(context, page.canvas, 595f, 842f, data)
        pdfDocument.finishPage(page)

        val safeCode = data.courseCode.replace(Regex("""[^A-Za-z0-9_-]"""), "_")
        val file = File(context.cacheDir, "SUST_FES_Cover_${safeCode}.pdf")
        FileOutputStream(file).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()
        shareFile(context, file, "application/pdf", "Share Coverpage PDF")
        file
    }

    fun exportAndSharePng(context: Context, data: CoverFormData): Result<File> = runCatching {
        val width = 1240
        val height = 1754 // 150 DPI A4
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawCoverOnCanvas(context, canvas, width.toFloat(), height.toFloat(), data)

        val safeCode = data.courseCode.replace(Regex("""[^A-Za-z0-9_-]"""), "_")
        val file = File(context.cacheDir, "SUST_FES_Cover_${safeCode}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        shareFile(context, file, "image/png", "Share Coverpage Image")
        file
    }

    fun shareTextFile(context: Context, filename: String, content: String, mimeType: String = "text/plain") {
        val file = File(context.cacheDir, filename)
        file.writeText(content)
        shareFile(context, file, mimeType, "Share $filename")
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
