package com.vermaakv.privacyguardian.report

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.vermaakv.privacyguardian.data.PermissionCatalog
import com.vermaakv.privacyguardian.data.RiskEngine
import com.vermaakv.privacyguardian.data.RiskLevel
import com.vermaakv.privacyguardian.data.Tx
import com.vermaakv.privacyguardian.ui.AppView
import java.io.File
import java.io.FileOutputStream
import java.text.DateFormat
import java.util.Date

/**
 * Makes the PDF report and the WhatsApp picture with Android's own drawing tools (no outside library).
 * Files go to cache/shared/ and are replaced each time, so old reports do not pile up.
 */
class ReportMaker(private val context: Context, private val hindi: Boolean) {
    private fun s(tx: Tx) = tx.get(hindi)
    private fun s(en: String, hi: String) = if (hindi) hi else en

    private fun outFile(name: String): File = File(context.cacheDir, "shared").apply { mkdirs() }.let { File(it, name) }

    /** A4 PDF: phone summary first, then a section for every app that can reach personal data. */
    fun pdf(apps: List<AppView>): File {
        val doc = PdfDocument()
        val writer = PdfWriter(doc)
        val date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date())
        val phone = RiskEngine.phoneScore(apps.map { it.score })
        writer.title(s("Privacy Guardian report", "प्राइवेसी गार्जियन रिपोर्ट"))
        writer.line(date, muted = true)
        writer.gap()
        writer.line(s("Exposure score",
            "एक्सपोज़र स्कोर") + ": $phone / 100  (" + s(RiskEngine.level(phone).title) + ")", bold = true)
        writer.line(s("Apps checked", "जाँचे गए ऐप") + ": ${apps.size}")
        writer.line(s("High risk", "ज़्यादा जोखिम") + ": ${apps.count { it.level == RiskLevel.HIGH }}")
        writer.line(s("Medium risk", "मध्यम जोखिम") + ": ${apps.count { it.level == RiskLevel.MEDIUM }}")
        writer.line(s("Tracking kits found", "ट्रैकिंग किट मिलीं") + ": ${apps.sumOf { it.trackers?.size ?: 0 }}")
        writer.gap()
        writer.wrap(s(NOTE))
        apps.filter { it.score > 0 }.forEach { app -> appSection(writer, app) }
        writer.finish()
        val file = outFile("PrivacyGuardian-report.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    private fun appSection(w: PdfWriter, app: AppView) {
        w.gap()
        w.heading("${app.record.label}  —  ${app.score}/100  " + s(app.level.title), app.level)
        w.line(s("Installed from", "कहाँ से इंस्टॉल") + ": " + s(app.record.installSource.title), muted = true)
        app.findings.forEach { w.wrap("! " + s(it.title) + ": " + s(it.detail)) }
        val allowed = app.record.permissions.filter { it.granted }.mapNotNull { PermissionCatalog.find(it.name) }
        if (allowed.isNotEmpty()) {
            w.wrap(s("Allowed", "अनुमति है") + ": " + allowed.map { s(it.group.title) }.distinct().joinToString(", "))
        }
        app.trackers?.takeIf { it.isNotEmpty() }?.let {
            w.wrap(s("Tracking kits", "ट्रैकिंग किट") + ": " + it.size)
        }
    }

    /** 1080 x 1350 picture (WhatsApp friendly) with the score and the three most exposed apps. */
    fun card(apps: List<AppView>): File {
        val bmp = Bitmap.createBitmap(CARD_W, CARD_H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(NAVY)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        p.textSize = 64f
        p.typeface = Typeface.DEFAULT_BOLD
        c.drawText(s("My phone privacy check", "मेरे फ़ोन की प्राइवेसी जाँच"), MARGIN, 150f, p)
        val phone = RiskEngine.phoneScore(apps.map { it.score })
        val ring = RectF(MARGIN, 230f, MARGIN + 300f, 530f)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 34f
        p.color = Color.argb(60, 255, 255, 255)
        c.drawArc(ring, 0f, 360f, false, p)
        p.color = levelColor(RiskEngine.level(phone))
        c.drawArc(ring, -90f, 360f * phone / RiskEngine.MAX_SCORE, false, p)
        p.style = Paint.Style.FILL
        p.color = Color.WHITE
        p.textSize = 110f
        c.drawText("$phone", MARGIN + 80f, 420f, p)
        p.textSize = 46f
        c.drawText(s("Exposure score", "एक्सपोज़र स्कोर"), MARGIN + 360f, 340f, p)
        p.typeface = Typeface.DEFAULT
        c.drawText(s(RiskEngine.level(phone).title), MARGIN + 360f, 410f, p)
        var y = 650f
        p.textSize = 44f
        apps.sortedByDescending { it.score }.take(TOP_APPS).forEach { app ->
            p.color = levelColor(app.level)
            c.drawText("${app.score}", MARGIN, y, p)
            p.color = Color.WHITE
            c.drawText(app.record.label.take(MAX_LABEL), MARGIN + 130f, y, p)
            y += 80f
        }
        p.textSize = 36f
        p.color = TEAL
        c.drawText(s("Check yours: Privacy Guardian", "अपना भी जाँचें: प्राइवेसी गार्जियन"), MARGIN, 1180f, p)
        c.drawText(s("Cyber fraud? Call 1930", "साइबर धोखाधड़ी? 1930 पर कॉल करें"), MARGIN, 1250f, p)
        val file = outFile("PrivacyGuardian-check.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
        bmp.recycle()
        return file
    }

    private fun levelColor(level: RiskLevel): Int = when (level) {
        RiskLevel.HIGH -> Color.rgb(0xF0, 0x44, 0x38)
        RiskLevel.MEDIUM -> Color.rgb(0xF5, 0xB7, 0x00)
        RiskLevel.LOW -> Color.rgb(0x32, 0xD5, 0x83)
    }

    private companion object {
        const val CARD_W = 1080
        const val CARD_H = 1350
        const val MARGIN = 80f
        const val TOP_APPS = 5
        const val MAX_LABEL = 28
        const val PNG_QUALITY = 100
        val NAVY = Color.rgb(0x07, 0x1B, 0x31)
        val TEAL = Color.rgb(0x48, 0xE0, 0xD0)
        val NOTE = Tx(
            "\"Can\" means an app is allowed to; it does not prove the app used it or sent your data. " +
                "Made on this phone by Privacy Guardian; nothing was sent anywhere.",
            "\"सकता है\" का मतलब है ऐप को अनुमति है; इससे यह साबित नहीं होता कि ऐप ने इसे इस्तेमाल किया या आपका " +
                "डेटा भेजा। " +
                "यह रिपोर्ट प्राइवेसी गार्जियन ने इसी फ़ोन पर बनाई; कुछ भी कहीं नहीं भेजा गया।",
        )
    }
}

/** Writes text lines onto A4 pages and starts a new page when one is full. */
private class PdfWriter(private val doc: PdfDocument) {
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = BODY }
    private var pageNo = 0
    private var page: PdfDocument.Page = newPage()
    private var y = TOP

    private fun newPage(): PdfDocument.Page {
        pageNo++
        return doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo).create())
    }

    private fun room(height: Float) {
        if (y + height > PAGE_H - BOTTOM) {
            doc.finishPage(page)
            page = newPage()
            y = TOP
        }
    }

    fun title(s: String) = draw(s, TITLE, bold = true, color = Color.rgb(0x07, 0x1B, 0x31))
    fun heading(s: String, level: RiskLevel) = draw(
        s, HEAD, bold = true,
        color = when (level) {
            RiskLevel.HIGH -> Color.rgb(0xB4, 0x23, 0x18)
            RiskLevel.MEDIUM -> Color.rgb(0x8A, 0x5A, 0x00)
            RiskLevel.LOW -> Color.rgb(0x13, 0x75, 0x47)
        },
    )
    fun line(s: String, bold: Boolean = false, muted: Boolean = false) =
        draw(s, BODY, bold, if (muted) Color.GRAY else Color.BLACK)
    fun gap() { y += BODY }

    /** Breaks long text into lines that fit the page width. */
    fun wrap(s: String) {
        text.textSize = BODY
        text.typeface = Typeface.DEFAULT
        var rest = s
        while (rest.isNotEmpty()) {
            val n = text.breakText(rest, true, PAGE_W - 2 * LEFT, null).coerceAtLeast(1)
            val cut = if (n < rest.length) rest.lastIndexOf(' ', n).takeIf { it > 0 } ?: n else n
            line(rest.substring(0, cut).trim())
            rest = rest.substring(cut).trimStart()
        }
    }

    private fun draw(s: String, size: Float, bold: Boolean, color: Int) {
        room(size * LINE)
        text.textSize = size
        text.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        text.color = color
        y += size * LINE
        page.canvas.drawText(s, LEFT, y, text)
    }

    fun finish() = doc.finishPage(page)

    private companion object {
        const val PAGE_W = 595  // A4 in PDF points
        const val PAGE_H = 842
        const val LEFT = 40f
        const val TOP = 40f
        const val BOTTOM = 40f
        const val TITLE = 22f
        const val HEAD = 14f
        const val BODY = 10f
        const val LINE = 1.4f
    }
}
