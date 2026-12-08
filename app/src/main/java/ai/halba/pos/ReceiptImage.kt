package ai.halba.pos

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import java.io.ByteArrayOutputStream

// Disegna lo scontrino (Receipt.blocks) come un'unica immagine larga 384 punti, in bianco e nero puro: la stampante
// termica non ha grigi e così il testo esce netto. Il PNG va in OutputXHTML (Receipt.imageXhtml).
object ReceiptImage {
    private const val W = Receipt.PAPER_PX
    private const val PAD = 8 //            margine laterale
    private const val BOX_INSET = 24 //     riquadro dell'esito rientrato come nel modello XHTML
    private const val BOX_BORDER = 3

    fun pngBase64(d: Receipt.Data, logo: Bitmap?): String {
        val drawn = render(Receipt.blocks(d, withLogo = logo != null), logo)
        // PNG RGB senza trasparenza (come gli esempi che stampano sull'S1F2), al più 256 KB
        val bmp = drawn.copy(Bitmap.Config.RGB_565, false)
        drawn.recycle()
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        bmp.recycle()
        return java.util.Base64.getEncoder().encodeToString(out.toByteArray())
    }

    private fun paint(size: Int, bold: Boolean) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = size.toFloat()
        typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    private fun lineHeight(p: Paint) = (p.fontSpacing + 2).toInt()

    // A capo sugli spazi dentro la larghezza in punti; le parole troppo lunghe si spezzano
    private fun wrap(text: String, p: Paint, width: Float): List<String> {
        val out = mutableListOf<String>()
        var cur = ""
        for (word in text.trim().split(Regex("\\s+"))) {
            var w = word
            while (p.measureText(w) > width) {
                val n = p.breakText(w, true, width, null).coerceAtLeast(1)
                if (cur.isNotEmpty()) { out += cur; cur = "" }
                out += w.take(n); w = w.drop(n)
            }
            if (w.isEmpty()) continue
            val next = if (cur.isEmpty()) w else "$cur $w"
            if (p.measureText(next) <= width) cur = next else { out += cur; cur = w }
        }
        if (cur.isNotEmpty()) out += cur
        return out
    }

    // Due passate: la prima misura l'altezza, la seconda disegna
    fun render(blocks: List<Receipt.Block>, logo: Bitmap?): Bitmap {
        val height = draw(blocks, logo, null)
        val bmp = Bitmap.createBitmap(W, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)
        draw(blocks, logo, c)
        threshold(bmp)
        return bmp
    }

    private fun draw(blocks: List<Receipt.Block>, logo: Bitmap?, c: Canvas?): Int {
        var y = 0
        val inner = (W - 2 * PAD).toFloat()
        fun centred(s: String, p: Paint) {
            val lh = lineHeight(p)
            c?.drawText(s, (W - p.measureText(s)) / 2f, y - p.ascent(), p)
            y += lh
        }
        for (b in blocks) when (b) {
            is Receipt.Block.Logo -> if (logo != null) {
                val h = logo.height * W / logo.width
                c?.drawBitmap(logo, null, Rect(0, y, W, y + h), Paint(Paint.FILTER_BITMAP_FLAG))
                y += h
            }
            is Receipt.Block.Line -> { val p = paint(b.size, b.bold); wrap(b.text, p, inner).forEach { centred(it, p) } }
            is Receipt.Block.Row -> {
                val p = paint(20, false)
                val lw = p.measureText(b.label); val vw = p.measureText(b.value)
                if (lw + 12 + vw <= inner) {
                    c?.drawText(b.label, PAD.toFloat(), y - p.ascent(), p)
                    c?.drawText(b.value, W - PAD - vw, y - p.ascent(), p)
                    y += lineHeight(p)
                } else {
                    c?.drawText(b.label, PAD.toFloat(), y - p.ascent(), p)
                    y += lineHeight(p)
                    wrap(b.value, p, inner).forEach { l -> c?.drawText(l, W - PAD - p.measureText(l), y - p.ascent(), p); y += lineHeight(p) }
                }
            }
            is Receipt.Block.Boxed -> {
                val p = paint(b.size, true)
                val lines = wrap(b.text, p, (W - 2 * BOX_INSET - 2 * BOX_BORDER - 16).toFloat())
                val top = y
                y += BOX_BORDER + 6
                lines.forEach { centred(it, p) }
                y += 6 + BOX_BORDER
                c?.let { cv ->
                    val border = Paint().apply { color = Color.BLACK; style = Paint.Style.STROKE; strokeWidth = BOX_BORDER.toFloat() }
                    val half = BOX_BORDER / 2f
                    cv.drawRect(BOX_INSET + half, top + half, W - BOX_INSET - half, y - half, border)
                }
            }
            is Receipt.Block.Rule -> { c?.drawRect(0f, y.toFloat(), W.toFloat(), (y + b.thickness).toFloat(), Paint().apply { color = Color.BLACK }); y += b.thickness }
            is Receipt.Block.Gap -> y += b.px
        }
        return y
    }

    // Bianco e nero puro: scuro sotto la soglia, il resto bianco
    private fun threshold(bmp: Bitmap) {
        val px = IntArray(bmp.width * bmp.height)
        bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        for (i in px.indices) {
            val v = px[i]
            val a = Color.alpha(v)
            val lum = (Color.red(v) * 299 + Color.green(v) * 587 + Color.blue(v) * 114) / 1000
            val ink = a > 0 && lum * a / 255 + (255 - a) < 160
            px[i] = if (ink) Color.BLACK else Color.WHITE
        }
        bmp.setPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
    }
}
