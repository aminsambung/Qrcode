package com.aminsambung.qrpro

import android.graphics.*
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

data class QrConfig(
    val text: String,
    val label: String = "",
    val fg: Int = Color.BLACK,
    val gradient: Boolean = false,
    val bg: Int = Color.WHITE,
    val frame: Int? = null,
    val template: Int = 0, // 0 tanpa, 1 titik, 2 bintang, 3 hati, 4 bulat
    val size: Int = 800,
    val labelColor: Int = Color.BLACK,
    val logo: Bitmap? = null
)

object QrGenerator {

    fun generate(c: QrConfig): Bitmap {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
            EncodeHintType.MARGIN to 0,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val m = QRCodeWriter().encode(c.text, BarcodeFormat.QR_CODE, 0, 0, hints)
        val n = m.width

        val w = c.size
        val labelH = if (c.label.isNotBlank()) (w * 0.13f).toInt() else 0
        val h = w + labelH
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        cv.drawColor(c.bg)

        val fw = if (c.frame != null) w * 0.04f else 0f
        if (c.frame != null) {
            val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = fw
                color = c.frame
            }
            cv.drawRoundRect(fw / 2, fw / 2, w - fw / 2, h - fw / 2, w * 0.04f, w * 0.04f, fp)
        }

        val pad = fw + w * 0.05f
        val qr = w - 2 * pad
        val cell = qr / n

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            if (c.gradient) {
                shader = LinearGradient(
                    pad, pad, pad + qr, pad + qr,
                    intArrayOf(0xFF2196F3.toInt(), 0xFF9C27B0.toInt(), 0xFFE91E63.toInt()),
                    null, Shader.TileMode.CLAMP
                )
            } else color = c.fg
        }

        for (y in 0 until n) for (x in 0 until n) {
            if (!m.get(x, y)) continue
            val px = pad + x * cell
            val py = pad + y * cell
            val finder = (x < 7 && y < 7) || (x >= n - 7 && y < 7) || (x < 7 && y >= n - 7)
            if (finder) {
                if (c.template == 4) cv.drawRoundRect(px, py, px + cell, py + cell, cell * 0.3f, cell * 0.3f, paint)
                else cv.drawRect(px, py, px + cell + 0.5f, py + cell + 0.5f, paint)
                continue
            }
            when (c.template) {
                1 -> cv.drawCircle(px + cell / 2, py + cell / 2, cell * 0.45f, paint)
                2 -> cv.drawPath(Path().also { star(it, px, py, cell) }, paint)
                3 -> cv.drawPath(Path().also { heart(it, px, py, cell) }, paint)
                4 -> cv.drawRoundRect(px, py, px + cell, py + cell, cell * 0.35f, cell * 0.35f, paint)
                else -> cv.drawRect(px, py, px + cell + 0.5f, py + cell + 0.5f, paint)
            }
        }

        c.logo?.let { logo ->
            val ls = qr * 0.22f
            val cx = pad + qr / 2
            val cy = pad + qr / 2
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c.bg }
            cv.drawRoundRect(cx - ls / 2 - ls * 0.08f, cy - ls / 2 - ls * 0.08f,
                cx + ls / 2 + ls * 0.08f, cy + ls / 2 + ls * 0.08f, ls * 0.2f, ls * 0.2f, bgPaint)
            val dst = RectF(cx - ls / 2, cy - ls / 2, cx + ls / 2, cy + ls / 2)
            cv.drawBitmap(logo, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }

        if (labelH > 0) {
            val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = c.labelColor
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textSize = labelH * 0.5f
            }
            val centerY = ((w - pad) + (h - fw)) / 2f
            val baseline = centerY - (tp.descent() + tp.ascent()) / 2f
            cv.drawText(c.label, w / 2f, baseline, tp)
        }
        return bmp
    }

    private fun star(p: Path, x: Float, y: Float, s: Float) {
        val cx = x + s / 2
        val cy = y + s / 2
        val ro = s * 0.58f
        val ri = s * 0.24f
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) ro else ri
            val a = Math.PI / 5 * i - Math.PI / 2
            val px = (cx + r * Math.cos(a)).toFloat()
            val py = (cy + r * Math.sin(a)).toFloat()
            if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
        }
        p.close()
    }

    private fun heart(p: Path, x: Float, y: Float, s: Float) {
        p.moveTo(x + s * 0.5f, y + s * 0.95f)
        p.cubicTo(x - s * 0.2f, y + s * 0.5f, x + s * 0.15f, y - s * 0.1f, x + s * 0.5f, y + s * 0.3f)
        p.cubicTo(x + s * 0.85f, y - s * 0.1f, x + s * 1.2f, y + s * 0.5f, x + s * 0.5f, y + s * 0.95f)
        p.close()
    }
}
