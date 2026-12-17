package com.example.export

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.R
import java.io.FileOutputStream

data class ReceiptExportData(
    val receiptNumber: String,
    val memberName: String,
    val groupName: String,
    val ticketNumber: String,
    val amountFormatted: String,
    val method: String,
    val etDateTime: String,
    val remainingDebtFormatted: String
)

object ReportExporter {

    fun exportExcelCsv(
        context: Context,
        uri: Uri,
        title: String,
        headers: List<String>,
        rows: List<List<String>>
    ): Boolean {
        return try {
            val sb = StringBuilder()
            // UTF-8 BOM so Microsoft Excel properly renders Tigrinya/Amharic Ethiopic script
            sb.append('\uFEFF')
            sb.append(escapeCsv(title)).append('\n')
            sb.append(headers.joinToString(",") { escapeCsv(it) }).append('\n')
            rows.forEach { row ->
                sb.append(row.joinToString(",") { escapeCsv(it) }).append('\n')
            }
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(sb.toString().toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return false
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun escapeCsv(value: String): String {
        val clean = value.replace("\"", "\"\"")
        return "\"$clean\""
    }

    fun buildReportPdfDocument(
        context: Context,
        title: String,
        subtitle: String,
        headers: List<String>,
        rows: List<List<String>>
    ): PdfDocument {
        val doc = PdfDocument()
        val pageWidth = 595 // A4 points
        val pageHeight = 842
        val margin = 32f

        val headerBgPaint = Paint().apply { color = Color.parseColor("#09422F") }
        val goldPaint = Paint().apply { color = Color.parseColor("#D4AF37") }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FAF6EC")
            textSize = 11f
        }
        val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#09422F")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#14241D")
            textSize = 10f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#D8D0BE")
            strokeWidth = 1f
        }
        val rowAltPaint = Paint().apply { color = Color.parseColor("#FAF6EC") }

        val logoBitmap = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_gojey_official_logo)
        }.getOrNull()

        var pageNumber = 1
        var rowIndex = 0
        val usableWidth = pageWidth - margin * 2
        val colCount = headers.size.coerceAtLeast(1)
        val colWidth = usableWidth / colCount

        while (rowIndex < rows.size || pageNumber == 1) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            val page = doc.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            // Top header bar
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 82f, headerBgPaint)
            canvas.drawRect(0f, 82f, pageWidth.toFloat(), 85f, goldPaint)
            if (logoBitmap != null) {
                canvas.drawBitmap(logoBitmap, null, Rect(24, 15, 76, 67), null)
            }
            canvas.drawText("ጎጀይ ዕቁብ • $title", 90f, 38f, titlePaint)
            canvas.drawText(subtitle, 90f, 60f, subtitlePaint)

            var y = 112f
            // Table header
            headers.forEachIndexed { idx, h ->
                val x = margin + idx * colWidth
                canvas.drawText(h.take(18), x, y, tableHeaderPaint)
            }
            y += 8f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 18f

            if (rows.isEmpty()) {
                canvas.drawText("-", margin, y, cellPaint)
                doc.finishPage(page)
                break
            }

            while (rowIndex < rows.size && y < pageHeight - 48f) {
                if (rowIndex % 2 == 1) {
                    canvas.drawRect(margin - 4f, y - 13f, pageWidth - margin + 4f, y + 6f, rowAltPaint)
                }
                val row = rows[rowIndex]
                row.forEachIndexed { idx, value ->
                    val x = margin + idx * colWidth
                    canvas.drawText(value.take(20), x, y, cellPaint)
                }
                y += 22f
                rowIndex++
            }

            doc.finishPage(page)
            if (rowIndex >= rows.size) break
            pageNumber++
        }
        return doc
    }

    fun buildReceiptPdfDocument(
        context: Context,
        receipt: ReceiptExportData
    ): PdfDocument {
        val doc = PdfDocument()
        val pageWidth = 420
        val pageHeight = 600
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val creamBg = Paint().apply { color = Color.parseColor("#FAF6EC") }
        val greenHeader = Paint().apply { color = Color.parseColor("#09422F") }
        val goldAccent = Paint().apply { color = Color.parseColor("#D4AF37") }
        val headerText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#52665D")
            textSize = 12f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#14241D")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val amountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#09422F")
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), creamBg)
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 96f, greenHeader)
        canvas.drawRect(0f, 96f, pageWidth.toFloat(), 100f, goldAccent)

        val logo = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_gojey_official_logo)
        }.getOrNull()
        if (logo != null) {
            canvas.drawBitmap(logo, null, Rect(24, 20, 80, 76), null)
        }
        canvas.drawText("ጎጀይ ዕቁብ • Gojey Equb", 94f, 48f, headerText)
        canvas.drawText("Receipt: ${receipt.receiptNumber}", 94f, 72f, Paint(headerText).apply { textSize = 12f })

        val lines = listOf(
            "Member / ኣባል" to receipt.memberName,
            "Group / ጉሩፕ" to receipt.groupName,
            "Ticket / ቲኬት" to receipt.ticketNumber,
            "Method / መንገዲ" to receipt.method,
            "Date & Time / ዕለት" to receipt.etDateTime,
            "Remaining Debt / ዝተረፈ" to receipt.remainingDebtFormatted
        )
        var y = 140f
        canvas.drawText(receipt.amountFormatted, 28f, y, amountPaint)
        y += 34f
        lines.forEach { (k, v) ->
            canvas.drawText(k, 28f, y, labelPaint)
            canvas.drawText(v, 28f, y + 18f, valuePaint)
            y += 50f
        }
        doc.finishPage(page)
        return doc
    }

    fun exportPdfToUri(uri: Uri, context: Context, pdfDocument: PdfDocument): Boolean {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                pdfDocument.writeTo(out)
                out.flush()
            } ?: return false
            true
        } catch (_: Exception) {
            false
        } finally {
            pdfDocument.close()
        }
    }

    fun printPdfDocument(context: Context, jobName: String, buildPdf: () -> PdfDocument) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        printManager.print(
            jobName,
            object : PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes?,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback?,
                    extras: Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback?.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder("$jobName.pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .build()
                    callback?.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor?,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback?
                ) {
                    val pdf = buildPdf()
                    try {
                        destination?.fileDescriptor?.let { fd ->
                            FileOutputStream(fd).use { out -> pdf.writeTo(out) }
                        }
                        callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback?.onWriteFailed(e.message)
                    } finally {
                        pdf.close()
                    }
                }
            },
            null
        )
    }
}
