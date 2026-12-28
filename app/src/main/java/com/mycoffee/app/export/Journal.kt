package com.mycoffee.app.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.mycoffee.app.R
import com.mycoffee.app.data.*
import com.mycoffee.app.ui.MethodGlyph
import com.mycoffee.app.ui.TastingLabels
import com.mycoffee.app.ui.drawGlyph
import com.mycoffee.app.ui.drawRadarShape
import com.mycoffee.app.ui.glyph
import com.mycoffee.app.ui.tasting
import com.mycoffee.app.ui.theme.LightBrand
import java.io.File
import java.io.OutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import androidx.compose.ui.graphics.Canvas as ComposeCanvas

/** One journal page. A null [brew] gives an empty tasting template. */
data class Sheet(
    val brew: Brew?,
    val bean: Bean?,
    val method: BrewMethod?,
    val methodName: String?,
    val grinderName: String?,
    val brewerName: String?,
    val basketName: String? = null,
    val waterName: String? = null,
) {
    companion object {
        val Blank = Sheet(null, null, null, null, null, null)
    }
}

suspend fun loadSheets(db: AppDatabase, brewIds: Set<Long>? = null): List<Sheet> {
    val beans = db.beanDao().getAll().associateBy { it.id }
    val methods = db.methodDao().getAll().associateBy { it.id }
    return db.brewDao().allWithNames()
        .filter { brewIds == null || it.brew.id in brewIds }
        .map {
            Sheet(
                brew = it.brew,
                bean = it.brew.beanId?.let(beans::get),
                method = it.brew.methodId?.let(methods::get),
                methodName = it.methodName,
                grinderName = it.grinderName,
                brewerName = it.brewerName,
                basketName = it.basketName,
                waterName = it.waterName,
            )
        }
}

fun writePdf(context: Context, sheets: List<Sheet>, out: OutputStream) {
    val painter = SheetPainter(context)
    val doc = PdfDocument()
    try {
        sheets.forEachIndexed { i, sheet ->
            val page = doc.startPage(PdfDocument.PageInfo.Builder(SheetPainter.W, SheetPainter.H, i + 1).create())
            painter.draw(page.canvas, sheet)
            doc.finishPage(page)
        }
        doc.writeTo(out)
    } finally {
        doc.close()
    }
}

/** Renders the sheet as a PNG in the cache; call off the main thread. */
fun renderSheetPng(context: Context, sheet: Sheet): android.net.Uri {
    val scale = 2f
    val bitmap = Bitmap.createBitmap((SheetPainter.W * scale).toInt(), (SheetPainter.H * scale).toInt(), Bitmap.Config.ARGB_8888)
    Canvas(bitmap).apply {
        scale(scale, scale)
        SheetPainter(context).draw(this, sheet)
    }
    val dir = File(context.cacheDir, "share").apply { mkdirs() }
    val file = File(dir, "brew.png")
    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    bitmap.recycle()

    return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
}

fun shareImage(context: Context, uri: android.net.Uri) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("image/png")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, "Partager le shot"))
}

/** Draws a journal page on an A4 canvas (595 x 842 pt). */
class SheetPainter(private val context: Context) {
    companion object {
        const val W = 595
        const val H = 842
        private const val MARGIN = 40f
        private val TEXT = 0xFF1C1C1E.toInt()
        private val LABEL = 0xFF8A8A8E.toInt()
        private val TERRA = 0xFFA65F42.toInt()
        private val RULE = 0xFFD0D0D4.toInt()
        private val dateFmt = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH)
    }

    // The variable font's default instance is ExtraLight: pin explicit weights.
    private val base: Typeface = ResourcesCompat.getFont(context, R.font.source_sans_3) ?: Typeface.DEFAULT
    private val regular: Typeface = weight(400, Typeface.NORMAL)
    private val semi: Typeface = weight(600, Typeface.BOLD)
    private val bold: Typeface = weight(700, Typeface.BOLD)

    private fun weight(w: Int, fallback: Int): Typeface =
        if (Build.VERSION.SDK_INT >= 28) Typeface.create(base, w, false) else Typeface.create(base, fallback)

    private fun paint(size: Float, face: Typeface = regular, color: Int = TEXT) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; typeface = face; this.color = color }

    private val rule = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = RULE; strokeWidth = 0.6f }
    private val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TEXT; strokeWidth = 0.8f }

    private var blank = false

    fun draw(c: Canvas, s: Sheet) {
        val b = s.brew
        val bean = s.bean
        blank = b == null
        c.drawColor(Color.WHITE)

        c.drawText("MyCoffee · Coffee Journal", MARGIN, MARGIN, paint(9f, semi, LABEL))
        c.text(
            s.methodName ?: if (blank) "Fiche espresso" else "Espresso",
            MARGIN, 50f, W - 2 * MARGIN, paint(24f, bold), Layout.Alignment.ALIGN_CENTER, maxLines = 1,
        )

        // Product title + method icon and rating.
        var y = 96f
        y += c.text(bean?.name ?: if (blank) "Café :" else "Café non renseigné", MARGIN, y, 330f, paint(17f, bold), maxLines = 2)
        bean?.roaster?.takeIf { it.isNotBlank() }?.let { c.text(it, MARGIN, y + 2, 330f, paint(12f, regular, LABEL)) }
        if (blank) c.drawLine(MARGIN + 42, y - 4, MARGIN + 330, y - 4, rule)

        val cx = W - MARGIN - 112f
        val cy = 116f
        val r = 30f
        c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = RULE; strokeWidth = 1f })
        glyph(c, s.method.glyph().takeUnless { blank } ?: MethodGlyph.CUP, cx - r * 0.82f, cy - r * 0.82f, r * 1.64f)
        val rating = b?.rating?.takeIf { it > 0 }?.toString() ?: if (blank) "   " else "–"
        c.drawText("$rating/10 ★", cx + r + 12f, cy + 6f, paint(17f, bold))

        // Two columns: coffee on the left, brew on the right.
        val top = 168f
        val lx = MARGIN
        val lw = 240f
        val rx = 315f
        val rw = W - MARGIN - rx

        var ly = section(c, "Café", lx, top, lw, null)
        ly = field(c, "Pays · Région · Altitude", bean?.let {
            listOf(it.country, it.region, it.altitudeM?.let { a -> "$a m" }.orEmpty()).filter(String::isNotBlank).joinToString(" • ")
        }, lx, ly, lw)
        ly = field(c, "Process", bean?.process, lx, ly, lw)
        ly = field(c, "Profil aromatique", bean?.flavorNotes, lx, ly, lw)
        ly = field(c, "Producteur / ferme", bean?.producer, lx, ly, lw)
        ly = field(c, "Variétés", bean?.varietal, lx, ly, lw)
        ly = pair(c, lx, ly, lw, "Torréfaction" to bean?.roastLevel?.label, "Torréfié le" to bean?.roastDate?.format(dateFmt))
        ly = pair(c, lx, ly, lw, "Poids" to bean?.weightG?.let { "${it.fmt(0)} g" }, "Prix" to bean?.price?.let { p ->
            listOfNotNull(String.format(Locale.FRANCE, "%.2f €", p), bean?.pricePerGram()?.let { "($it)" }).joinToString(" ")
        })
        if (bean?.decaf == true) ly = field(c, "Décaféiné", "Oui", lx, ly, lw)

        val photos = (b?.photos.orEmpty() + bean?.photos.orEmpty()).take(3)
        if (photos.isNotEmpty()) {
            val photoTop = section(c, "Photos", lx, ly + 6f, lw, null)
            val w = (lw - 2 * 9f) / 3
            photos.forEachIndexed { i, name ->
                val left = lx + i * (w + 9f)
                Photos.loadThumbnail(context, name, 500)?.let { bmp ->
                    drawCropped(c, bmp, RectF(left, photoTop, left + w, photoTop + w * 4 / 3))
                    bmp.recycle()
                }
            }
        }

        val date = b?.dateTime?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(dateFmt) }
        var ry = section(c, "Shot", rx, top, rw, date)
        val metrics = listOf(
            "Dose (in)" to b?.doseG?.let { "${it.fmt()} g" },
            "Rendement (out)" to b?.yieldG?.let { "${it.fmt()} g" },
            "Ratio" to b?.ratio()?.let { "1:${it.fmt(2)}" },
            "Temps" to b?.timeSec?.fmtShot(),
            "Préinfusion" to b?.preinfusionSec?.fmtShot(),
            "Température" to b?.tempC?.let { "${it.fmt()} °C" },
            "Pression" to b?.pressureBar?.let { "${it.fmt()} bar" },
            "TDS" to b?.tds?.let { "${it.fmt(2)} %" },
            "Extraction" to b?.extractionYield()?.let { "${it.fmt()} %" },
        )
        val cw = rw / 3
        metrics.forEachIndexed { i, (label, value) ->
            val x = rx + (i % 3) * cw
            val yy = ry + (i / 3) * 34f
            c.drawText(label, x, yy + 8f, paint(8f, regular, LABEL))
            if (value != null) c.drawText(value, x, yy + 22f, paint(12f, semi))
            else if (blank) c.drawLine(x, yy + 24f, x + cw - 10f, yy + 24f, rule)
            else c.drawText("–", x, yy + 22f, paint(12f, semi))
        }
        ry += ((metrics.size + 2) / 3) * 34f + 4f
        val gear = listOfNotNull(
            s.grinderName?.let { g -> g + (b?.grindSetting?.takeIf { it.isNotBlank() }?.let { " — $it" } ?: "") },
            s.brewerName,
            s.basketName,
            s.waterName,
        ).joinToString("\n")
        ry = field(c, "Profil de pression", b?.pressureProfile?.ifBlank { null }, rx, ry, rw)
        ry = field(c, "Matériel", gear, rx, ry, rw)
        ry = field(c, "Notes", b?.notes, rx, ry, rw, blankLines = 4, maxLines = 10)

        // Tasting profile.
        val py = max(ry, 470f)
        val after = section(c, "Profil", rx, py, rw, null)
        val radius = 62f
        val center = Offset(rx + rw / 2, after + radius + 22f)
        radar(c, b?.tasting() ?: List(5) { 0 }, center, radius)

        c.drawText("MyCoffee", W - MARGIN, H - 28f, paint(9f, bold, TERRA).apply { textAlign = Paint.Align.RIGHT })
    }

    /** Draws [bmp] center-cropped into [dst] with rounded corners. */
    private fun drawCropped(c: Canvas, bmp: Bitmap, dst: RectF) {
        val scale = max(dst.width() / bmp.width, dst.height() / bmp.height)
        val sw = dst.width() / scale
        val sh = dst.height() / scale
        val src = Rect(
            ((bmp.width - sw) / 2).toInt(), ((bmp.height - sh) / 2).toInt(),
            ((bmp.width + sw) / 2).toInt(), ((bmp.height + sh) / 2).toInt(),
        )
        c.save()
        c.clipPath(Path().apply { addRoundRect(dst, 6f, 6f, Path.Direction.CW) })
        c.drawBitmap(bmp, src, dst, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        c.restore()
    }

    private fun section(c: Canvas, title: String, x: Float, y: Float, w: Float, right: String?): Float {
        c.drawText(title, x, y + 12f, paint(12f, semi))
        right?.let { c.drawText(it, x + w, y + 12f, paint(10f, regular).apply { textAlign = Paint.Align.RIGHT }) }
        c.drawLine(x, y + 18f, x + w, y + 18f, dark)
        return y + 28f
    }

    /** Small grey label with its value below; blank templates get writing lines instead. */
    private fun field(c: Canvas, label: String, value: String?, x: Float, y: Float, w: Float, blankLines: Int = 1, maxLines: Int = 4): Float {
        c.drawText(label, x, y + 8f, paint(8f, regular, LABEL))
        if (value.isNullOrBlank()) {
            if (blank) {
                repeat(blankLines) { i -> c.drawLine(x, y + 26f + i * 18f, x + w, y + 26f + i * 18f, rule) }
                return y + 12f + blankLines * 18f + 8f
            }
            c.drawText("–", x, y + 22f, paint(11.5f, semi))
            return y + 32f
        }
        val h = c.text(value, x, y + 11f, w, paint(11.5f, semi), maxLines = maxLines)
        return y + 11f + h + 9f
    }

    private fun pair(c: Canvas, x: Float, y: Float, w: Float, a: Pair<String, String?>, b: Pair<String, String?>): Float {
        val half = w / 2 - 6f
        return max(field(c, a.first, a.second, x, y, half), field(c, b.first, b.second, x + w / 2, y, half))
    }

    private fun Canvas.text(
        text: String,
        x: Float,
        y: Float,
        width: Float,
        p: TextPaint,
        align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
        maxLines: Int = 20,
    ): Float {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, p, width.toInt())
            .setAlignment(align)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
        save()
        translate(x, y)
        layout.draw(this)
        restore()
        return layout.height.toFloat()
    }

    private fun glyph(c: Canvas, glyph: MethodGlyph, left: Float, top: Float, size: Float) {
        c.save()
        c.translate(left, top)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, ComposeCanvas(c), Size(size, size)) { drawGlyph(glyph, LightBrand.text) }
        c.restore()
    }

    private fun radar(c: Canvas, values: List<Int>, center: Offset, radius: Float) {
        val box = radius * 2
        var tips = emptyList<Offset>()
        c.save()
        c.translate(center.x - radius, center.y - radius)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, ComposeCanvas(c), Size(box, box)) {
            tips = drawRadarShape(values, radius, 0.6f, 1f, LightBrand)
        }
        c.restore()
        val p = paint(8.5f)
        TastingLabels.forEachIndexed { i, label ->
            val text = if (blank) label else "$label (${values[i]})"
            val tip = Offset(tips[i].x + center.x - radius, tips[i].y + center.y - radius)
            val dx = (tip.x - center.x) / radius
            val dy = (tip.y - center.y) / radius
            val w = p.measureText(text)
            c.drawText(text, tip.x + dx * (w / 2 + 6f) - w / 2, tip.y + dy * 12f + 3f, p)
        }
    }
}
