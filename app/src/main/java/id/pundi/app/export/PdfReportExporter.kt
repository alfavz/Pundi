package id.pundi.app.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import id.pundi.app.domain.GoalCalculator
import id.pundi.app.model.GoalWithStats
import id.pundi.app.model.SavingTransaction
import id.pundi.app.model.TransactionType
import java.time.LocalDate

object PdfReportExporter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN
    private const val BOTTOM_LIMIT = PAGE_HEIGHT - 56f

    private val sageDark = Color.rgb(45, 106, 79)
    private val warmPaper = Color.rgb(246, 243, 236)
    private val inkColor = Color.rgb(28, 31, 29)
    private val mutedInk = Color.rgb(95, 102, 97)
    private val borderGray = Color.rgb(224, 220, 211)
    private val depositGreen = Color.rgb(45, 106, 79)
    private val withdrawTerracotta = Color.rgb(193, 95, 60)

    fun exportToUri(
        context: Context,
        uri: Uri,
        goals: List<GoalWithStats>,
        transactions: List<SavingTransaction>,
        reportTitle: String,
    ): Result<Unit> = runCatching {
        val doc = PdfDocument()
        try {
            val goalNames = goals.associate { it.goal.id to it.goal.name }
            val filteredTxs = if (goals.size == 1) {
                val targetId = goals.first().goal.id
                transactions.filter { it.goalId == targetId }
            } else {
                transactions
            }

            var pageNumber = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas
            var y = MARGIN

            fun finishAndStartNextPage() {
                drawFooter(canvas, pageNumber)
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = MARGIN
            }

            fun ensureSpace(neededHeight: Float) {
                if (y + neededHeight > BOTTOM_LIMIT) {
                    finishAndStartNextPage()
                }
            }

            // Editorial header banner
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sageDark }
            canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f), 10f, 10f, headerPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(228, 240, 232)
                textSize = 10.5f
            }
            canvas.drawText("Pundi — $reportTitle", MARGIN + 16f, y + 27f, titlePaint)
            val todayLabel = GoalCalculator.formatIndonesianDateLong(LocalDate.now().toEpochDay())
            canvas.drawText("Dicetak pada $todayLabel • 100% Catatan Offline", MARGIN + 16f, y + 46f, subPaint)
            y += 82f

            // Overall summary box
            val totalCollected = goals.sumOf { it.collectedAmount }
            val totalTarget = goals.sumOf { it.goal.targetAmount }
            val activeCount = goals.count { !it.goal.isArchivedCompleted }
            val doneCount = goals.count { it.goal.isArchivedCompleted }

            val boxBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = warmPaper }
            val boxBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = borderGray
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val summaryRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 62f)
            canvas.drawRoundRect(summaryRect, 8f, 8f, boxBg)
            canvas.drawRoundRect(summaryRect, 8f, 8f, boxBorder)

            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 9.5f
            }
            val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            canvas.drawText("Total Terkumpul", MARGIN + 14f, y + 22f, labelPaint)
            canvas.drawText(GoalCalculator.formatRupiah(totalCollected), MARGIN + 14f, y + 42f, valuePaint)

            canvas.drawText("Total Target", MARGIN + 200f, y + 22f, labelPaint)
            canvas.drawText(GoalCalculator.formatRupiah(totalTarget), MARGIN + 200f, y + 42f, valuePaint)

            canvas.drawText("Status Celengan", MARGIN + 370f, y + 22f, labelPaint)
            canvas.drawText("$activeCount Berlangsung • $doneCount Tercapai", MARGIN + 370f, y + 42f, valuePaint)
            y += 80f

            // Goals section
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                textSize = 10f
            }
            val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 9.5f
            }

            canvas.drawText("Daftar Celengan (${goals.size})", MARGIN, y, sectionPaint)
            y += 14f

            for (item in goals) {
                ensureSpace(64f)
                val cardRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 54f)
                canvas.drawRoundRect(cardRect, 6f, 6f, boxBorder)

                val statusText = if (item.goal.isArchivedCompleted) "TERCAPAI" else "${item.progressPercent}%"
                canvas.drawText(truncate(item.goal.name, 42), MARGIN + 12f, y + 19f, valuePaint.apply { textSize = 11.5f })
                canvas.drawText(
                    statusText,
                    PAGE_WIDTH - MARGIN - 64f,
                    y + 19f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = sageDark
                        textSize = 11f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                )

                val info = "Terkumpul ${GoalCalculator.formatRupiah(item.collectedAmount)} / ${GoalCalculator.formatRupiah(item.goal.targetAmount)} • Rencana ${GoalCalculator.formatRupiah(item.goal.planAmount)} ${item.goal.planFrequency.label}"
                canvas.drawText(truncate(info, 78), MARGIN + 12f, y + 34f, smallPaint)

                // Progress bar
                val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(229, 232, 226) }
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sageDark }
                val barLeft = MARGIN + 12f
                val barRight = PAGE_WIDTH - MARGIN - 12f
                val barTop = y + 42f
                canvas.drawRoundRect(RectF(barLeft, barTop, barRight, barTop + 5f), 2.5f, 2.5f, trackPaint)
                val fillRight = barLeft + (barRight - barLeft) * item.progressFraction
                if (fillRight > barLeft + 2f) {
                    canvas.drawRoundRect(RectF(barLeft, barTop, fillRight, barTop + 5f), 2.5f, 2.5f, fillPaint)
                }

                y += 62f
            }

            y += 10f
            ensureSpace(50f)
            canvas.drawText("Riwayat Transaksi (${filteredTxs.size})", MARGIN, y, sectionPaint)
            y += 14f

            fun drawTableHeader() {
                val headBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = warmPaper }
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 20f, headBg)
                val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = inkColor
                    textSize = 9.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText("Tanggal", MARGIN + 6f, y + 13f, headPaint)
                canvas.drawText("Celengan", MARGIN + 82f, y + 13f, headPaint)
                canvas.drawText("Catatan", MARGIN + 225f, y + 13f, headPaint)
                canvas.drawText("Nominal", PAGE_WIDTH - MARGIN - 88f, y + 13f, headPaint)
                y += 22f
            }

            if (filteredTxs.isEmpty()) {
                canvas.drawText("Belum ada transaksi yang tercatat.", MARGIN, y + 12f, smallPaint)
            } else {
                drawTableHeader()
                val dividerPaint = Paint().apply {
                    color = borderGray
                    strokeWidth = 0.75f
                }
                for (tx in filteredTxs) {
                    if (y + 20f > BOTTOM_LIMIT) {
                        finishAndStartNextPage()
                        drawTableHeader()
                    }
                    val dateStr = GoalCalculator.formatIndonesianDate(tx.dateEpochDay)
                    val goalName = truncate(goalNames[tx.goalId] ?: "-", 22)
                    val noteStr = truncate(tx.note.ifBlank { "-" }, 28)
                    val isDeposit = tx.type == TransactionType.DEPOSIT
                    val sign = if (isDeposit) "+" else "-"
                    val amountStr = "$sign${GoalCalculator.formatRupiah(tx.amount)}"

                    canvas.drawText(dateStr, MARGIN + 6f, y + 13f, bodyPaint)
                    canvas.drawText(goalName, MARGIN + 82f, y + 13f, bodyPaint)
                    canvas.drawText(noteStr, MARGIN + 225f, y + 13f, smallPaint)
                    canvas.drawText(
                        amountStr,
                        PAGE_WIDTH - MARGIN - 88f,
                        y + 13f,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = if (isDeposit) depositGreen else withdrawTerracotta
                            textSize = 9.5f
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        }
                    )
                    canvas.drawLine(MARGIN, y + 18f, PAGE_WIDTH - MARGIN, y + 18f, dividerPaint)
                    y += 19f
                }
            }

            drawFooter(canvas, pageNumber)
            doc.finishPage(page)

            context.contentResolver.openOutputStream(uri)?.use { out ->
                doc.writeTo(out)
            } ?: error("Tidak dapat menulis ke file tujuan.")
        } finally {
            doc.close()
        }
    }

    private fun drawFooter(canvas: android.graphics.Canvas, pageNumber: Int) {
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            textSize = 9f
        }
        canvas.drawText("Pundi — Catatan Celengan Offline", MARGIN, PAGE_HEIGHT - 24f, footerPaint)
        canvas.drawText("Halaman $pageNumber", PAGE_WIDTH - MARGIN - 54f, PAGE_HEIGHT - 24f, footerPaint)
    }

    private fun truncate(text: String, maxChars: Int): String =
        if (text.length <= maxChars) text else text.take(maxChars - 1) + "…"
}
