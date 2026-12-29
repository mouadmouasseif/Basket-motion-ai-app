package com.example.core.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.core.database.ActiveWeeklyPlan
import com.example.domain.model.TrainingSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Locale

private const val PAGE_WIDTH = 595
private const val PAGE_HEIGHT = 842
private const val MARGIN_X = 32f
private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2f)
private const val FOOTER_Y = PAGE_HEIGHT - 24f
private const val BOTTOM_LIMIT_Y = PAGE_HEIGHT - 46f

private object PdfPalette {
    val headerBg = Color.parseColor("#12161E")
    val gold = Color.parseColor("#D99B00")
    val goldBright = Color.parseColor("#F5B700")
    val cyan = Color.parseColor("#0097B2")
    val green = Color.parseColor("#169B62")
    val amber = Color.parseColor("#D97706")
    val surface = Color.parseColor("#F5F7FA")
    val border = Color.parseColor("#D7DEE8")
    val textDark = Color.parseColor("#111827")
    val textMuted = Color.parseColor("#4B5563")
    val white = Color.WHITE
}

suspend fun writeTrainingReportPdfToUri(
    context: Context,
    destinationUri: Uri,
    report: TrainingReportData
): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
        context.contentResolver.openOutputStream(destinationUri)?.use { out ->
            renderTrainingReportPdf(report, out)
        } ?: error("Unable to open destination file for PDF export.")
    }
}

suspend fun createShareableTrainingReportPdf(
    context: Context,
    report: TrainingReportData
): Result<Uri> = withContext(Dispatchers.IO) {
    runCatching {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val fileName = sanitizePdfFileName(
            report.activePlan?.title ?: "biomechanics_${report.filterLabel}"
        )
        val outFile = File(reportsDir, fileName)
        FileOutputStream(outFile).use { out ->
            renderTrainingReportPdf(report, out)
        }
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
    }
}

fun launchSharePdfIntent(context: Context, pdfUri: Uri, title: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, pdfUri)
        putExtra(Intent.EXTRA_SUBJECT, title)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(shareIntent, title).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(chooser) }
}

private fun renderTrainingReportPdf(report: TrainingReportData, outputStream: OutputStream) {
    val pdf = PdfDocument()
    val pageCanvases = mutableListOf<Pair<PdfDocument.Page, Int>>()
    var pageNumber = 1
    var currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
    var canvas = currentPage.canvas
    var cursorY = 0f

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = PdfPalette.white
        textSize = 20f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CBD5E1")
        textSize = 10f
    }
    val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = PdfPalette.textDark
        textSize = 13f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = PdfPalette.textDark
        textSize = 9.5f
    }
    val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = PdfPalette.textDark
        textSize = 9.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = PdfPalette.textMuted
        textSize = 8.5f
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.8f
        color = PdfPalette.border
    }

    fun startNewPage(): Canvas {
        pageCanvases += currentPage to pageNumber
        pdf.finishPage(currentPage)
        pageNumber++
        currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        canvas = currentPage.canvas
        // Compact continuation bar
        fillPaint.color = PdfPalette.headerBg
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 36f, fillPaint)
        fillPaint.color = PdfPalette.goldBright
        canvas.drawRect(0f, 36f, PAGE_WIDTH.toFloat(), 39f, fillPaint)
        val miniTitle = Paint(titlePaint).apply { textSize = 11f }
        canvas.drawText("BASKETMOTION AI  •  ${report.athleteName}", MARGIN_X, 23f, miniTitle)
        canvas.drawText(report.generatedDateLabel, PAGE_WIDTH - MARGIN_X - mutedPaint.measureText(report.generatedDateLabel), 22f, subtitlePaint)
        cursorY = 56f
        return canvas
    }

    fun drawFooter(targetCanvas: Canvas, pNum: Int) {
        fillPaint.color = PdfPalette.border
        targetCanvas.drawRect(MARGIN_X, FOOTER_Y - 12f, PAGE_WIDTH - MARGIN_X, FOOTER_Y - 11.2f, fillPaint)
        val leftLabel = "BasketMotion AI  •  Coach & Personal Archive Report"
        val rightLabel = "Page $pNum"
        targetCanvas.drawText(leftLabel, MARGIN_X, FOOTER_Y, mutedPaint)
        targetCanvas.drawText(rightLabel, PAGE_WIDTH - MARGIN_X - mutedPaint.measureText(rightLabel), FOOTER_Y, mutedPaint)
    }

    // ---- Page 1 Header Banner ----
    fillPaint.color = PdfPalette.headerBg
    canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, fillPaint)
    fillPaint.color = PdfPalette.goldBright
    canvas.drawRect(0f, 96f, PAGE_WIDTH.toFloat(), 100f, fillPaint)

    canvas.drawText("BASKETMOTION AI", MARGIN_X, 38f, titlePaint)
    canvas.drawText("Weekly Training Plan & Biomechanics Summary", MARGIN_X, 58f, subtitlePaint)
    val metaLine = "Generated: ${report.generatedDateLabel}   •   Scope: ${report.filterLabel}"
    canvas.drawText(metaLine, MARGIN_X, 76f, subtitlePaint)

    cursorY = 118f

    // ---- Athlete Profile Strip ----
    val profileRect = RectF(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + 38f)
    fillPaint.color = PdfPalette.surface
    canvas.drawRoundRect(profileRect, 6f, 6f, fillPaint)
    canvas.drawRoundRect(profileRect, 6f, 6f, strokePaint)
    canvas.drawText(
        "ATHLETE: ${report.athleteName}",
        MARGIN_X + 12f,
        cursorY + 16f,
        boldBodyPaint
    )
    canvas.drawText(
        "Position: ${report.position}   •   Level: ${report.skillLevel}   •   Dominant Hand: ${report.dominantHand}",
        MARGIN_X + 12f,
        cursorY + 30f,
        mutedPaint
    )
    cursorY += 54f

    // ---- 4 KPI Cards ----
    val gap = 10f
    val cardW = (CONTENT_WIDTH - gap * 3f) / 4f
    val kpis = listOf(
        Triple("SESSIONS", "${report.sessions.size}", PdfPalette.gold),
        Triple("TOTAL REPS", "${report.totalReps}", PdfPalette.cyan),
        Triple("TIME", "${report.totalMinutes} min", PdfPalette.green),
        Triple("AVG / BEST", "${report.averageScore} / ${report.bestScore}", PdfPalette.amber)
    )
    kpis.forEachIndexed { idx, (label, value, accent) ->
        val left = MARGIN_X + idx * (cardW + gap)
        val rect = RectF(left, cursorY, left + cardW, cursorY + 52f)
        fillPaint.color = PdfPalette.white
        canvas.drawRoundRect(rect, 6f, 6f, fillPaint)
        canvas.drawRoundRect(rect, 6f, 6f, strokePaint)
        fillPaint.color = accent
        canvas.drawRoundRect(RectF(left, cursorY, left + cardW, cursorY + 4f), 2f, 2f, fillPaint)
        val labelPaint = Paint(mutedPaint).apply { textSize = 7.5f }
        val valuePaint = Paint(sectionPaint).apply { textSize = 15f; color = PdfPalette.textDark }
        canvas.drawText(label, left + 10f, cursorY + 20f, labelPaint)
        canvas.drawText(value, left + 10f, cursorY + 41f, valuePaint)
    }
    cursorY += 68f

    // ---- 5 Biomechanics Sub-Scores ----
    canvas.drawText("BIOMECHANICS BREAKDOWN", MARGIN_X, cursorY, sectionPaint)
    cursorY += 8f
    canvas.drawText(
        "Average posture and joint efficiency across ${report.sessions.size} session(s).",
        MARGIN_X,
        cursorY + 8f,
        mutedPaint
    )
    cursorY += 18f

    val bioItems = listOf(
        Triple("Balance", report.biomechanics.balance, PdfPalette.gold),
        Triple("Knees", report.biomechanics.knees, PdfPalette.green),
        Triple("Elbow", report.biomechanics.elbow, PdfPalette.cyan),
        Triple("Release", report.biomechanics.release, PdfPalette.amber),
        Triple("Follow-Through", report.biomechanics.followThrough, PdfPalette.green)
    )
    bioItems.forEach { (label, score, color) ->
        val clamped = score.coerceIn(0, 100)
        canvas.drawText(label, MARGIN_X, cursorY + 10f, bodyPaint)
        val barLeft = MARGIN_X + 105f
        val barWidth = CONTENT_WIDTH - 165f
        val barRect = RectF(barLeft, cursorY + 2f, barLeft + barWidth, cursorY + 11f)
        fillPaint.color = PdfPalette.surface
        canvas.drawRoundRect(barRect, 4.5f, 4.5f, fillPaint)
        if (clamped > 0) {
            fillPaint.color = color
            val filledW = (barWidth * clamped) / 100f
            canvas.drawRoundRect(RectF(barLeft, cursorY + 2f, barLeft + filledW, cursorY + 11f), 4.5f, 4.5f, fillPaint)
        }
        val scoreStr = "$clamped / 100"
        canvas.drawText(scoreStr, PAGE_WIDTH - MARGIN_X - boldBodyPaint.measureText(scoreStr), cursorY + 10f, boldBodyPaint)
        cursorY += 20f
    }

    cursorY += 12f

    // ---- Active Weekly Training Plan ----
    val plan: ActiveWeeklyPlan? = report.activePlan
    if (plan != null) {
        if (cursorY > BOTTOM_LIMIT_Y - 120f) {
            drawFooter(canvas, pageNumber)
            startNewPage()
        }
        canvas.drawText("ACTIVE WEEKLY TRAINING PLAN", MARGIN_X, cursorY, sectionPaint)
        cursorY += 15f

        val planHeaderRect = RectF(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + 46f)
        fillPaint.color = PdfPalette.surface
        canvas.drawRoundRect(planHeaderRect, 6f, 6f, fillPaint)
        canvas.drawRoundRect(planHeaderRect, 6f, 6f, strokePaint)
        canvas.drawText(ellipsize(plan.title, boldBodyPaint, CONTENT_WIDTH - 24f), MARGIN_X + 12f, cursorY + 16f, boldBodyPaint)

        val metaBits = buildList {
            if (plan.seasonPhase.isNotBlank()) add(plan.seasonPhase)
            if (plan.trainMode.isNotBlank()) add(plan.trainMode)
            if (plan.inspiredBy.isNotBlank()) add("Style: ${plan.inspiredBy}")
            add("${plan.completedCount}/${plan.days.size} days completed")
        }.joinToString("  •  ")
        canvas.drawText(ellipsize(metaBits, mutedPaint, CONTENT_WIDTH - 24f), MARGIN_X + 12f, cursorY + 29f, mutedPaint)

        val progRect = RectF(MARGIN_X + 12f, cursorY + 35f, PAGE_WIDTH - MARGIN_X - 12f, cursorY + 41f)
        fillPaint.color = PdfPalette.border
        canvas.drawRoundRect(progRect, 3f, 3f, fillPaint)
        fillPaint.color = if (plan.completedCount == plan.days.size && plan.days.isNotEmpty()) PdfPalette.green else PdfPalette.goldBright
        val pw = (progRect.width() * plan.progressFraction).coerceAtLeast(0f)
        if (pw > 0f) {
            canvas.drawRoundRect(RectF(progRect.left, progRect.top, progRect.left + pw, progRect.bottom), 3f, 3f, fillPaint)
        }
        cursorY += 56f

        plan.days.forEachIndexed { idx, day ->
            val rowHeight = if (day.drills.isNotEmpty()) 34f else 24f
            if (cursorY + rowHeight > BOTTOM_LIMIT_Y) {
                drawFooter(canvas, pageNumber)
                startNewPage()
                canvas.drawText("ACTIVE WEEKLY TRAINING PLAN (CONT.)", MARGIN_X, cursorY, sectionPaint)
                cursorY += 16f
            }
            if (idx % 2 == 0) {
                fillPaint.color = PdfPalette.surface
                canvas.drawRect(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + rowHeight, fillPaint)
            }
            canvas.drawRect(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + rowHeight, strokePaint)

            val badgeText = if (day.completed) "DONE" else "TODO"
            val badgePaint = Paint(boldBodyPaint).apply {
                textSize = 7.5f
                color = if (day.completed) PdfPalette.green else PdfPalette.textMuted
            }
            canvas.drawText(badgeText, MARGIN_X + 8f, cursorY + 14f, badgePaint)
            canvas.drawText(
                ellipsize("${day.day}  —  ${day.focus}", boldBodyPaint, CONTENT_WIDTH - 140f),
                MARGIN_X + 46f,
                cursorY + 14f,
                boldBodyPaint
            )
            val rightMeta = "${day.durationMinutes}m • ${day.intensity}"
            canvas.drawText(rightMeta, PAGE_WIDTH - MARGIN_X - 8f - mutedPaint.measureText(rightMeta), cursorY + 14f, mutedPaint)
            if (day.drills.isNotEmpty()) {
                val drillsText = ellipsize("Drills: ${day.drills.joinToString(" | ")}", mutedPaint, CONTENT_WIDTH - 56f)
                canvas.drawText(drillsText, MARGIN_X + 46f, cursorY + 26f, mutedPaint)
            }
            cursorY += rowHeight
        }
        cursorY += 16f
    }

    // ---- Session Log Table ----
    if (report.sessions.isNotEmpty()) {
        if (cursorY > BOTTOM_LIMIT_Y - 90f) {
            drawFooter(canvas, pageNumber)
            startNewPage()
        }
        canvas.drawText("SESSION LOG (${report.sessions.size})", MARGIN_X, cursorY, sectionPaint)
        cursorY += 14f

        val colDate = MARGIN_X + 6f
        val colMove = MARGIN_X + 76f
        val colReps = MARGIN_X + 245f
        val colTime = MARGIN_X + 292f
        val colScore = MARGIN_X + 340f
        val colNotes = MARGIN_X + 392f

        fun drawTableHeader() {
            fillPaint.color = PdfPalette.headerBg
            canvas.drawRect(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + 20f, fillPaint)
            val thPaint = Paint(boldBodyPaint).apply { color = PdfPalette.white; textSize = 8f }
            canvas.drawText("DATE", colDate, cursorY + 13f, thPaint)
            canvas.drawText("MOVE / MODULE", colMove, cursorY + 13f, thPaint)
            canvas.drawText("REPS", colReps, cursorY + 13f, thPaint)
            canvas.drawText("TIME", colTime, cursorY + 13f, thPaint)
            canvas.drawText("SCORE", colScore, cursorY + 13f, thPaint)
            canvas.drawText("NOTES", colNotes, cursorY + 13f, thPaint)
            cursorY += 20f
        }

        drawTableHeader()
        val dateFmt = SimpleDateFormat("MM/dd HH:mm", Locale.US)

        report.sessions.forEachIndexed { idx, s: TrainingSession ->
            val rowH = 22f
            if (cursorY + rowH > BOTTOM_LIMIT_Y) {
                drawFooter(canvas, pageNumber)
                startNewPage()
                canvas.drawText("SESSION LOG (CONT.)", MARGIN_X, cursorY, sectionPaint)
                cursorY += 14f
                drawTableHeader()
            }
            if (idx % 2 == 1) {
                fillPaint.color = PdfPalette.surface
                canvas.drawRect(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + rowH, fillPaint)
            }
            canvas.drawRect(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + rowH, strokePaint)

            val dateStr = s.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "--"
            val scorePaint = Paint(boldBodyPaint).apply {
                textSize = 8.5f
                color = if (s.overallScore >= 80) PdfPalette.green else PdfPalette.gold
            }
            canvas.drawText(dateStr, colDate, cursorY + 14f, mutedPaint)
            canvas.drawText(ellipsize("${s.moveName} (${s.moduleType})", bodyPaint, 162f), colMove, cursorY + 14f, bodyPaint)
            canvas.drawText("${s.repetitions}", colReps, cursorY + 14f, bodyPaint)
            canvas.drawText("${s.durationSeconds}s", colTime, cursorY + 14f, bodyPaint)
            canvas.drawText("${s.overallScore}/100", colScore, cursorY + 14f, scorePaint)
            canvas.drawText(ellipsize(s.feedbackSummary, mutedPaint, PAGE_WIDTH - MARGIN_X - colNotes - 6f), colNotes, cursorY + 14f, mutedPaint)
            cursorY += rowH
        }
    }

    drawFooter(canvas, pageNumber)
    pdf.finishPage(currentPage)
    pdf.writeTo(outputStream)
    pdf.close()
}

private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
    if (text.isBlank()) return ""
    if (paint.measureText(text) <= maxWidth) return text
    val ellipsis = "…"
    var end = text.length
    while (end > 0 && paint.measureText(text.substring(0, end) + ellipsis) > maxWidth) {
        end--
    }
    return text.substring(0, end).trimEnd() + ellipsis
}
