package com.bmsoft.mandooblite.utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import com.bmsoft.mandooblite.data.Customer
import com.bmsoft.mandooblite.data.CustomerAnalytics
import com.bmsoft.mandooblite.data.CustomerProductDrawing
import com.bmsoft.mandooblite.data.InventoryLot
import com.bmsoft.mandooblite.data.InventoryValuationMethod
import com.bmsoft.mandooblite.data.MandoobRepository
import com.bmsoft.mandooblite.data.PdfReportTheme
import com.bmsoft.mandooblite.data.Product
import com.bmsoft.mandooblite.data.ProductMovementSummary
import com.bmsoft.mandooblite.data.RepProfile
import com.bmsoft.mandooblite.data.Supplier
import com.bmsoft.mandooblite.data.Transaction
import com.bmsoft.mandooblite.data.TrialBalanceSummary
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class OfficialInvoicePdfLine(
    val name: String,
    val unit: String = "",
    val quantity: Int,
    val unitPrice: Double,
    val discount: Double = 0.0,
    val tax: Double = 0.0,
    val lineTotal: Double
)

object PdfHelper {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 28
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN * 2)
    private const val APP_BRAND_STAMP_AR = "مندوب لايت المحاسبي (Mandoob Lite) • BM-SOFT®"
    private const val APP_BRAND_STAMP_EN = "Mandoob Lite Accounting System • BM-SOFT®"

    private data class KpiCardItem(
        val label: String,
        val value: String,
        val accentColorHex: String = "#0A3B8A"
    )

    private fun isEnglishReport(context: Context): Boolean {
        val prefs = context.getSharedPreferences("mandoob_prefs", Context.MODE_PRIVATE)
        return when (prefs.getString("report_language", "auto")) {
            "en" -> true
            "ar" -> false
            else -> prefs.getString("app_language", "ar") == "en"
        }
    }

    private fun drawDirectionalText(
        text: String,
        paint: TextPaint,
        xLeft: Float,
        yPos: Float,
        width: Int,
        canvas: Canvas,
        isEnglish: Boolean,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): Float {
        val safeWidth = width.coerceAtLeast(20)
        val dir = if (isEnglish) TextDirectionHeuristics.LTR else TextDirectionHeuristics.RTL
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, safeWidth)
            .setAlignment(alignment)
            .setTextDirection(dir)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(xLeft, yPos)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    private fun measureTextHeight(
        text: String,
        paint: TextPaint,
        width: Int,
        isEnglish: Boolean
    ): Float {
        val safeWidth = width.coerceAtLeast(16)
        val dir = if (isEnglish) TextDirectionHeuristics.LTR else TextDirectionHeuristics.RTL
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, safeWidth)
            .setTextDirection(dir)
            .setIncludePad(false)
            .build()
        return layout.height.toFloat()
    }

    private fun drawOfficialHeader(
        canvas: Canvas,
        repProfile: RepProfile,
        docTitle: String,
        docRef: String,
        pdfTheme: PdfReportTheme = PdfReportTheme.CLASSIC_NAVY,
        isEnglish: Boolean = false,
        overrideHeaderHex: String? = null,
        currencyOverride: String? = null,
        pageHeight: Int = PAGE_HEIGHT
    ): Float {
        val primaryHex = overrideHeaderHex ?: pdfTheme.headerHex
        val headerPaint = Paint().apply {
            color = Color.parseColor(primaryHex)
            isAntiAlias = true
        }
        val accentPaint = Paint().apply {
            color = Color.parseColor(pdfTheme.accentHex)
            isAntiAlias = true
        }
        val pageBorderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
            isAntiAlias = true
        }
        val badgeBgPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            alpha = 90
            isAntiAlias = true
        }
        val badgeBorderPaint = Paint().apply {
            color = Color.parseColor(pdfTheme.accentHex)
            style = Paint.Style.STROKE
            strokeWidth = 1f
            isAntiAlias = true
        }

        val companyPaint = TextPaint().apply {
            color = Color.WHITE
            textSize = 15f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val subPaint = TextPaint().apply {
            color = Color.parseColor("#E2E8F0")
            textSize = 9f
            isAntiAlias = true
        }
        val docTitlePaint = TextPaint().apply {
            color = Color.parseColor("#FEF08A")
            textSize = 12f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val badgeTitlePaint = TextPaint().apply {
            color = Color.parseColor("#FDE68A")
            textSize = 8.5f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val badgeValPaint = TextPaint().apply {
            color = Color.WHITE
            textSize = 9.2f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val standardPaint = TextPaint().apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 8f
            isAntiAlias = true
        }

        // Outer clean page frame
        canvas.drawRoundRect(
            RectF(14f, 14f, (PAGE_WIDTH - 14).toFloat(), (pageHeight - 14).toFloat()),
            8f, 8f, pageBorderPaint
        )

        val bannerTop = 22f
        val bannerBottom = 124f
        val bannerRect = RectF(MARGIN.toFloat(), bannerTop, (PAGE_WIDTH - MARGIN).toFloat(), bannerBottom)
        canvas.drawRoundRect(bannerRect, 10f, 10f, headerPaint)
        // Gold/Accent bottom strip
        canvas.drawRoundRect(
            RectF(MARGIN.toFloat(), bannerBottom - 4f, (PAGE_WIDTH - MARGIN).toFloat(), bannerBottom),
            2f, 2f, accentPaint
        )

        val company = repProfile.companyName.ifBlank {
            if (isEnglish) "Mandoob Lite Commercial Enterprises" else "مؤسسة مندوب لايت للتجارة والتوزيع"
        }
        val repName = repProfile.repName.ifBlank {
            if (isEnglish) "Authorized Accountant / Sales Rep" else "المحاسب / المندوب المعتمد"
        }
        val issueDate = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date())
        val currency = currencyOverride ?: repProfile.defaultCurrency

        // Two-zone header: Metadata badge box + Main identity zone
        val badgeWidth = 158f
        val mainWidth = (CONTENT_WIDTH - badgeWidth - 28f).toInt()
        val badgeX = if (isEnglish) (PAGE_WIDTH - MARGIN - badgeWidth - 10f) else (MARGIN + 10f)
        val mainX = if (isEnglish) (MARGIN + 12f) else (MARGIN + 10f + badgeWidth + 12f)

        val badgeRect = RectF(badgeX, bannerTop + 10f, badgeX + badgeWidth, bannerBottom - 12f)
        canvas.drawRoundRect(badgeRect, 7f, 7f, badgeBgPaint)
        canvas.drawRoundRect(badgeRect, 7f, 7f, badgeBorderPaint)

        val badgeHeader = if (isEnglish) "OFFICIAL DOCUMENT REF" else "المرجع الرسمي للوثيقة"
        val badgeMeta = if (isEnglish) {
            "Ref: $docRef\nIssued: $issueDate\nCurrency: $currency\nStd: IFRS / IAS 2"
        } else {
            "المرجع: $docRef\nالتاريخ: $issueDate\nالعملة: $currency\nالمعيار: IFRS / IAS 2"
        }
        drawDirectionalText(badgeHeader, badgeTitlePaint, badgeX + 8f, bannerTop + 15f, (badgeWidth - 16f).toInt(), canvas, isEnglish, Layout.Alignment.ALIGN_CENTER)
        drawDirectionalText(badgeMeta, badgeValPaint, badgeX + 8f, bannerTop + 30f, (badgeWidth - 16f).toInt(), canvas, isEnglish, Layout.Alignment.ALIGN_CENTER)

        var textY = bannerTop + 11f
        textY += drawDirectionalText(company, companyPaint, mainX, textY, mainWidth, canvas, isEnglish) + 3f

        val contactLine = if (isEnglish) {
            buildString {
                append("Officer: $repName")
                if (repProfile.phone.isNotBlank()) append("  •  Tel: ${repProfile.phone}")
                if (repProfile.address.isNotBlank()) append("\nAddress: ${repProfile.address}")
            }
        } else {
            buildString {
                append("المسؤول / المحاسب: $repName")
                if (repProfile.phone.isNotBlank()) append("  •  هاتف: ${repProfile.phone}")
                if (repProfile.address.isNotBlank()) append("\nالعنوان: ${repProfile.address}")
            }
        }
        textY += drawDirectionalText(contactLine, subPaint, mainX, textY, mainWidth, canvas, isEnglish) + 5f
        drawDirectionalText(docTitle, docTitlePaint, mainX, textY.coerceAtMost(bannerBottom - 36f), mainWidth, canvas, isEnglish)
        val stdStamp = if (isEnglish) "Double-Entry Verified • CPA Certified Layout" else "مُدقّق بنظام القيد المزدوج • نموذج محاسبي معتمد"
        drawDirectionalText(stdStamp, standardPaint, mainX, bannerBottom - 17f, mainWidth, canvas, isEnglish)

        return bannerBottom + 10f
    }

    private fun drawDualInfoCards(
        canvas: Canvas,
        yStart: Float,
        leftCardTitle: String,
        leftLines: List<String>,
        rightCardTitle: String,
        rightLines: List<String>,
        pdfTheme: PdfReportTheme,
        isEnglish: Boolean
    ): Float {
        val gap = 10f
        val cardW = (CONTENT_WIDTH - gap) / 2f
        val cardBgPaint = Paint().apply { color = Color.parseColor("#F8FAFC"); isAntiAlias = true }
        val cardBorderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
            isAntiAlias = true
        }
        val stripPaint = Paint().apply {
            color = Color.parseColor(pdfTheme.headerHex)
            isAntiAlias = true
        }
        val titlePaint = TextPaint().apply {
            color = Color.parseColor(pdfTheme.headerHex)
            textSize = 9.5f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = TextPaint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 8.8f
            isAntiAlias = true
        }

        val leftBody = leftLines.joinToString("\n")
        val rightBody = rightLines.joinToString("\n")
        val textW = (cardW - 22f).toInt()
        val h1 = measureTextHeight(leftBody, bodyPaint, textW, isEnglish)
        val h2 = measureTextHeight(rightBody, bodyPaint, textW, isEnglish)
        val cardHeight = maxOf(h1, h2) + 32f

        val cards = if (isEnglish) {
            listOf(
                Triple(MARGIN.toFloat(), leftCardTitle, leftBody),
                Triple(MARGIN + cardW + gap, rightCardTitle, rightBody)
            )
        } else {
            // In RTL, primary party card goes on the right, secondary/issuer details on the left
            listOf(
                Triple(MARGIN.toFloat(), rightCardTitle, rightBody),
                Triple(MARGIN + cardW + gap, leftCardTitle, leftBody)
            )
        }

        cards.forEach { (x, title, body) ->
            val rect = RectF(x, yStart, x + cardW, yStart + cardHeight)
            canvas.drawRoundRect(rect, 7f, 7f, cardBgPaint)
            canvas.drawRoundRect(rect, 7f, 7f, cardBorderPaint)
            val stripX = if (isEnglish) x else (x + cardW - 4f)
            canvas.drawRoundRect(RectF(stripX, yStart + 3f, stripX + 4f, yStart + cardHeight - 3f), 2f, 2f, stripPaint)

            val innerX = if (isEnglish) x + 10f else x + 8f
            drawDirectionalText(title, titlePaint, innerX, yStart + 7f, textW, canvas, isEnglish)
            drawDirectionalText(body, bodyPaint, innerX, yStart + 21f, textW, canvas, isEnglish)
        }

        return yStart + cardHeight + 9f
    }

    private fun drawKpiStrip(
        canvas: Canvas,
        yStart: Float,
        items: List<KpiCardItem>,
        isEnglish: Boolean
    ): Float {
        if (items.isEmpty()) return yStart
        val ordered = if (isEnglish) items else items.reversed()
        val gap = 7f
        val cardW = (CONTENT_WIDTH - gap * (ordered.size - 1)) / ordered.size
        val cardH = 42f

        ordered.forEachIndexed { idx, item ->
            val x = MARGIN + idx * (cardW + gap)
            val bgPaint = Paint().apply { color = Color.WHITE; isAntiAlias = true }
            val borderPaint = Paint().apply {
                color = Color.parseColor("#CBD5E1")
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
                isAntiAlias = true
            }
            val topBarPaint = Paint().apply {
                color = Color.parseColor(item.accentColorHex)
                isAntiAlias = true
            }
            val lblPaint = TextPaint().apply {
                color = Color.parseColor("#475569")
                textSize = 8f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val valPaint = TextPaint().apply {
                color = Color.parseColor(item.accentColorHex)
                textSize = 10.5f
                isFakeBoldText = true
                isAntiAlias = true
            }

            val rect = RectF(x, yStart, x + cardW, yStart + cardH)
            canvas.drawRoundRect(rect, 6f, 6f, bgPaint)
            canvas.drawRoundRect(rect, 6f, 6f, borderPaint)
            canvas.drawRoundRect(RectF(x + 1f, yStart, x + cardW - 1f, yStart + 3f), 2f, 2f, topBarPaint)

            val innerW = (cardW - 10f).toInt()
            drawDirectionalText(item.label, lblPaint, x + 5f, yStart + 7f, innerW, canvas, isEnglish, Layout.Alignment.ALIGN_CENTER)
            drawDirectionalText(item.value, valPaint, x + 5f, yStart + 21f, innerW, canvas, isEnglish, Layout.Alignment.ALIGN_CENTER)
        }

        return yStart + cardH + 9f
    }

    private fun drawSummaryBox(
        canvas: Canvas,
        yStart: Float,
        lines: List<String>,
        pdfTheme: PdfReportTheme,
        isEnglish: Boolean
    ): Float {
        val boxPaint = Paint().apply { color = Color.parseColor(pdfTheme.tintHex); isAntiAlias = true }
        val borderPaint = Paint().apply {
            color = Color.parseColor(pdfTheme.headerHex)
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
            isAntiAlias = true
        }
        val linePaint = TextPaint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val measuredHeights = lines.map { measureTextHeight(it, linePaint, CONTENT_WIDTH - 24, isEnglish) }
        val boxHeight = measuredHeights.sum() + (lines.size * 5f) + 14f
        val rect = RectF(MARGIN.toFloat(), yStart, (PAGE_WIDTH - MARGIN).toFloat(), yStart + boxHeight)
        canvas.drawRoundRect(rect, 8f, 8f, boxPaint)
        canvas.drawRoundRect(rect, 8f, 8f, borderPaint)

        var y = yStart + 8f
        lines.forEach { line ->
            y += drawDirectionalText(line, linePaint, MARGIN + 12f, y, CONTENT_WIDTH - 24, canvas, isEnglish) + 4f
        }
        return yStart + boxHeight + 9f
    }

    private fun drawTableHeaderRow(
        canvas: Canvas,
        y: Float,
        columns: List<Pair<String, Float>>,
        pdfTheme: PdfReportTheme,
        isEnglish: Boolean
    ): Float {
        val orderedCols = if (isEnglish) columns.reversed() else columns
        val bgPaint = Paint().apply { color = Color.parseColor(pdfTheme.headerHex); isAntiAlias = true }
        val accentLinePaint = Paint().apply {
            color = Color.parseColor(pdfTheme.accentHex)
            strokeWidth = 1.6f
            isAntiAlias = true
        }
        val dividerPaint = Paint().apply {
            color = Color.WHITE
            alpha = 55
            strokeWidth = 0.7f
        }
        val headPaint = TextPaint().apply {
            color = Color.WHITE
            textSize = 9f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val headerH = 25f
        canvas.drawRoundRect(
            RectF(MARGIN.toFloat(), y, (PAGE_WIDTH - MARGIN).toFloat(), y + headerH),
            4f, 4f, bgPaint
        )
        canvas.drawLine(MARGIN.toFloat(), y + headerH, (PAGE_WIDTH - MARGIN).toFloat(), y + headerH, accentLinePaint)

        var x = MARGIN.toFloat()
        orderedCols.forEachIndexed { idx, (title, fraction) ->
            val colWidth = CONTENT_WIDTH * fraction
            drawDirectionalText(title, headPaint, x + 4f, y + 6f, (colWidth - 8f).toInt(), canvas, isEnglish, Layout.Alignment.ALIGN_CENTER)
            if (idx < orderedCols.lastIndex) {
                canvas.drawLine(x + colWidth, y + 4f, x + colWidth, y + headerH - 4f, dividerPaint)
            }
            x += colWidth
        }
        return y + headerH + 2f
    }

    private fun drawTableRow(
        canvas: Canvas,
        y: Float,
        idx: Int,
        cells: List<Pair<String, Float>>,
        isEnglish: Boolean,
        bold: Boolean = false
    ): Float {
        val orderedCells = if (isEnglish) cells.reversed() else cells
        val rowBg = Paint().apply {
            color = if (bold) Color.parseColor("#E2E8F0") else if (idx % 2 == 1) Color.parseColor("#F8FAFC") else Color.WHITE
        }
        val gridPaint = Paint().apply {
            color = if (bold) Color.parseColor("#0F172A") else Color.parseColor("#CBD5E1")
            strokeWidth = if (bold) 1.2f else 0.55f
        }
        val vGridPaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 0.5f
        }
        val textPaint = TextPaint().apply {
            color = Color.parseColor("#0F172A")
            textSize = if (bold) 9.6f else 8.9f
            isFakeBoldText = bold
            isAntiAlias = true
        }

        var maxH = 14f
        orderedCells.forEach { (txt, fraction) ->
            val w = (CONTENT_WIDTH * fraction).toInt() - 8
            val h = measureTextHeight(txt, textPaint, w, isEnglish)
            if (h > maxH) maxH = h
        }
        val rowHeight = maxH + 9f

        canvas.drawRect(MARGIN.toFloat(), y, (PAGE_WIDTH - MARGIN).toFloat(), y + rowHeight, rowBg)
        canvas.drawLine(MARGIN.toFloat(), y + rowHeight, (PAGE_WIDTH - MARGIN).toFloat(), y + rowHeight, gridPaint)
        if (bold) {
            // Double accounting underline on Grand Total rows
            canvas.drawLine(MARGIN.toFloat(), y + rowHeight + 2.2f, (PAGE_WIDTH - MARGIN).toFloat(), y + rowHeight + 2.2f, gridPaint)
        }

        var x = MARGIN.toFloat()
        orderedCells.forEachIndexed { cellIdx, (txt, fraction) ->
            val colW = CONTENT_WIDTH * fraction
            drawDirectionalText(txt, textPaint, x + 4f, y + 4.5f, (colW - 8f).toInt(), canvas, isEnglish)
            if (cellIdx < orderedCells.lastIndex) {
                canvas.drawLine(x + colW, y, x + colW, y + rowHeight, vGridPaint)
            }
            x += colW
        }
        return y + rowHeight + (if (bold) 3f else 0f)
    }

    private fun drawDoubleEntryBox(
        canvas: Canvas,
        yStart: Float,
        title: String,
        entries: List<Triple<String, String, String>>, // (AccountCode & Name, Debit, Credit)
        pdfTheme: PdfReportTheme,
        isEnglish: Boolean
    ): Float {
        val headerBg = Paint().apply { color = Color.parseColor("#F1F5F9"); isAntiAlias = true }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#94A3B8")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
            isAntiAlias = true
        }
        val titlePaint = TextPaint().apply {
            color = Color.parseColor(pdfTheme.headerHex)
            textSize = 9.2f
            isFakeBoldText = true
            isAntiAlias = true
        }

        val topY = yStart + 2f
        val titleRect = RectF(MARGIN.toFloat(), topY, (PAGE_WIDTH - MARGIN).toFloat(), topY + 21f)
        canvas.drawRoundRect(titleRect, 5f, 5f, headerBg)
        canvas.drawRoundRect(titleRect, 5f, 5f, borderPaint)
        drawDirectionalText(title, titlePaint, MARGIN + 10f, topY + 5f, CONTENT_WIDTH - 20, canvas, isEnglish)

        var y = topY + 23f
        val cols = if (isEnglish) listOf(
            "Credit" to 0.18f,
            "Debit" to 0.18f,
            "Accounting Leg (IFRS / Double-Entry)" to 0.64f
        ) else listOf(
            "دائن (Credit)" to 0.18f,
            "مدين (Debit)" to 0.18f,
            "الحساب المحاسبي (القيد المزدوج)" to 0.64f
        )
        y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEnglish)
        entries.forEachIndexed { idx, (acct, dr, cr) ->
            y = drawTableRow(
                canvas, y, idx,
                listOf(cr to 0.18f, dr to 0.18f, acct to 0.64f),
                isEnglish
            )
        }
        return y + 8f
    }

    private fun drawOfficialFooter(
        canvas: Canvas,
        repProfile: RepProfile,
        pageNum: Int,
        isEnglish: Boolean,
        withSignatures: Boolean = false,
        pageHeight: Int = PAGE_HEIGHT
    ) {
        val linePaint = Paint().apply { color = Color.parseColor("#94A3B8"); strokeWidth = 0.8f }
        val sigBoxPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }
        val sigPaint = TextPaint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 8.8f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val footerPaint = TextPaint().apply { color = Color.parseColor("#475569"); textSize = 8.2f; isAntiAlias = true }

        if (withSignatures) {
            val sigTop = pageHeight - 86f
            val sigH = 34f
            val gap = 10f
            val colW = (CONTENT_WIDTH - gap * 2) / 3f
            val labels = if (isEnglish) {
                listOf("Prepared By / Rep", "Client / Receiver", "Auditor & Official Stamp")
            } else {
                listOf("إعداد المحاسب / المندوب", "توقيع العميل / المستلم", "الاعتماد والختم الرسمي")
            }
            val orderedLabels = if (isEnglish) labels else labels.reversed()
            orderedLabels.forEachIndexed { idx, lbl ->
                val x = MARGIN + idx * (colW + gap)
                canvas.drawRoundRect(RectF(x, sigTop, x + colW, sigTop + sigH), 5f, 5f, sigBoxPaint)
                drawDirectionalText(lbl, sigPaint, x + 6f, sigTop + 5f, (colW - 12f).toInt(), canvas, isEnglish, Layout.Alignment.ALIGN_CENTER)
            }
        }

        canvas.drawLine(MARGIN.toFloat(), pageHeight - 44f, (PAGE_WIDTH - MARGIN).toFloat(), pageHeight - 44f, linePaint)
        val note = if (isEnglish) {
            repProfile.footerNote.ifBlank { "Certified CPA / IFRS Double-Entry Accounting Record" }
        } else {
            repProfile.footerNote.ifBlank { "وثيقة محاسبية صادرة ومعتمدة وفق نظام القيد المزدوج (IFRS / IAS 2)" }
        }
        val stamp = if (isEnglish) APP_BRAND_STAMP_EN else APP_BRAND_STAMP_AR
        drawDirectionalText("$note  •  $stamp", footerPaint, MARGIN.toFloat(), pageHeight - 36f, CONTENT_WIDTH - 55, canvas, isEnglish)
        canvas.drawText("P.$pageNum", (PAGE_WIDTH - MARGIN - 34).toFloat(), pageHeight - 26f, footerPaint)
    }

    private fun docRefCode(prefix: String): String =
        "$prefix-${SimpleDateFormat("yyMMdd-HHmm", Locale.US).format(Date())}"

    // 0. الفاتورة التجارية / الضريبية الرسمية المعتمدة (Official Commercial Invoice / Credit Note)
    fun generateOfficialInvoicePdf(
        context: Context,
        invoiceNumber: String,
        invoiceType: String, // "sale", "sale_return", "purchase"
        partyName: String,
        partyPhone: String = "",
        partyAddress: String = "",
        paymentMethod: String,
        dateMillis: Long,
        dueDateMillis: Long? = null,
        currency: String,
        notes: String = "",
        lines: List<OfficialInvoicePdfLine>,
        subTotal: Double,
        totalDiscount: Double = 0.0,
        totalTax: Double = 0.0,
        paidAmount: Double = 0.0,
        grandTotal: Double,
        valuationMethod: InventoryValuationMethod = InventoryValuationMethod.FIFO,
        repProfile: RepProfile = RepProfile(),
        pdfTheme: PdfReportTheme = PdfReportTheme.CLASSIC_NAVY,
        isManagementCopy: Boolean = false,
        managementProfit: Double = 0.0
    ): File {
        val isEn = isEnglishReport(context)
        val pdfDocument = PdfDocument()
        var pageNumber = 1
        val ref = invoiceNumber.ifBlank { docRefCode("INV") }
        var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        val headerColorOverride = when {
            pdfTheme == PdfReportTheme.MINIMAL_BW -> pdfTheme.headerHex
            invoiceType == "sale_return" || invoiceType == "return" -> "#B45309"
            invoiceType == "purchase" -> "#4338CA"
            else -> null
        }

        val docTitle = if (isEn) {
            val base = when (invoiceType) {
                "sale_return", "return" -> "Sales Return Credit Note"
                "purchase" -> "Purchase & Stock Receipt Invoice"
                else -> "Commercial Sales Invoice"
            }
            if (isManagementCopy) "$base (Management Copy)" else base
        } else {
            val base = when (invoiceType) {
                "sale_return", "return" -> "إشعار مرتجع مبيعات"
                "purchase" -> "فاتورة مشتريات وتوريد"
                else -> "فاتورة مبيعات رسمية"
            }
            if (isManagementCopy) "$base (نسخة الإدارة المحاسبية)" else base
        }

        var y = drawOfficialHeader(
            canvas, repProfile, docTitle, ref, pdfTheme, isEn,
            overrideHeaderHex = headerColorOverride,
            currencyOverride = currency
        )

        val dateStr = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date(dateMillis))
        val dueStr = dueDateMillis?.let { SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(it)) }
            ?: (if (isEn) "Immediate / Cash" else "عند الطلب / نقدي")
        val remainingDue = (grandTotal - paidAmount).coerceAtLeast(0.0)

        val partyRoleTitle = if (isEn) {
            if (invoiceType == "purchase") "SUPPLIER / VENDOR DETAILS" else "BILL TO / CUSTOMER DETAILS"
        } else {
            if (invoiceType == "purchase") "بيانات المورد / البائع" else "بيانات العميل / المشتري"
        }
        val issuerRoleTitle = if (isEn) "INVOICE & PAYMENT TERMS" else "تفاصيل الفاتورة والسداد"

        val partyInfoLines = if (isEn) listOf(
            "Name: $partyName",
            "Phone: ${partyPhone.ifBlank { "-" }}",
            "Address: ${partyAddress.ifBlank { "-" }}"
        ) else listOf(
            "الاسم: $partyName",
            "الهاتف: ${partyPhone.ifBlank { "-" }}",
            "العنوان: ${partyAddress.ifBlank { "-" }}"
        )

        val invoiceMetaLines = if (isEn) {
            buildList {
                add("Invoice Date: $dateStr")
                add("Payment Method: $paymentMethod   |   Due: $dueStr")
                if (isManagementCopy) {
                    add("IAS 2 Valuation: ${valuationMethod.labelEn}   |   Items: ${lines.size}")
                } else {
                    add("Items Count: ${lines.size}   |   Currency: $currency")
                }
            }
        } else {
            buildList {
                add("تاريخ الفاتورة: $dateStr")
                add("طريقة الدفع: $paymentMethod   |   الاستحقاق: $dueStr")
                if (isManagementCopy) {
                    add("تقييم المخزون (IAS 2): ${valuationMethod.labelAr}   |   الأصناف: ${lines.size}")
                } else {
                    add("عدد الأصناف: ${lines.size}   |   العملة: $currency")
                }
            }
        }

        y = drawDualInfoCards(canvas, y, issuerRoleTitle, invoiceMetaLines, partyRoleTitle, partyInfoLines, pdfTheme, isEn)

        val kpis = if (isEn) {
            buildList {
                add(KpiCardItem("Subtotal", "${fmt(subTotal)} $currency", pdfTheme.headerHex))
                add(KpiCardItem("Discount", "${fmt(totalDiscount)} $currency", "#B45309"))
                add(KpiCardItem("Tax / VAT", "${fmt(totalTax)} $currency", "#0369A1"))
                add(KpiCardItem("Net Total", "${fmt(grandTotal)} $currency", "#047857"))
                if (isManagementCopy) {
                    add(KpiCardItem("Est. Profit", "${fmt(managementProfit)} $currency", "#6D28D9"))
                }
            }
        } else {
            buildList {
                add(KpiCardItem("الإجمالي الفرعي", "${fmt(subTotal)} $currency", pdfTheme.headerHex))
                add(KpiCardItem("الخصم", "${fmt(totalDiscount)} $currency", "#B45309"))
                add(KpiCardItem("الضريبة", "${fmt(totalTax)} $currency", "#0369A1"))
                add(KpiCardItem("صافي الفاتورة", "${fmt(grandTotal)} $currency", "#047857"))
                if (isManagementCopy) {
                    add(KpiCardItem("الربح المقدر", "${fmt(managementProfit)} $currency", "#6D28D9"))
                }
            }
        }
        y = drawKpiStrip(canvas, y, kpis, isEn)

        val cols = if (isEn) listOf(
            "Line Total" to 0.19f,
            "Disc / Tax" to 0.14f,
            "Unit Price" to 0.15f,
            "Qty" to 0.10f,
            "Item Description & Unit" to 0.35f,
            "#" to 0.07f
        ) else listOf(
            "الإجمالي" to 0.19f,
            "خصم / ضريبة" to 0.14f,
            "سعر الوحدة" to 0.15f,
            "الكمية" to 0.10f,
            "بيان الصنف والوحدة" to 0.35f,
            "#" to 0.07f
        )

        y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)

        lines.forEachIndexed { idx, line ->
            if (y > PAGE_HEIGHT - 210f) {
                drawOfficialFooter(canvas, repProfile, pageNumber, isEn)
                pdfDocument.finishPage(page)
                pageNumber++
                page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = drawOfficialHeader(
                    canvas, repProfile,
                    if (isEn) "$docTitle (Cont.)" else "$docTitle (تابع)",
                    ref, pdfTheme, isEn,
                    overrideHeaderHex = headerColorOverride,
                    currencyOverride = currency
                )
                y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)
            }
            val itemLabel = if (line.unit.isNotBlank()) "${line.name} (${line.unit})" else line.name
            val discTaxLabel = buildString {
                if (line.discount > 0.005) append("-${fmt(line.discount)}")
                if (line.tax > 0.005) {
                    if (isNotEmpty()) append(" / ")
                    append("+${fmt(line.tax)}")
                }
                if (isEmpty()) append("-")
            }
            y = drawTableRow(
                canvas, y, idx,
                listOf(
                    fmt(line.lineTotal) to 0.19f,
                    discTaxLabel to 0.14f,
                    fmt(line.unitPrice) to 0.15f,
                    "${line.quantity}" to 0.10f,
                    itemLabel to 0.35f,
                    "${idx + 1}" to 0.07f
                ),
                isEn
            )
        }

        // Grand Total Row
        val totalQty = lines.sumOf { it.quantity }
        y = drawTableRow(
            canvas, y, 0,
            listOf(
                "${fmt(grandTotal)} $currency" to 0.19f,
                "-" to 0.14f,
                "-" to 0.15f,
                "$totalQty" to 0.10f,
                (if (isEn) "GRAND TOTAL" else "الإجمالي النهائي المستحق") to 0.35f,
                "Σ" to 0.07f
            ),
            isEn,
            bold = true
        ) + 8f

        if (y > PAGE_HEIGHT - 220f) {
            drawOfficialFooter(canvas, repProfile, pageNumber, isEn)
            pdfDocument.finishPage(page)
            pageNumber++
            page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            y = drawOfficialHeader(
                canvas, repProfile,
                if (isEn) "$docTitle (Cont.)" else "$docTitle (تابع)",
                ref, pdfTheme, isEn,
                overrideHeaderHex = headerColorOverride,
                currencyOverride = currency
            )
        }

        val settlementSummary = if (isEn) {
            buildList {
                add("Paid Now: ${fmt(paidAmount)} $currency   |   Remaining Balance: ${fmt(remainingDue)} $currency")
                if (notes.isNotBlank()) add("Notes: $notes")
                if (!isManagementCopy) add("Thank you for your business! We appreciate your continued trust.")
            }
        } else {
            buildList {
                add("المبلغ المدفوع: ${fmt(paidAmount)} $currency   |   المتبقي على الحساب: ${fmt(remainingDue)} $currency")
                if (notes.isNotBlank()) add("ملاحظات الفاتورة: $notes")
                if (!isManagementCopy) add("شكراً لتعاملكم معنا • تسعدنا خدمتكم دائماً.")
            }
        }
        y = drawSummaryBox(canvas, y, settlementSummary, pdfTheme, isEn)

        if (isManagementCopy) {
            val entries = when (invoiceType) {
                "purchase" -> if (isEn) listOf(
                    Triple("1100 • Merchandise Inventory (IAS 2)", fmt(grandTotal), "-"),
                    Triple(if (remainingDue > 0.005) "2000 / 1010 • Supplier Payable / Cash" else "1010 • Cash / Bank", "-", fmt(grandTotal))
                ) else listOf(
                    Triple("1100 • مخزون البضاعة (IAS 2)", fmt(grandTotal), "-"),
                    Triple(if (remainingDue > 0.005) "2000 / 1010 • الموردين / الصندوق" else "1010 • الصندوق / البنك", "-", fmt(grandTotal))
                )
                "sale_return", "return" -> if (isEn) listOf(
                    Triple("4000 • Sales Revenue / Returns", fmt(grandTotal), "-"),
                    Triple("1000 / 1010 • Customer Receivable / Cash", "-", fmt(grandTotal))
                ) else listOf(
                    Triple("4000 • مردودات المبيعات", fmt(grandTotal), "-"),
                    Triple("1000 / 1010 • ذمم العملاء / الصندوق", "-", fmt(grandTotal))
                )
                else -> if (isEn) listOf(
                    Triple(if (remainingDue > 0.005) "1000 / 1010 • Customer Receivable / Cash" else "1010 • Cash / Bank", fmt(grandTotal), "-"),
                    Triple("4000 • Sales Revenue (Net of Tax/Disc)", "-", fmt(grandTotal - totalTax)),
                    Triple("5010 / 1100 • COGS & Inventory (${valuationMethod.name}) • Profit: ${fmt(managementProfit)}", "Auto", "Auto")
                ) else listOf(
                    Triple(if (remainingDue > 0.005) "1000 / 1010 • ذمم العملاء / الصندوق" else "1010 • الصندوق / البنك", fmt(grandTotal), "-"),
                    Triple("4000 • إيرادات المبيعات", "-", fmt(grandTotal - totalTax)),
                    Triple("5010 / 1100 • تكلفة المبيعات والمخزون (${valuationMethod.name}) • الربح: ${fmt(managementProfit)}", "آلي", "آلي")
                )
            }
            drawDoubleEntryBox(
                canvas, y,
                if (isEn) "Management CPA Double-Entry Summary" else "ملخص القيد المزدوج وتكلفة المبيعات (نسخة الإدارة)",
                entries, pdfTheme, isEn
            )
        }

        drawOfficialFooter(canvas, repProfile, pageNumber, isEn, withSignatures = true)
        pdfDocument.finishPage(page)

        val safeRef = ref.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val copyTag = if (isManagementCopy) "mgmt" else "cust"
        val file = File(context.cacheDir, "official_invoice_${copyTag}_$safeRef.pdf")
        file.outputStream().use { pdfDocument.writeTo(it) }
        pdfDocument.close()
        return file
    }

    // 1. كشف حساب عميل رسمي
    fun generateStatementPdf(
        context: Context,
        partyName: String,
        balance: Double,
        transactions: List<Transaction>,
        currency: String = "ريال يمني",
        repProfile: RepProfile = RepProfile(),
        pdfTheme: PdfReportTheme = PdfReportTheme.CLASSIC_NAVY
    ): File {
        val isEn = isEnglishReport(context)
        val pdfDocument = PdfDocument()
        var pageNumber = 1
        val ref = docRefCode("STMT")
        var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        val title = if (isEn) "Official Certified Customer Account Statement" else "كشف حساب عميل رسمي معتمد"
        var y = drawOfficialHeader(canvas, repProfile, title, ref, pdfTheme, isEn, currencyOverride = currency)

        val rows = MandoobRepository.calculateRunningBalances(transactions)
        val totalDebit = transactions.sumOf {
            when (it.type) {
                "sale" -> if (it.paymentMethod == "آجل" || it.paymentMethod == "Credit") it.amount else 0.0
                "disbursement" -> if (it.partyId > 0L) it.amount else 0.0
                else -> 0.0
            }
        }
        val totalCredit = transactions.sumOf {
            when (it.type) {
                "payment", "return" -> it.amount
                else -> 0.0
            }
        }

        val firstDate = transactions.minOfOrNull { it.date }
        val lastDate = transactions.maxOfOrNull { it.date }
        val df = SimpleDateFormat("yyyy/MM/dd", Locale.US)
        val periodStr = if (firstDate != null && lastDate != null) {
            "${df.format(Date(firstDate))} → ${df.format(Date(lastDate))}"
        } else "-"

        y = drawDualInfoCards(
            canvas, y,
            if (isEn) "STATEMENT PERIOD & SCOPE" else "نطاق وتفاصيل الكشف",
            if (isEn) listOf(
                "Period: $periodStr",
                "Total Entries: ${transactions.size}",
                "Currency: $currency"
            ) else listOf(
                "الفترة: $periodStr",
                "عدد القيود المسجلة: ${transactions.size}",
                "عملة الحساب: $currency"
            ),
            if (isEn) "ACCOUNT HOLDER (CUSTOMER)" else "بيانات الحساب / العميل",
            if (isEn) listOf(
                "Account Name: $partyName",
                "Account Type: Trade Receivable (1000)",
                "Closing Status: ${formatBalanceStatus(balance, true)}"
            ) else listOf(
                "اسم العميل: $partyName",
                "التصنيف: ذمم العملاء المدينة (1000)",
                "حالة الرصيد: ${formatBalanceStatus(balance, false)}"
            ),
            pdfTheme, isEn
        )

        y = drawKpiStrip(
            canvas, y,
            if (isEn) listOf(
                KpiCardItem("Entries", "${transactions.size}", pdfTheme.headerHex),
                KpiCardItem("Total Debit (+)", fmt(totalDebit), "#B91C1C"),
                KpiCardItem("Total Credit (-)", fmt(totalCredit), "#047857"),
                KpiCardItem("Closing Balance", formatBalanceShort(balance, true), "#0A3B8A")
            ) else listOf(
                KpiCardItem("عدد الحركات", "${transactions.size}", pdfTheme.headerHex),
                KpiCardItem("إجمالي المدين (عليه)", fmt(totalDebit), "#B91C1C"),
                KpiCardItem("إجمالي الدائن (له)", fmt(totalCredit), "#047857"),
                KpiCardItem("الرصيد النهائي", formatBalanceShort(balance, false), "#0A3B8A")
            ),
            isEn
        )

        val cols = if (isEn) listOf(
            "Running Bal" to 0.20f,
            "Credit (-)" to 0.14f,
            "Debit (+)" to 0.14f,
            "Particulars & Voucher Ref" to 0.36f,
            "Date" to 0.16f
        ) else listOf(
            "الرصيد التراكمي" to 0.20f,
            "دائن (-)" to 0.14f,
            "مدين (+)" to 0.14f,
            "البيان ورقم السند" to 0.36f,
            "التاريخ" to 0.16f
        )
        y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)

        rows.forEachIndexed { idx, (tx, runningBal) ->
            if (y > PAGE_HEIGHT - 105f) {
                drawOfficialFooter(canvas, repProfile, pageNumber, isEn)
                pdfDocument.finishPage(page)
                pageNumber++
                page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = drawOfficialHeader(canvas, repProfile, if (isEn) "Customer Statement (Cont.)" else "كشف حساب عميل (تابع)", ref, pdfTheme, isEn, currencyOverride = currency)
                y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)
            }

            val debit = when (tx.type) {
                "sale" -> if (tx.paymentMethod == "آجل" || tx.paymentMethod == "Credit") tx.amount else 0.0
                "disbursement" -> if (tx.partyId > 0L) tx.amount else 0.0
                else -> 0.0
            }
            val credit = if (tx.type == "payment" || tx.type == "return") tx.amount else 0.0
            val desc = buildString {
                if (isEn) {
                    when (tx.type) {
                        "sale" -> append("Sales Invoice (${tx.paymentMethod}): ${tx.productName ?: "Item"} ×${tx.quantity}")
                        "payment" -> append("Receipt Voucher (${tx.paymentMethod})")
                        "disbursement" -> append("Payment Voucher (${tx.paymentMethod})")
                        "return" -> append("Sales Return: ${tx.productName ?: "Item"} ×${tx.quantity}")
                        else -> append(tx.type)
                    }
                } else {
                    when (tx.type) {
                        "sale" -> append("فاتورة بيع (${tx.paymentMethod}): ${tx.productName ?: "صنف"} ×${tx.quantity}")
                        "payment" -> append("سند قبض (${tx.paymentMethod})")
                        "disbursement" -> append("سند صرف (${tx.paymentMethod})")
                        "return" -> append("مرتجع مبيعات: ${tx.productName ?: "صنف"} ×${tx.quantity}")
                        else -> append(tx.type)
                    }
                }
                if (tx.voucherNumber.isNotBlank()) append(" [${tx.voucherNumber}]")
                if (tx.notes.isNotBlank()) append(" - ${tx.notes}")
            }

            y = drawTableRow(
                canvas, y, idx,
                listOf(
                    formatBalanceShort(runningBal, isEn) to 0.20f,
                    (if (credit > 0) fmt(credit) else "-") to 0.14f,
                    (if (debit > 0) fmt(debit) else "-") to 0.14f,
                    desc to 0.36f,
                    df.format(Date(tx.date)) to 0.16f
                ),
                isEn
            )
        }

        y = drawTableRow(
            canvas, y, 0,
            listOf(
                formatBalanceShort(balance, isEn) to 0.20f,
                fmt(totalCredit) to 0.14f,
                fmt(totalDebit) to 0.14f,
                (if (isEn) "Statement Grand Total" else "الإجمالي العام المعتمد للكشف") to 0.36f,
                "Σ" to 0.16f
            ),
            isEn,
            bold = true
        )

        drawOfficialFooter(canvas, repProfile, pageNumber, isEn, withSignatures = true)
        pdfDocument.finishPage(page)

        val safeName = partyName.replace(Regex("[^a-zA-Z0-9_\\u0600-\\u06FF]"), "_").ifBlank { "customer" }
        val file = File(context.cacheDir, "statement_$safeName.pdf")
        file.outputStream().use { pdfDocument.writeTo(it) }
        pdfDocument.close()
        return file
    }

    // 2. كشف حساب مورد رسمي
    fun generateSupplierStatementPdf(
        context: Context,
        supplier: Supplier,
        transactions: List<Transaction>,
        repProfile: RepProfile,
        pdfTheme: PdfReportTheme = PdfReportTheme.CLASSIC_NAVY
    ): File {
        val isEn = isEnglishReport(context)
        val pdfDocument = PdfDocument()
        var pageNumber = 1
        val ref = docRefCode("SUP")
        var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        var y = drawOfficialHeader(
            canvas, repProfile,
            if (isEn) "Official Certified Supplier Account Statement" else "كشف حساب مورد رسمي معتمد",
            ref, pdfTheme, isEn, currencyOverride = supplier.currency
        )
        val rows = MandoobRepository.calculateSupplierRunningBalances(transactions)
        val totalSupplyCredit = transactions.filter { it.type == "purchase" && (it.paymentMethod == "آجل" || it.paymentMethod == "Credit") }.sumOf { it.amount }
        val totalPaidDebit = transactions.filter { it.type == "supplier_payment" || it.type == "supplier_return" }.sumOf { it.amount }

        y = drawDualInfoCards(
            canvas, y,
            if (isEn) "PAYABLES ACCOUNT SUMMARY" else "ملخص الحساب المالي",
            if (isEn) listOf(
                "Account Code: 2000 • Accounts Payable",
                "Entries Count: ${transactions.size}",
                "Currency: ${supplier.currency}"
            ) else listOf(
                "رمز الحساب: 2000 • ذمم الموردين الدائنة",
                "عدد الحركات: ${transactions.size}",
                "العملة: ${supplier.currency}"
            ),
            if (isEn) "SUPPLIER / VENDOR" else "بيانات المورد",
            if (isEn) listOf(
                "Supplier: ${supplier.name}",
                "Phone: ${supplier.phone.ifBlank { "-" }}",
                "Net Status: ${formatSupplierBalance(supplier.balance, true)}"
            ) else listOf(
                "اسم المورد: ${supplier.name}",
                "الهاتف: ${supplier.phone.ifBlank { "-" }}",
                "الرصيد الصافي: ${formatSupplierBalance(supplier.balance, false)}"
            ),
            pdfTheme, isEn
        )

        y = drawKpiStrip(
            canvas, y,
            if (isEn) listOf(
                KpiCardItem("Entries", "${transactions.size}", pdfTheme.headerHex),
                KpiCardItem("Credit Supply (+)", fmt(totalSupplyCredit), "#4338CA"),
                KpiCardItem("Payments/Ret (-)", fmt(totalPaidDebit), "#047857"),
                KpiCardItem("Net Payable", formatSupplierShort(supplier.balance, true), "#B45309")
            ) else listOf(
                KpiCardItem("الحركات", "${transactions.size}", pdfTheme.headerHex),
                KpiCardItem("توريد آجل (له)", fmt(totalSupplyCredit), "#4338CA"),
                KpiCardItem("سداد ومرتجع (عليه)", fmt(totalPaidDebit), "#047857"),
                KpiCardItem("المستحق للمورد", formatSupplierShort(supplier.balance, false), "#B45309")
            ),
            isEn
        )

        val cols = if (isEn) listOf(
            "Balance" to 0.20f,
            "Credit Supply (+)" to 0.15f,
            "Paid/Ret (-)" to 0.15f,
            "Description & Ref" to 0.34f,
            "Date" to 0.16f
        ) else listOf(
            "الرصيد" to 0.20f,
            "توريد آجل (+)" to 0.15f,
            "سداد/مرتجع (-)" to 0.15f,
            "البيان ورقم السند" to 0.34f,
            "التاريخ" to 0.16f
        )
        y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)
        val dateFormat = SimpleDateFormat("yyyy/MM/dd", Locale.US)

        rows.forEachIndexed { idx, (tx, runningBal) ->
            if (y > PAGE_HEIGHT - 105f) {
                drawOfficialFooter(canvas, repProfile, pageNumber, isEn)
                pdfDocument.finishPage(page)
                pageNumber++
                page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = drawOfficialHeader(canvas, repProfile, if (isEn) "Supplier Statement (Cont.)" else "كشف حساب مورد (تابع)", ref, pdfTheme, isEn, currencyOverride = supplier.currency)
                y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)
            }
            val credit = if (tx.type == "purchase" && (tx.paymentMethod == "آجل" || tx.paymentMethod == "Credit")) tx.amount else 0.0
            val debit = if (tx.type == "supplier_payment" || tx.type == "supplier_return") tx.amount else 0.0
            val desc = buildString {
                if (isEn) {
                    when (tx.type) {
                        "purchase" -> append("Purchase Invoice (${tx.paymentMethod}): ${tx.productName ?: "Goods"} ×${tx.quantity}")
                        "supplier_payment" -> append("Supplier Payment (${tx.paymentMethod})")
                        "supplier_return" -> append("Purchase Return: ${tx.productName ?: "Goods"} ×${tx.quantity}")
                    }
                } else {
                    when (tx.type) {
                        "purchase" -> append("فاتورة شراء (${tx.paymentMethod}): ${tx.productName ?: "بضاعة"} ×${tx.quantity}")
                        "supplier_payment" -> append("سند سداد لمورد (${tx.paymentMethod})")
                        "supplier_return" -> append("مرتجع مشتريات: ${tx.productName ?: "بضاعة"} ×${tx.quantity}")
                    }
                }
                if (tx.voucherNumber.isNotBlank()) append(" [${tx.voucherNumber}]")
                if (tx.notes.isNotBlank()) append(" - ${tx.notes}")
            }
            y = drawTableRow(
                canvas, y, idx,
                listOf(
                    formatSupplierShort(runningBal, isEn) to 0.20f,
                    (if (credit > 0) fmt(credit) else "-") to 0.15f,
                    (if (debit > 0) fmt(debit) else "-") to 0.15f,
                    desc to 0.34f,
                    dateFormat.format(Date(tx.date)) to 0.16f
                ),
                isEn
            )
        }

        y = drawTableRow(
            canvas, y, 0,
            listOf(
                formatSupplierShort(supplier.balance, isEn) to 0.20f,
                fmt(totalSupplyCredit) to 0.15f,
                fmt(totalPaidDebit) to 0.15f,
                (if (isEn) "Supplier Statement Grand Total" else "الإجمالي العام لحساب المورد") to 0.34f,
                "Σ" to 0.16f
            ),
            isEn,
            bold = true
        )

        drawOfficialFooter(canvas, repProfile, pageNumber, isEn, withSignatures = true)
        pdfDocument.finishPage(page)
        val file = File(context.cacheDir, "supplier_statement_${supplier.id}.pdf")
        file.outputStream().use { pdfDocument.writeTo(it) }
        pdfDocument.close()
        return file
    }

    // 3. سند قبض / صرف رسمي
    fun generateVoucherPdf(
        context: Context,
        tx: Transaction,
        repProfile: RepProfile,
        pdfTheme: PdfReportTheme = PdfReportTheme.CLASSIC_NAVY
    ): File {
        val isEn = isEnglishReport(context)
        val voucherPageHeight = 620
        val pdfDocument = PdfDocument()
        val page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, voucherPageHeight, 1).create())
        val canvas = page.canvas

        val isReceipt = tx.type == "payment"
        val isSupplierPay = tx.type == "supplier_payment"
        val accentHex = when {
            pdfTheme == PdfReportTheme.MINIMAL_BW -> pdfTheme.headerHex
            isReceipt -> "#047857"
            isSupplierPay -> "#0369A1"
            else -> "#B45309"
        }
        val docTitle = if (isEn) {
            when {
                isReceipt -> "Official Financial Receipt Voucher"
                isSupplierPay -> "Official Supplier Payment Voucher"
                else -> "Official Financial Payment Voucher"
            }
        } else {
            when {
                isReceipt -> "سند قبض مالي رسمي (Receipt Voucher)"
                isSupplierPay -> "سند سداد لمورد رسمي (Supplier Payment)"
                else -> "سند صرف مالي رسمي (Payment Voucher)"
            }
        }
        val voucherNo = tx.voucherNumber.ifBlank { "VCH-${tx.id}" }

        var y = drawOfficialHeader(
            canvas, repProfile, docTitle, voucherNo, pdfTheme, isEn,
            overrideHeaderHex = accentHex,
            currencyOverride = tx.currency,
            pageHeight = voucherPageHeight
        )

        // Highlight Amount Banner Box
        val amtBgPaint = Paint().apply { color = Color.parseColor(pdfTheme.tintHex); isAntiAlias = true }
        val amtBorderPaint = Paint().apply {
            color = Color.parseColor(accentHex)
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
            isAntiAlias = true
        }
        val amtLblPaint = TextPaint().apply {
            color = Color.parseColor("#334155")
            textSize = 9.5f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val amtValPaint = TextPaint().apply {
            color = Color.parseColor(accentHex)
            textSize = 18f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val amtBox = RectF(MARGIN.toFloat(), y, (PAGE_WIDTH - MARGIN).toFloat(), y + 52f)
        canvas.drawRoundRect(amtBox, 8f, 8f, amtBgPaint)
        canvas.drawRoundRect(amtBox, 8f, 8f, amtBorderPaint)
        val amtTitle = if (isEn) "VOUCHER AMOUNT (${tx.paymentMethod.uppercase(Locale.US)})" else "مبلغ السند المعتمد (${tx.paymentMethod})"
        drawDirectionalText(amtTitle, amtLblPaint, MARGIN + 14f, y + 7f, CONTENT_WIDTH - 28, canvas, isEnglish = isEn, Layout.Alignment.ALIGN_CENTER)
        drawDirectionalText("${fmt(tx.amount)} ${tx.currency}", amtValPaint, MARGIN + 14f, y + 22f, CONTENT_WIDTH - 28, canvas, isEnglish = isEn, Layout.Alignment.ALIGN_CENTER)
        y += 62f

        val partyTitle = if (isEn) {
            when {
                isReceipt -> "Received From"
                isSupplierPay -> "Paid To Supplier"
                else -> "Paid To / Expense Account"
            }
        } else {
            when {
                isReceipt -> "استلمنا من السادة"
                isSupplierPay -> "صُرف سداداً للمورد"
                else -> "صُرف إلى السادة / البند"
            }
        }
        val dateStr = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date(tx.date))

        y = drawDualInfoCards(
            canvas, y,
            if (isEn) "VOUCHER METADATA" else "بيانات السند والمرجع",
            if (isEn) listOf(
                "Voucher No: $voucherNo",
                "Date & Time: $dateStr",
                "Payment Method: ${tx.paymentMethod}"
            ) else listOf(
                "رقم السند: $voucherNo",
                "التاريخ والوقت: $dateStr",
                "طريقة السداد: ${tx.paymentMethod}"
            ),
            if (isEn) "COUNTERPARTY & PARTICULARS" else "بيانات الطرف والبيان",
            if (isEn) listOf(
                "$partyTitle: ${tx.partyName}",
                "Notes: ${tx.notes.ifBlank { "Approved financial transaction" }}"
            ) else listOf(
                "$partyTitle: ${tx.partyName}",
                "البيان: ${tx.notes.ifBlank { "دفعة مالية معتمدة" }}"
            ),
            pdfTheme, isEn
        )

        val drAccount = when {
            isReceipt -> if (isEn) "1010 • Cash / Bank (${tx.paymentMethod})" else "1010 • الصندوق أو البنك (${tx.paymentMethod})"
            isSupplierPay -> if (isEn) "2000 • Supplier Payable (${tx.partyName})" else "2000 • ذمم المورد (${tx.partyName})"
            tx.partyId > 0L -> if (isEn) "1000 • Customer Account (${tx.partyName})" else "1000 • حساب العميل (${tx.partyName})"
            else -> if (isEn) "5000 • Operating Expense (${tx.partyName})" else "5000 • مصروفات تشغيلية (${tx.partyName})"
        }
        val crAccount = when {
            isReceipt -> if (isEn) "1000 • Customer Account (${tx.partyName})" else "1000 • حساب العميل (${tx.partyName})"
            else -> if (isEn) "1010 • Cash / Bank (${tx.paymentMethod})" else "1010 • الصندوق أو البنك (${tx.paymentMethod})"
        }
        drawDoubleEntryBox(
            canvas, y,
            if (isEn) "Certified Accounting Double-Entry (Journal Proof)" else "القيد المحاسبي المزدوج للسند",
            listOf(
                Triple(drAccount, fmt(tx.amount), "-"),
                Triple(crAccount, "-", fmt(tx.amount))
            ),
            pdfTheme, isEn
        )

        drawOfficialFooter(canvas, repProfile, 1, isEn, withSignatures = true, pageHeight = voucherPageHeight)
        pdfDocument.finishPage(page)
        val file = File(context.cacheDir, "voucher_${tx.id}.pdf")
        file.outputStream().use { pdfDocument.writeTo(it) }
        pdfDocument.close()
        return file
    }

    // 4. تقرير تصنيف والتزام العملاء
    fun generateCustomerBehaviorPdf(
        context: Context,
        analytics: List<CustomerAnalytics>,
        repProfile: RepProfile,
        pdfTheme: PdfReportTheme = PdfReportTheme.CLASSIC_NAVY
    ): File {
        val isEn = isEnglishReport(context)
        val pdfDocument = PdfDocument()
        var pageNumber = 1
        val ref = docRefCode("COMP")
        var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        var y = drawOfficialHeader(
            canvas, repProfile,
            if (isEn) "Certified Customer Classification & Payment Compliance Report" else "التقرير المعتمد لتصنيف والتزام العملاء بالسداد",
            ref, pdfTheme, isEn
        )
        val avgCompliance = if (analytics.isEmpty()) 100 else analytics.map { it.compliancePercent }.average().toInt()
        val avgStars = if (analytics.isEmpty()) 5.0 else analytics.map { it.ratingStars }.average()
        val delinquentCount = analytics.count { it.overdueCount > 0 || it.customer.isCreditBlocked }
        val totalDebt = analytics.filter { it.customer.balance > 0 }.sumOf { it.customer.balance }

        y = drawKpiStrip(
            canvas, y,
            if (isEn) listOf(
                KpiCardItem("Total Accounts", "${analytics.size}", pdfTheme.headerHex),
                KpiCardItem("Avg Compliance", "$avgCompliance%", "#047857"),
                KpiCardItem("Delinquent", "$delinquentCount", "#B91C1C"),
                KpiCardItem("Receivables", "${fmt(totalDebt)} ${repProfile.defaultCurrency}", "#0A3B8A")
            ) else listOf(
                KpiCardItem("إجمالي العملاء", "${analytics.size}", pdfTheme.headerHex),
                KpiCardItem("متوسط الالتزام", "$avgCompliance% (${String.format(Locale.US, "%.1f", avgStars)}★)", "#047857"),
                KpiCardItem("المتأخرون", "$delinquentCount", "#B91C1C"),
                KpiCardItem("إجمالي الذمم", "${fmt(totalDebt)} ${repProfile.defaultCurrency}", "#0A3B8A")
            ),
            isEn
        )

        val cols = if (isEn) listOf(
            "Balance" to 0.16f,
            "Compliance" to 0.10f,
            "Paid" to 0.14f,
            "Purchases" to 0.14f,
            "Class & Stars" to 0.24f,
            "Customer Name" to 0.22f
        ) else listOf(
            "الرصيد" to 0.16f,
            "الالتزام" to 0.10f,
            "السداد" to 0.14f,
            "المسحوبات" to 0.14f,
            "التصنيف والنجوم" to 0.24f,
            "اسم العميل" to 0.22f
        )
        y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)

        analytics.forEachIndexed { idx, item ->
            if (y > PAGE_HEIGHT - 100f) {
                drawOfficialFooter(canvas, repProfile, pageNumber, isEn)
                pdfDocument.finishPage(page)
                pageNumber++
                page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = drawOfficialHeader(canvas, repProfile, if (isEn) "Customer Compliance (Cont.)" else "تقرير التزام العملاء (تابع)", ref, pdfTheme, isEn)
                y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)
            }
            val starsStr = "★".repeat(item.ratingStars.coerceIn(1, 5)) + "☆".repeat(5 - item.ratingStars.coerceIn(1, 5))
            val classLabel = if (isEn) "${item.behaviorClass.labelEn} $starsStr" else "${item.behaviorClass.labelAr} $starsStr"
            y = drawTableRow(
                canvas, y, idx,
                listOf(
                    formatBalanceShort(item.customer.balance, isEn) to 0.16f,
                    "${item.compliancePercent}%" to 0.10f,
                    fmt(item.totalPaid) to 0.14f,
                    fmt(item.totalPurchased) to 0.14f,
                    classLabel to 0.24f,
                    item.customer.name to 0.22f
                ),
                isEn
            )
        }

        drawOfficialFooter(canvas, repProfile, pageNumber, isEn, withSignatures = true)
        pdfDocument.finishPage(page)
        val file = File(context.cacheDir, "customer_compliance_report.pdf")
        file.outputStream().use { pdfDocument.writeTo(it) }
        pdfDocument.close()
        return file
    }

    // 5. تقرير مسحوبات العميل على مستوى الصنف والسداد
    fun generateCustomerProductDrawingsPdf(
        context: Context,
        customer: Customer,
        drawings: List<CustomerProductDrawing>,
        totalPaid: Double,
        repProfile: RepProfile,
        pdfTheme: PdfReportTheme = PdfReportTheme.CLASSIC_NAVY
    ): File {
        val isEn = isEnglishReport(context)
        val pdfDocument = PdfDocument()
        var pageNumber = 1
        val ref = docRefCode("DRW")
        var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        var y = drawOfficialHeader(
            canvas, repProfile,
            if (isEn) "Customer Item-Level Drawings & Settlement Report" else "تقرير مسحوبات العميل على مستوى الصنف والسداد",
            ref, pdfTheme, isEn, currencyOverride = customer.currency
        )
        val netDrawings = drawings.sumOf { it.netAmount }

        y = drawDualInfoCards(
            canvas, y,
            if (isEn) "REPORT SCOPE" else "ملخص المسحوبات",
            if (isEn) listOf(
                "Distinct Items: ${drawings.size}",
                "Currency: ${customer.currency}"
            ) else listOf(
                "عدد الأصناف المسحوبة: ${drawings.size}",
                "العملة: ${customer.currency}"
            ),
            if (isEn) "CUSTOMER ACCOUNT" else "بيانات العميل",
            if (isEn) listOf(
                "Name: ${customer.name}",
                "Phone: ${customer.phone.ifBlank { "-" }}"
            ) else listOf(
                "العميل: ${customer.name}",
                "الهاتف: ${customer.phone.ifBlank { "-" }}"
            ),
            pdfTheme, isEn
        )

        y = drawKpiStrip(
            canvas, y,
            if (isEn) listOf(
                KpiCardItem("Net Drawings", fmt(netDrawings), pdfTheme.headerHex),
                KpiCardItem("Total Paid", fmt(totalPaid), "#047857"),
                KpiCardItem("Balance Due", formatBalanceStatus(customer.balance, true), "#B91C1C")
            ) else listOf(
                KpiCardItem("صافي المسحوبات", fmt(netDrawings), pdfTheme.headerHex),
                KpiCardItem("إجمالي السداد", fmt(totalPaid), "#047857"),
                KpiCardItem("الرصيد المتبقي", formatBalanceStatus(customer.balance, false), "#B91C1C")
            ),
            isEn
        )

        val cols = if (isEn) listOf(
            "Net Value" to 0.22f,
            "Net Qty" to 0.15f,
            "Returned" to 0.13f,
            "Drawn" to 0.13f,
            "Product Name" to 0.37f
        ) else listOf(
            "صافي القيمة" to 0.22f,
            "الصافي (كمية)" to 0.15f,
            "المرتجع" to 0.13f,
            "المسحوب" to 0.13f,
            "اسم الصنف" to 0.37f
        )
        y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)

        drawings.forEachIndexed { idx, row ->
            if (y > PAGE_HEIGHT - 100f) {
                drawOfficialFooter(canvas, repProfile, pageNumber, isEn)
                pdfDocument.finishPage(page)
                pageNumber++
                page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = drawOfficialHeader(canvas, repProfile, if (isEn) "Customer Drawings (Cont.)" else "مسحوبات العميل حسب الصنف (تابع)", ref, pdfTheme, isEn, currencyOverride = customer.currency)
                y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)
            }
            y = drawTableRow(
                canvas, y, idx,
                listOf(
                    fmt(row.netAmount) to 0.22f,
                    "${row.netQty}" to 0.15f,
                    "${row.returnedQty}" to 0.13f,
                    "${row.soldQty}" to 0.13f,
                    row.productName to 0.37f
                ),
                isEn
            )
        }

        drawOfficialFooter(canvas, repProfile, pageNumber, isEn, withSignatures = true)
        pdfDocument.finishPage(page)
        val file = File(context.cacheDir, "customer_drawings_${customer.id}.pdf")
        file.outputStream().use { pdfDocument.writeTo(it) }
        pdfDocument.close()
        return file
    }

    // 6. تقرير حركة الأصناف التفصيلي
    fun generateProductMovementPdf(
        context: Context,
        movements: List<ProductMovementSummary>,
        repProfile: RepProfile,
        pdfTheme: PdfReportTheme = PdfReportTheme.CLASSIC_NAVY
    ): File {
        val isEn = isEnglishReport(context)
        val pdfDocument = PdfDocument()
        var pageNumber = 1
        val ref = docRefCode("MOV")
        var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        var y = drawOfficialHeader(
            canvas, repProfile,
            if (isEn) "Official Product Stock Movement & COGS Report (IAS 2)" else "تقرير حركة الأصناف وتكلفة البضاعة المباعة (IAS 2)",
            ref, pdfTheme, isEn
        )
        val totalSold = movements.sumOf { it.soldQty }
        val totalSalesVal = movements.sumOf { it.salesAmount }
        val totalCogs = movements.sumOf { it.cogsAmount }
        val totalStockVal = movements.sumOf { it.stockValuation }
        val totalProfit = movements.sumOf { it.netProfit }

        y = drawKpiStrip(
            canvas, y,
            if (isEn) listOf(
                KpiCardItem("Sold Units", "$totalSold", pdfTheme.headerHex),
                KpiCardItem("Net Sales", fmt(totalSalesVal), "#0A3B8A"),
                KpiCardItem("COGS (IAS 2)", fmt(totalCogs), "#4338CA"),
                KpiCardItem("Closing Stock", fmt(totalStockVal), "#047857")
            ) else listOf(
                KpiCardItem("الوحدات المباعة", "$totalSold", pdfTheme.headerHex),
                KpiCardItem("صافي المبيعات", fmt(totalSalesVal), "#0A3B8A"),
                KpiCardItem("التكلفة (COGS)", fmt(totalCogs), "#4338CA"),
                KpiCardItem("قيمة المخزون", fmt(totalStockVal), "#047857")
            ),
            isEn
        )

        val cols = if (isEn) listOf(
            "Stock Val" to 0.16f,
            "Sales / Profit" to 0.18f,
            "Bal" to 0.10f,
            "Ret" to 0.09f,
            "Sold" to 0.09f,
            "In" to 0.09f,
            "Item & Unit" to 0.29f
        ) else listOf(
            "تقييم المخزون" to 0.16f,
            "المبيعات / الربح" to 0.18f,
            "متبقي" to 0.10f,
            "مرتجع" to 0.09f,
            "مباع" to 0.09f,
            "وارد" to 0.09f,
            "الصنف والوحدة" to 0.29f
        )
        y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)

        movements.forEachIndexed { idx, m ->
            if (y > PAGE_HEIGHT - 100f) {
                drawOfficialFooter(canvas, repProfile, pageNumber, isEn)
                pdfDocument.finishPage(page)
                pageNumber++
                page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = drawOfficialHeader(canvas, repProfile, if (isEn) "Product Movement (Cont.)" else "تقرير حركة الأصناف (تابع)", ref, pdfTheme, isEn)
                y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)
            }
            y = drawTableRow(
                canvas, y, idx,
                listOf(
                    fmt(m.stockValuation) to 0.16f,
                    "${fmt(m.salesAmount)}\n(${fmt(m.netProfit)})" to 0.18f,
                    "${m.product.quantityCar}" to 0.10f,
                    "${m.returnedQty}" to 0.09f,
                    "${m.soldQty}" to 0.09f,
                    "${m.purchasedQty}" to 0.09f,
                    "${m.product.name} (${m.product.unit})" to 0.29f
                ),
                isEn
            )
        }

        y = drawTableRow(
            canvas, y, 0,
            listOf(
                fmt(totalStockVal) to 0.16f,
                "${fmt(totalSalesVal)}\n(${fmt(totalProfit)})" to 0.18f,
                "-" to 0.10f,
                "-" to 0.09f,
                "$totalSold" to 0.09f,
                "-" to 0.09f,
                (if (isEn) "Total Movement Summary" else "إجمالي حركة الأصناف") to 0.29f
            ),
            isEn, bold = true
        )

        drawOfficialFooter(canvas, repProfile, pageNumber, isEn, withSignatures = true)
        pdfDocument.finishPage(page)
        val file = File(context.cacheDir, "product_movement_report.pdf")
        file.outputStream().use { pdfDocument.writeTo(it) }
        pdfDocument.close()
        return file
    }

    // 6ب. تقرير الصلاحية التفصيلي حسب دفعات المشتريات (Batch Expiry)
    fun generateBatchExpiryPdf(
        context: Context,
        lots: List<InventoryLot>,
        products: List<Product>,
        repProfile: RepProfile,
        pdfTheme: PdfReportTheme = PdfReportTheme.CLASSIC_NAVY
    ): File {
        val isEn = isEnglishReport(context)
        val pdfDocument = PdfDocument()
        var pageNumber = 1
        val ref = docRefCode("LOT-EXP")
        var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        var y = drawOfficialHeader(
            canvas, repProfile,
            if (isEn) "Purchase Batches & Expiry Validity Audit Report" else "تقرير الصلاحية والانتهاء حسب دفعات المشتريات",
            ref, pdfTheme, isEn
        )

        val now = System.currentTimeMillis()
        val trackedLots = lots.filter { it.remainingQty > 0 && it.expiryDate != null }
            .sortedBy { it.expiryDate }
        val lotProductIds = trackedLots.map { it.productId }.toSet()
        val fallbackProducts = products.filter { it.expiryDate != null && it.id !in lotProductIds }
            .sortedBy { it.expiryDate }

        data class BatchExpiryRow(
            val name: String,
            val batchMeta: String,
            val qtyLabel: String,
            val expiryDate: Long
        )
        val rows = buildList {
            trackedLots.forEach { l ->
                add(
                    BatchExpiryRow(
                        name = l.productName,
                        batchMeta = "${l.batchCode.ifBlank { "#${l.id}" }} • ${l.supplierName.ifBlank { if (isEn) "Opening" else "افتتاحي" }}",
                        qtyLabel = "${l.remainingQty}/${l.initialQty}",
                        expiryDate = l.expiryDate!!
                    )
                )
            }
            fallbackProducts.forEach { p ->
                add(
                    BatchExpiryRow(
                        name = p.name,
                        batchMeta = p.unit,
                        qtyLabel = "${p.quantityCar}",
                        expiryDate = p.expiryDate!!
                    )
                )
            }
        }.sortedBy { it.expiryDate }

        val expiredCount = rows.count { it.expiryDate < now }
        val soonCount = rows.count { it.expiryDate >= now && it.expiryDate <= now + (30L * 86_400_000L) }
        val safeCount = (rows.size - expiredCount - soonCount).coerceAtLeast(0)

        y = drawKpiStrip(
            canvas, y,
            if (isEn) listOf(
                KpiCardItem("Tracked Batches", "${rows.size}", pdfTheme.headerHex),
                KpiCardItem("Expired", "$expiredCount", "#B91C1C"),
                KpiCardItem("Expiring <=30d", "$soonCount", "#B45309"),
                KpiCardItem("Valid Stock", "$safeCount", "#047857")
            ) else listOf(
                KpiCardItem("إجمالي الدفعات", "${rows.size}", pdfTheme.headerHex),
                KpiCardItem("منتهية الصلاحية", "$expiredCount", "#B91C1C"),
                KpiCardItem("تنتهي <=30 يوم", "$soonCount", "#B45309"),
                KpiCardItem("صلاحية سليمة", "$safeCount", "#047857")
            ),
            isEn
        )

        val cols = if (isEn) listOf(
            "Status" to 0.20f,
            "Days Left" to 0.11f,
            "Expiry Date" to 0.16f,
            "Rem Qty" to 0.12f,
            "Batch / Supplier" to 0.19f,
            "Product" to 0.22f
        ) else listOf(
            "الحالة" to 0.20f,
            "الأيام" to 0.11f,
            "الانتهاء" to 0.16f,
            "المتبقي" to 0.12f,
            "الدفعة / المورد" to 0.19f,
            "الصنف" to 0.22f
        )
        y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)
        val dateFormat = SimpleDateFormat("yyyy/MM/dd", Locale.US)

        rows.forEachIndexed { idx, row ->
            if (y > PAGE_HEIGHT - 100f) {
                drawOfficialFooter(canvas, repProfile, pageNumber, isEn)
                pdfDocument.finishPage(page)
                pageNumber++
                page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = drawOfficialHeader(canvas, repProfile, if (isEn) "Batch Expiry Audit (Cont.)" else "تقرير صلاحية الدفعات (تابع)", ref, pdfTheme, isEn)
                y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)
            }
            val daysLeft = ((row.expiryDate - now) / 86_400_000L).toInt()
            val status = if (isEn) {
                when {
                    daysLeft < 0 -> "EXPIRED"
                    daysLeft <= 30 -> "EXPIRING SOON"
                    else -> "VALID"
                }
            } else {
                when {
                    daysLeft < 0 -> "منتهي الصلاحية"
                    daysLeft <= 30 -> "قريب الانتهاء"
                    else -> "سليم"
                }
            }
            y = drawTableRow(
                canvas, y, idx,
                listOf(
                    status to 0.20f,
                    (if (isEn) "$daysLeft d" else "$daysLeft يوم") to 0.11f,
                    dateFormat.format(Date(row.expiryDate)) to 0.16f,
                    row.qtyLabel to 0.12f,
                    row.batchMeta to 0.19f,
                    row.name to 0.22f
                ),
                isEn
            )
        }

        drawOfficialFooter(canvas, repProfile, pageNumber, isEn, withSignatures = true)
        pdfDocument.finishPage(page)
        val file = File(context.cacheDir, "batch_expiry_report.pdf")
        file.outputStream().use { pdfDocument.writeTo(it) }
        pdfDocument.close()
        return file
    }

    // 7. تقرير الصلاحية والانتهاء الرسمي
    fun generateExpiryAlertPdf(
        context: Context,
        products: List<Product>,
        repProfile: RepProfile,
        pdfTheme: PdfReportTheme = PdfReportTheme.CLASSIC_NAVY
    ): File {
        val isEn = isEnglishReport(context)
        val pdfDocument = PdfDocument()
        var pageNumber = 1
        val ref = docRefCode("EXP")
        var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        var y = drawOfficialHeader(
            canvas, repProfile,
            if (isEn) "Inventory Expiry & Validity Control Report" else "تقرير الصلاحية والانتهاء للأصناف المخزنية",
            ref, pdfTheme, isEn
        )
        val now = System.currentTimeMillis()
        val withExpiry = products.filter { it.expiryDate != null }.sortedBy { it.expiryDate }
        val expiredCount = withExpiry.count { (it.expiryDate ?: 0L) < now }
        val soonCount = withExpiry.count {
            val exp = it.expiryDate ?: 0L
            exp >= now && exp <= now + (30L * 86_400_000L)
        }

        y = drawKpiStrip(
            canvas, y,
            if (isEn) listOf(
                KpiCardItem("Tracked Items", "${withExpiry.size}", pdfTheme.headerHex),
                KpiCardItem("Expired", "$expiredCount", "#B91C1C"),
                KpiCardItem("Expiring <=30d", "$soonCount", "#B45309")
            ) else listOf(
                KpiCardItem("الأصناف المراقبة", "${withExpiry.size}", pdfTheme.headerHex),
                KpiCardItem("منتهية الصلاحية", "$expiredCount", "#B91C1C"),
                KpiCardItem("تنتهي <=30 يوم", "$soonCount", "#B45309")
            ),
            isEn
        )

        val cols = if (isEn) listOf(
            "Status" to 0.22f,
            "Days Left" to 0.12f,
            "Expiry Date" to 0.20f,
            "Stock Qty" to 0.14f,
            "Product Name" to 0.32f
        ) else listOf(
            "الحالة" to 0.22f,
            "الأيام" to 0.12f,
            "تاريخ الانتهاء" to 0.20f,
            "الكمية" to 0.14f,
            "اسم الصنف" to 0.32f
        )
        y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)
        val dateFormat = SimpleDateFormat("yyyy/MM/dd", Locale.US)

        withExpiry.forEachIndexed { idx, prod ->
            if (y > PAGE_HEIGHT - 100f) {
                drawOfficialFooter(canvas, repProfile, pageNumber, isEn)
                pdfDocument.finishPage(page)
                pageNumber++
                page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = drawOfficialHeader(canvas, repProfile, if (isEn) "Expiry Report (Cont.)" else "تقرير الصلاحية (تابع)", ref, pdfTheme, isEn)
                y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)
            }
            val exp = prod.expiryDate ?: now
            val daysLeft = ((exp - now) / 86_400_000L).toInt()
            val status = if (isEn) {
                when {
                    daysLeft < 0 -> "EXPIRED"
                    daysLeft <= 30 -> "EXPIRING SOON"
                    else -> "VALID"
                }
            } else {
                when {
                    daysLeft < 0 -> "منتهي الصلاحية"
                    daysLeft <= 30 -> "قريب الانتهاء"
                    else -> "سليم"
                }
            }
            y = drawTableRow(
                canvas, y, idx,
                listOf(
                    status to 0.22f,
                    (if (isEn) "$daysLeft d" else "$daysLeft يوم") to 0.12f,
                    dateFormat.format(Date(exp)) to 0.20f,
                    "${prod.quantityCar} ${prod.unit}" to 0.14f,
                    prod.name to 0.32f
                ),
                isEn
            )
        }

        drawOfficialFooter(canvas, repProfile, pageNumber, isEn, withSignatures = true)
        pdfDocument.finishPage(page)
        val file = File(context.cacheDir, "expiry_report.pdf")
        file.outputStream().use { pdfDocument.writeTo(it) }
        pdfDocument.close()
        return file
    }

    // 8. تقرير الموردين والأرصدة المستحقة
    fun generateSuppliersSummaryPdf(
        context: Context,
        suppliers: List<Supplier>,
        repProfile: RepProfile,
        pdfTheme: PdfReportTheme = PdfReportTheme.CLASSIC_NAVY
    ): File {
        val isEn = isEnglishReport(context)
        val pdfDocument = PdfDocument()
        var pageNumber = 1
        val ref = docRefCode("SUPS")
        var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        var y = drawOfficialHeader(
            canvas, repProfile,
            if (isEn) "Suppliers Ledger & Accounts Payable Summary" else "تقرير الموردين والالتزامات المستحقة للسداد",
            ref, pdfTheme, isEn
        )
        val totalOwed = suppliers.filter { it.balance > 0.005 }.sumOf { it.balance }
        val totalAdvances = suppliers.filter { it.balance < -0.005 }.sumOf { kotlin.math.abs(it.balance) }

        y = drawKpiStrip(
            canvas, y,
            if (isEn) listOf(
                KpiCardItem("Suppliers", "${suppliers.size}", pdfTheme.headerHex),
                KpiCardItem("Total Payables", "${fmt(totalOwed)} ${repProfile.defaultCurrency}", "#B91C1C"),
                KpiCardItem("Advances to Vendors", "${fmt(totalAdvances)} ${repProfile.defaultCurrency}", "#047857")
            ) else listOf(
                KpiCardItem("عدد الموردين", "${suppliers.size}", pdfTheme.headerHex),
                KpiCardItem("المستحق للموردين", "${fmt(totalOwed)} ${repProfile.defaultCurrency}", "#B91C1C"),
                KpiCardItem("دفعات مقدمة لنا", "${fmt(totalAdvances)} ${repProfile.defaultCurrency}", "#047857")
            ),
            isEn
        )

        val cols = if (isEn) listOf(
            "Balance" to 0.24f,
            "Currency" to 0.16f,
            "Phone" to 0.22f,
            "Supplier Name" to 0.38f
        ) else listOf(
            "الرصيد" to 0.24f,
            "العملة" to 0.16f,
            "الهاتف" to 0.22f,
            "اسم المورد" to 0.38f
        )
        y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)

        suppliers.forEachIndexed { idx, sup ->
            if (y > PAGE_HEIGHT - 100f) {
                drawOfficialFooter(canvas, repProfile, pageNumber, isEn)
                pdfDocument.finishPage(page)
                pageNumber++
                page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = drawOfficialHeader(canvas, repProfile, if (isEn) "Suppliers Report (Cont.)" else "تقرير الموردين (تابع)", ref, pdfTheme, isEn)
                y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)
            }
            y = drawTableRow(
                canvas, y, idx,
                listOf(
                    formatSupplierShort(sup.balance, isEn) to 0.24f,
                    sup.currency to 0.16f,
                    sup.phone.ifBlank { "-" } to 0.22f,
                    sup.name to 0.38f
                ),
                isEn
            )
        }

        drawOfficialFooter(canvas, repProfile, pageNumber, isEn, withSignatures = true)
        pdfDocument.finishPage(page)
        val file = File(context.cacheDir, "suppliers_report.pdf")
        file.outputStream().use { pdfDocument.writeTo(it) }
        pdfDocument.close()
        return file
    }

    // 9. تقرير أرصدة العملاء والذمم
    fun generateCustomersSummaryPdf(
        context: Context,
        customers: List<Customer>,
        repProfile: RepProfile,
        filterDescription: String,
        pdfTheme: PdfReportTheme = PdfReportTheme.CLASSIC_NAVY
    ): File {
        val isEn = isEnglishReport(context)
        val pdfDocument = PdfDocument()
        var pageNumber = 1
        val ref = docRefCode("CUST")
        var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        var y = drawOfficialHeader(
            canvas, repProfile,
            if (isEn) "Customers & Accounts Receivable Summary ($filterDescription)" else "تقرير أرصدة العملاء والذمم ($filterDescription)",
            ref, pdfTheme, isEn
        )
        val totalDebts = customers.filter { it.balance > 0 }.sumOf { it.balance }
        val totalCredits = customers.filter { it.balance < 0 }.sumOf { kotlin.math.abs(it.balance) }

        y = drawKpiStrip(
            canvas, y,
            if (isEn) listOf(
                KpiCardItem("Customers", "${customers.size}", pdfTheme.headerHex),
                KpiCardItem("Receivables (Dr)", "${fmt(totalDebts)} ${repProfile.defaultCurrency}", "#B91C1C"),
                KpiCardItem("Advances (Cr)", "${fmt(totalCredits)} ${repProfile.defaultCurrency}", "#047857")
            ) else listOf(
                KpiCardItem("عدد العملاء", "${customers.size}", pdfTheme.headerHex),
                KpiCardItem("ذمم مدينة لك", "${fmt(totalDebts)} ${repProfile.defaultCurrency}", "#B91C1C"),
                KpiCardItem("أرصدة دائنة عليك", "${fmt(totalCredits)} ${repProfile.defaultCurrency}", "#047857")
            ),
            isEn
        )

        val cols = if (isEn) listOf(
            "Balance" to 0.24f,
            "Credit Limit" to 0.14f,
            "Tier" to 0.16f,
            "Phone" to 0.18f,
            "Customer Name" to 0.28f
        ) else listOf(
            "الرصيد" to 0.24f,
            "السقف" to 0.14f,
            "التصنيف" to 0.16f,
            "الهاتف" to 0.18f,
            "اسم العميل" to 0.28f
        )
        y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)

        customers.forEachIndexed { idx, customer ->
            if (y > PAGE_HEIGHT - 100f) {
                drawOfficialFooter(canvas, repProfile, pageNumber, isEn)
                pdfDocument.finishPage(page)
                pageNumber++
                page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = drawOfficialHeader(canvas, repProfile, if (isEn) "Customers Summary (Cont.)" else "تقرير أرصدة العملاء (تابع)", ref, pdfTheme, isEn)
                y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)
            }
            y = drawTableRow(
                canvas, y, idx,
                listOf(
                    formatBalanceShort(customer.balance, isEn) to 0.24f,
                    (if (customer.creditLimit > 0) fmt(customer.creditLimit) else "-") to 0.14f,
                    customer.tier to 0.16f,
                    customer.phone.ifBlank { "-" } to 0.18f,
                    customer.name to 0.28f
                ),
                isEn
            )
        }

        drawOfficialFooter(canvas, repProfile, pageNumber, isEn, withSignatures = true)
        pdfDocument.finishPage(page)
        val file = File(context.cacheDir, "customers_report.pdf")
        file.outputStream().use { pdfDocument.writeTo(it) }
        pdfDocument.close()
        return file
    }

    // 10. التقرير المالي الرسمي
    fun generateFinancialReportPdf(
        context: Context,
        reportTitle: String,
        summaryLines: List<String>,
        transactions: List<Transaction>,
        repProfile: RepProfile,
        pdfTheme: PdfReportTheme = PdfReportTheme.CLASSIC_NAVY
    ): File {
        val isEn = isEnglishReport(context)
        val pdfDocument = PdfDocument()
        var pageNumber = 1
        val ref = docRefCode("FIN")
        var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        var y = drawOfficialHeader(
            canvas, repProfile,
            if (isEn) "Certified Income & Financial Statement ($reportTitle)" else "$reportTitle - تقرير مالي معتمد محاسبياً",
            ref, pdfTheme, isEn
        )

        val salesSum = transactions.filter { it.type == "sale" }.sumOf { it.amount }
        val receiptsSum = transactions.filter { it.type == "payment" }.sumOf { it.amount }
        val expensesSum = transactions.filter { it.type == "disbursement" }.sumOf { it.amount }

        y = drawKpiStrip(
            canvas, y,
            if (isEn) listOf(
                KpiCardItem("Operations", "${transactions.size}", pdfTheme.headerHex),
                KpiCardItem("Sales", fmt(salesSum), "#0A3B8A"),
                KpiCardItem("Collections", fmt(receiptsSum), "#047857"),
                KpiCardItem("Disbursements", fmt(expensesSum), "#B91C1C")
            ) else listOf(
                KpiCardItem("عدد الحركات", "${transactions.size}", pdfTheme.headerHex),
                KpiCardItem("المبيعات", fmt(salesSum), "#0A3B8A"),
                KpiCardItem("التحصيل (القبض)", fmt(receiptsSum), "#047857"),
                KpiCardItem("الصرف والمصاريف", fmt(expensesSum), "#B91C1C")
            ),
            isEn
        )

        if (summaryLines.isNotEmpty()) {
            y = drawSummaryBox(canvas, y, summaryLines, pdfTheme, isEn)
        }

        val cols = if (isEn) listOf(
            "Amount" to 0.18f,
            "Currency" to 0.14f,
            "Type, Party & Ref" to 0.50f,
            "Date" to 0.18f
        ) else listOf(
            "المبلغ" to 0.18f,
            "العملة" to 0.14f,
            "النوع والطرف والمرجع" to 0.50f,
            "التاريخ" to 0.18f
        )
        y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)
        val dateFormat = SimpleDateFormat("yyyy/MM/dd", Locale.US)

        transactions.forEachIndexed { idx, tx ->
            if (y > PAGE_HEIGHT - 100f) {
                drawOfficialFooter(canvas, repProfile, pageNumber, isEn)
                pdfDocument.finishPage(page)
                pageNumber++
                page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = drawOfficialHeader(canvas, repProfile, if (isEn) "Financial Report (Cont.)" else "$reportTitle (تابع)", ref, pdfTheme, isEn)
                y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)
            }
            val typeLabel = txTypeLabel(tx, isEn)
            val line = buildString {
                append("$typeLabel • ${tx.partyName}")
                tx.productName?.let { append(" - $it") }
                if (tx.voucherNumber.isNotBlank()) append(" [${tx.voucherNumber}]")
            }
            y = drawTableRow(
                canvas, y, idx,
                listOf(
                    fmt(tx.amount) to 0.18f,
                    tx.currency to 0.14f,
                    line to 0.50f,
                    dateFormat.format(Date(tx.date)) to 0.18f
                ),
                isEn
            )
        }

        drawOfficialFooter(canvas, repProfile, pageNumber, isEn, withSignatures = true)
        pdfDocument.finishPage(page)
        val file = File(context.cacheDir, "financial_report.pdf")
        file.outputStream().use { pdfDocument.writeTo(it) }
        pdfDocument.close()
        return file
    }

    // 11. جرد الأسعار والمخزون الرسمي
    fun generateProductsReportPdf(
        context: Context,
        products: List<Product>,
        repProfile: RepProfile,
        pdfTheme: PdfReportTheme = PdfReportTheme.CLASSIC_NAVY
    ): File {
        val isEn = isEnglishReport(context)
        val pdfDocument = PdfDocument()
        var pageNumber = 1
        val ref = docRefCode("INV")
        var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        var y = drawOfficialHeader(
            canvas, repProfile,
            if (isEn) "Official Inventory Valuation & Price List Report" else "تقرير جرد المخزون والتقييم المالي الرسمي",
            ref, pdfTheme, isEn
        )
        val totalCost = products.sumOf { it.costPrice * it.quantityCar }
        val totalRetail = products.sumOf { it.priceRetail * it.quantityCar }
        val expectedMargin = (totalRetail - totalCost).coerceAtLeast(0.0)

        y = drawKpiStrip(
            canvas, y,
            if (isEn) listOf(
                KpiCardItem("Total SKUs", "${products.size}", pdfTheme.headerHex),
                KpiCardItem("Cost Value (IAS 2)", fmt(totalCost), "#4338CA"),
                KpiCardItem("Retail Value", fmt(totalRetail), "#0A3B8A"),
                KpiCardItem("Expected Margin", fmt(expectedMargin), "#047857")
            ) else listOf(
                KpiCardItem("عدد الأصناف", "${products.size}", pdfTheme.headerHex),
                KpiCardItem("التقييم بالتكلفة", fmt(totalCost), "#4338CA"),
                KpiCardItem("القيمة بالتجزئة", fmt(totalRetail), "#0A3B8A"),
                KpiCardItem("الهامش المتوقع", fmt(expectedMargin), "#047857")
            ),
            isEn
        )

        val cols = if (isEn) listOf(
            "Expiry" to 0.18f,
            "Wholesale" to 0.14f,
            "Retail" to 0.14f,
            "Cost" to 0.14f,
            "Qty" to 0.12f,
            "Item & Unit" to 0.28f
        ) else listOf(
            "الصلاحية" to 0.18f,
            "الجملة" to 0.14f,
            "التجزئة" to 0.14f,
            "التكلفة" to 0.14f,
            "الكمية" to 0.12f,
            "الصنف والوحدة" to 0.28f
        )
        y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)
        val dateFormat = SimpleDateFormat("yy/MM/dd", Locale.US)

        products.forEachIndexed { idx, prod ->
            if (y > PAGE_HEIGHT - 100f) {
                drawOfficialFooter(canvas, repProfile, pageNumber, isEn)
                pdfDocument.finishPage(page)
                pageNumber++
                page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = drawOfficialHeader(canvas, repProfile, if (isEn) "Inventory Valuation (Cont.)" else "جرد المخزون (تابع)", ref, pdfTheme, isEn)
                y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)
            }
            y = drawTableRow(
                canvas, y, idx,
                listOf(
                    (prod.expiryDate?.let { dateFormat.format(Date(it)) } ?: "-") to 0.18f,
                    fmt(prod.priceWholesale) to 0.14f,
                    fmt(prod.priceRetail) to 0.14f,
                    fmt(prod.costPrice) to 0.14f,
                    "${prod.quantityCar}" to 0.12f,
                    "${prod.name} (${prod.unit})" to 0.28f
                ),
                isEn
            )
        }

        drawOfficialFooter(canvas, repProfile, pageNumber, isEn, withSignatures = true)
        pdfDocument.finishPage(page)
        val file = File(context.cacheDir, "products_report.pdf")
        file.outputStream().use { pdfDocument.writeTo(it) }
        pdfDocument.close()
        return file
    }

    // 12. دفتر اليومية العام
    fun generateLedgerReportPdf(
        context: Context,
        reportTitle: String,
        rows: List<Pair<Transaction, Double>>,
        repProfile: RepProfile,
        pdfTheme: PdfReportTheme = PdfReportTheme.CLASSIC_NAVY
    ): File {
        val isEn = isEnglishReport(context)
        val pdfDocument = PdfDocument()
        var pageNumber = 1
        val ref = docRefCode("JRN")
        var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        var y = drawOfficialHeader(
            canvas, repProfile,
            if (isEn) "General Accounting Journal ($reportTitle)" else "$reportTitle - دفتر القيود المحاسبية",
            ref, pdfTheme, isEn
        )
        val totalMoves = rows.sumOf { it.first.amount }

        y = drawKpiStrip(
            canvas, y,
            if (isEn) listOf(
                KpiCardItem("Entries Count", "${rows.size}", pdfTheme.headerHex),
                KpiCardItem("Total Volume", "${fmt(totalMoves)} ${repProfile.defaultCurrency}", "#0A3B8A")
            ) else listOf(
                KpiCardItem("عدد القيود", "${rows.size}", pdfTheme.headerHex),
                KpiCardItem("إجمالي قيمة الحركات", "${fmt(totalMoves)} ${repProfile.defaultCurrency}", "#0A3B8A")
            ),
            isEn
        )

        val cols = if (isEn) listOf(
            "Balance" to 0.18f,
            "Amount" to 0.16f,
            "Description & Party" to 0.48f,
            "Date" to 0.18f
        ) else listOf(
            "الرصيد" to 0.18f,
            "المبلغ" to 0.16f,
            "البيان والطرف" to 0.48f,
            "التاريخ" to 0.18f
        )
        y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)
        val dateFormat = SimpleDateFormat("yyyy/MM/dd", Locale.US)

        rows.forEachIndexed { idx, (tx, bal) ->
            if (y > PAGE_HEIGHT - 100f) {
                drawOfficialFooter(canvas, repProfile, pageNumber, isEn)
                pdfDocument.finishPage(page)
                pageNumber++
                page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = drawOfficialHeader(canvas, repProfile, if (isEn) "General Ledger (Cont.)" else "$reportTitle (تابع)", ref, pdfTheme, isEn)
                y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)
            }
            val desc = buildString {
                append("${txTypeLabel(tx, isEn)} • ${tx.partyName}")
                tx.productName?.let { append(" - $it") }
                if (tx.voucherNumber.isNotBlank()) append(" [${tx.voucherNumber}]")
            }
            y = drawTableRow(
                canvas, y, idx,
                listOf(
                    fmt(bal) to 0.18f,
                    fmt(tx.amount) to 0.16f,
                    desc to 0.48f,
                    dateFormat.format(Date(tx.date)) to 0.18f
                ),
                isEn
            )
        }

        drawOfficialFooter(canvas, repProfile, pageNumber, isEn, withSignatures = true)
        pdfDocument.finishPage(page)
        val file = File(context.cacheDir, "ledger_report.pdf")
        file.outputStream().use { pdfDocument.writeTo(it) }
        pdfDocument.close()
        return file
    }

    // 13. ميزان المراجعة المحاسبي المعتمد (CPA General Trial Balance)
    fun generateTrialBalancePdf(
        context: Context,
        summary: TrialBalanceSummary,
        valuationMethod: InventoryValuationMethod,
        repProfile: RepProfile,
        pdfTheme: PdfReportTheme = PdfReportTheme.CLASSIC_NAVY
    ): File {
        val isEn = isEnglishReport(context)
        val pdfDocument = PdfDocument()
        var pageNumber = 1
        val ref = docRefCode("CPA-TB")
        var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        var y = drawOfficialHeader(
            canvas, repProfile,
            if (isEn) "Certified CPA General Trial Balance (IFRS / IAS 2)" else "ميزان المراجعة العام المعتمد محاسبياً (CPA / IAS 2)",
            ref, pdfTheme, isEn
        )

        val balanced = kotlin.math.abs(summary.totalDebit - summary.totalCredit) < 0.05
        val statusTxt = if (isEn) {
            if (balanced) "BALANCED (Dr = Cr)" else "UNBALANCED"
        } else {
            if (balanced) "متوازن (المدين = الدائن)" else "غير متوازن"
        }

        y = drawDualInfoCards(
            canvas, y,
            if (isEn) "ACCOUNTING BASIS" else "الأساس والمعيار المحاسبي",
            if (isEn) listOf(
                "Reporting Standard: IFRS / CPA Double-Entry",
                "Inventory Basis (IAS 2): ${valuationMethod.labelEn}"
            ) else listOf(
                "المعيار: IFRS / القيد المزدوج المعتمد",
                "تقييم المخزون (IAS 2): ${valuationMethod.labelAr}"
            ),
            if (isEn) "AUDIT VERIFICATION" else "حالة المطابقة والتوازن",
            if (isEn) listOf(
                "Trial Balance Status: $statusTxt",
                "Accounts Count: ${summary.rows.size}"
            ) else listOf(
                "حالة الميزان: $statusTxt",
                "عدد الحسابات المدرجة: ${summary.rows.size}"
            ),
            pdfTheme, isEn
        )

        y = drawKpiStrip(
            canvas, y,
            if (isEn) listOf(
                KpiCardItem("Closing Stock", fmt(summary.inventoryValuation), "#4338CA"),
                KpiCardItem("Net Income", fmt(summary.netIncome), "#047857"),
                KpiCardItem("Total Debits", fmt(summary.totalDebit), "#0A3B8A"),
                KpiCardItem("Total Credits", fmt(summary.totalCredit), "#B91C1C")
            ) else listOf(
                KpiCardItem("المخزون الختامي", fmt(summary.inventoryValuation), "#4338CA"),
                KpiCardItem("صافي الربح", fmt(summary.netIncome), "#047857"),
                KpiCardItem("إجمالي المدين", fmt(summary.totalDebit), "#0A3B8A"),
                KpiCardItem("إجمالي الدائن", fmt(summary.totalCredit), "#B91C1C")
            ),
            isEn
        )

        val cols = if (isEn) listOf(
            "Credit (-)" to 0.22f,
            "Debit (+)" to 0.22f,
            "Account Title" to 0.42f,
            "Code" to 0.14f
        ) else listOf(
            "دائن (Credit)" to 0.22f,
            "مدين (Debit)" to 0.22f,
            "اسم الحساب المحاسبي" to 0.42f,
            "الرمز" to 0.14f
        )
        y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)

        summary.rows.forEachIndexed { idx, r ->
            if (y > PAGE_HEIGHT - 105f) {
                drawOfficialFooter(canvas, repProfile, pageNumber, isEn)
                pdfDocument.finishPage(page)
                pageNumber++
                page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = drawOfficialHeader(canvas, repProfile, if (isEn) "Trial Balance (Cont.)" else "ميزان المراجعة (تابع)", ref, pdfTheme, isEn)
                y = drawTableHeaderRow(canvas, y, cols, pdfTheme, isEn)
            }
            y = drawTableRow(
                canvas, y, idx,
                listOf(
                    (if (r.credit > 0.005) fmt(r.credit) else "-") to 0.22f,
                    (if (r.debit > 0.005) fmt(r.debit) else "-") to 0.22f,
                    (if (isEn) r.accountNameEn else r.accountNameAr) to 0.42f,
                    r.accountCode to 0.14f
                ),
                isEn
            )
        }

        y = drawTableRow(
            canvas, y, 0,
            listOf(
                fmt(summary.totalCredit) to 0.22f,
                fmt(summary.totalDebit) to 0.22f,
                (if (isEn) "Grand Total (Must Balance)" else "الإجمالي العام لميزان المراجعة") to 0.42f,
                "TOTAL" to 0.14f
            ),
            isEn,
            bold = true
        )

        drawOfficialFooter(canvas, repProfile, pageNumber, isEn, withSignatures = true)
        pdfDocument.finishPage(page)
        val file = File(context.cacheDir, "cpa_trial_balance.pdf")
        file.outputStream().use { pdfDocument.writeTo(it) }
        pdfDocument.close()
        return file
    }

    private fun txTypeLabel(tx: Transaction, isEn: Boolean): String = if (isEn) {
        when (tx.type) {
            "sale" -> "Sale (${tx.paymentMethod})"
            "payment" -> "Receipt Voucher"
            "disbursement" -> "Payment Voucher"
            "return" -> "Sales Return"
            "purchase" -> "Purchase (${tx.paymentMethod})"
            "supplier_payment" -> "Supplier Payment"
            "supplier_return" -> "Purchase Return"
            else -> tx.type
        }
    } else {
        when (tx.type) {
            "sale" -> "بيع (${tx.paymentMethod})"
            "payment" -> "سند قبض"
            "disbursement" -> "سند صرف"
            "return" -> "مرتجع مبيعات"
            "purchase" -> "شراء من مورد (${tx.paymentMethod})"
            "supplier_payment" -> "سداد لمورد"
            "supplier_return" -> "مرتجع لمورد"
            else -> tx.type
        }
    }

    private fun formatBalanceStatus(balance: Double, isEn: Boolean): String = if (isEn) {
        when {
            balance > 0.005 -> "${fmt(balance)} Dr (Owed)"
            balance < -0.005 -> "${fmt(kotlin.math.abs(balance))} Cr (Advance)"
            else -> "0.00 Settled"
        }
    } else {
        when {
            balance > 0.005 -> "${fmt(balance)} مدين (عليه)"
            balance < -0.005 -> "${fmt(kotlin.math.abs(balance))} دائن (له)"
            else -> "0.00 متزن"
        }
    }

    private fun formatBalanceShort(balance: Double, isEn: Boolean): String = if (isEn) {
        when {
            balance > 0.005 -> "${fmt(balance)} Dr"
            balance < -0.005 -> "${fmt(kotlin.math.abs(balance))} Cr"
            else -> "0.00"
        }
    } else {
        when {
            balance > 0.005 -> "${fmt(balance)} مدين"
            balance < -0.005 -> "${fmt(kotlin.math.abs(balance))} دائن"
            else -> "0.00 متزن"
        }
    }

    private fun formatSupplierBalance(balance: Double, isEn: Boolean): String = if (isEn) {
        when {
            balance > 0.005 -> "${fmt(balance)} Payable (Cr)"
            balance < -0.005 -> "${fmt(kotlin.math.abs(balance))} Advance (Dr)"
            else -> "0.00 Settled"
        }
    } else {
        when {
            balance > 0.005 -> "${fmt(balance)} مستحق له (دائن)"
            balance < -0.005 -> "${fmt(kotlin.math.abs(balance))} دفعة لنا (مدين)"
            else -> "0.00 متزن"
        }
    }

    private fun formatSupplierShort(balance: Double, isEn: Boolean): String = if (isEn) {
        when {
            balance > 0.005 -> "${fmt(balance)} Cr"
            balance < -0.005 -> "${fmt(kotlin.math.abs(balance))} Dr"
            else -> "0.00"
        }
    } else {
        when {
            balance > 0.005 -> "${fmt(balance)} له"
            balance < -0.005 -> "${fmt(kotlin.math.abs(balance))} لنا"
            else -> "0.00 متزن"
        }
    }

    private fun fmt(value: Double): String = String.format(Locale.US, "%.2f", value)
}
