package com.mycoffee.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mycoffee.app.data.Brew
import com.mycoffee.app.data.BrewMethod
import com.mycoffee.app.data.EquipmentType
import com.mycoffee.app.data.MethodCategory
import androidx.compose.ui.graphics.Color
import com.mycoffee.app.ui.theme.Brand
import com.mycoffee.app.ui.theme.BrandColors
import com.mycoffee.app.ui.theme.LocalBrand
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

val TastingLabels = listOf("Arôme", "Douceur", "Acidité", "Amertume", "Corps", "Crema")

fun Brew.tasting() = listOf(aroma, sweetness, acidity, bitterness, body, crema)

// ---------- Method icons ----------

enum class MethodGlyph { ESPRESSO, DRIPPER, FLAT, ORIGAMI, PRESS, AEROPRESS, MOKA, CHEMEX, IBRIK, SIPHON, BATCH, COLD, CUP }

fun BrewMethod?.glyph(): MethodGlyph {
    if (this == null) return MethodGlyph.CUP
    val n = name.lowercase()
    return when {
        "moka" in n -> MethodGlyph.MOKA
        "chemex" in n -> MethodGlyph.CHEMEX
        "aeropress" in n -> MethodGlyph.AEROPRESS
        "origami" in n -> MethodGlyph.ORIGAMI
        "siphon" in n || "syphon" in n -> MethodGlyph.SIPHON
        "ibrik" in n || "turc" in n || "cezve" in n -> MethodGlyph.IBRIK
        "batch" in n || "moccamaster" in n -> MethodGlyph.BATCH
        listOf("kalita", "wave", "april", "orea", "clever", "switch", "melitta").any { it in n } -> MethodGlyph.FLAT
        else -> when (category) {
            MethodCategory.ESPRESSO -> MethodGlyph.ESPRESSO
            MethodCategory.POUR_OVER -> MethodGlyph.DRIPPER
            MethodCategory.IMMERSION -> MethodGlyph.PRESS
            MethodCategory.PRESSURE -> MethodGlyph.AEROPRESS
            MethodCategory.COLD -> MethodGlyph.COLD
            MethodCategory.OTHER -> MethodGlyph.CUP
        }
    }
}

/** Line-art brewing icon inside a white circle; null method shows a "+". */
@Composable
fun MethodIcon(method: BrewMethod?, size: Dp, modifier: Modifier = Modifier, showAdd: Boolean = false) {
    Box(
        modifier
            .size(size)
            .shadow(3.dp, CircleShape)
            .background(Brand.Card, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (method == null && showAdd) {
            Icon(Icons.Filled.Add, "Choisir une méthode", Modifier.size(size / 2.5f), tint = Brand.Terracotta)
        } else {
            val glyph = method.glyph()
            val ink = Brand.Text
            Canvas(
                Modifier
                    .size(size)
                    .padding(size / 10),
            ) { drawGlyph(glyph, ink) }
        }
    }
}

fun DrawScope.drawGlyph(glyph: MethodGlyph, ink: Color) {
    val w = size.width
    val stroke = Stroke(width = w * 0.035f)
    fun o(x: Float, y: Float) = Offset(x * w, y * size.height)
    fun poly(vararg c: Float, close: Boolean = true, fill: Boolean = false) {
        val p = Path()
        for (i in c.indices step 2) {
            val pt = o(c[i], c[i + 1])
            if (i == 0) p.moveTo(pt.x, pt.y) else p.lineTo(pt.x, pt.y)
        }
        if (close) p.close()
        drawPath(p, ink, style = if (fill) Fill else stroke)
    }
    fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(ink, o(x1, y1), o(x2, y2), stroke.width)
    fun curve(x0: Float, y0: Float, x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
        val p = Path().apply {
            moveTo(o(x0, y0).x, o(x0, y0).y)
            cubicTo(o(x1, y1).x, o(x1, y1).y, o(x2, y2).x, o(x2, y2).y, o(x3, y3).x, o(x3, y3).y)
        }
        drawPath(p, ink, style = stroke)
    }
    fun dot(x: Float, y: Float, r: Float) = drawCircle(ink, r * w, o(x, y))

    when (glyph) {
        MethodGlyph.ESPRESSO -> {
            dot(0.40f, 0.24f, 0.07f)
            poly(0.38f, 0.30f, 0.42f, 0.30f, 0.42f, 0.42f, 0.38f, 0.42f, fill = true)
            poly(0.27f, 0.42f, 0.53f, 0.42f, 0.53f, 0.47f, 0.27f, 0.47f)
            poly(0.22f, 0.54f, 0.58f, 0.54f, 0.54f, 0.65f, 0.26f, 0.65f)
            line(0.34f, 0.65f, 0.34f, 0.71f)
            line(0.46f, 0.65f, 0.46f, 0.71f)
            poly(0.58f, 0.56f, 0.86f, 0.56f, 0.86f, 0.62f, 0.58f, 0.62f, fill = true)
        }
        MethodGlyph.DRIPPER -> {
            poly(0.22f, 0.28f, 0.74f, 0.28f, 0.57f, 0.60f, 0.39f, 0.60f)
            line(0.33f, 0.31f, 0.44f, 0.57f)
            line(0.48f, 0.31f, 0.48f, 0.57f)
            line(0.63f, 0.31f, 0.53f, 0.57f)
            curve(0.71f, 0.34f, 0.88f, 0.32f, 0.86f, 0.52f, 0.63f, 0.50f)
            poly(0.42f, 0.60f, 0.54f, 0.60f, 0.54f, 0.65f, 0.42f, 0.65f)
            line(0.26f, 0.67f, 0.70f, 0.67f)
            poly(0.30f, 0.72f, 0.66f, 0.72f, 0.62f, 0.86f, 0.34f, 0.86f, close = true)
        }
        MethodGlyph.FLAT -> {
            poly(0.20f, 0.28f, 0.76f, 0.28f, 0.63f, 0.58f, 0.33f, 0.58f)
            line(0.25f, 0.37f, 0.72f, 0.37f)
            line(0.29f, 0.46f, 0.68f, 0.46f)
            poly(0.40f, 0.58f, 0.56f, 0.58f, 0.56f, 0.64f, 0.40f, 0.64f)
            line(0.24f, 0.66f, 0.72f, 0.66f)
            poly(0.30f, 0.71f, 0.66f, 0.71f, 0.62f, 0.86f, 0.34f, 0.86f)
        }
        MethodGlyph.ORIGAMI -> {
            poly(0.20f, 0.28f, 0.76f, 0.28f, 0.55f, 0.60f, 0.41f, 0.60f)
            for (i in 0..8) line(0.20f + i * 0.07f, 0.28f, 0.42f + i * 0.0155f, 0.60f)
            poly(0.40f, 0.60f, 0.56f, 0.60f, 0.56f, 0.65f, 0.40f, 0.65f)
            line(0.24f, 0.67f, 0.72f, 0.67f)
            poly(0.30f, 0.72f, 0.66f, 0.72f, 0.62f, 0.86f, 0.34f, 0.86f)
        }
        MethodGlyph.IBRIK -> {
            poly(0.26f, 0.28f, 0.62f, 0.28f, 0.54f, 0.40f, 0.34f, 0.40f)
            poly(0.34f, 0.40f, 0.54f, 0.40f, 0.62f, 0.76f, 0.26f, 0.76f)
            line(0.58f, 0.52f, 0.88f, 0.34f)
        }
        MethodGlyph.SIPHON -> {
            poly(0.38f, 0.10f, 0.58f, 0.10f, 0.58f, 0.36f, 0.38f, 0.36f)
            poly(0.44f, 0.36f, 0.52f, 0.36f, 0.50f, 0.50f, 0.46f, 0.50f)
            drawCircle(ink, 0.15f * w, o(0.48f, 0.64f), style = stroke)
            line(0.24f, 0.86f, 0.74f, 0.86f)
            line(0.24f, 0.16f, 0.24f, 0.86f)
            line(0.24f, 0.30f, 0.38f, 0.30f)
        }
        MethodGlyph.BATCH -> {
            poly(0.20f, 0.16f, 0.74f, 0.16f, 0.74f, 0.30f, 0.20f, 0.30f)
            poly(0.64f, 0.30f, 0.74f, 0.30f, 0.74f, 0.80f, 0.64f, 0.80f)
            poly(0.28f, 0.30f, 0.54f, 0.30f, 0.48f, 0.42f, 0.34f, 0.42f)
            poly(0.28f, 0.52f, 0.56f, 0.52f, 0.60f, 0.78f, 0.24f, 0.78f)
            poly(0.18f, 0.80f, 0.78f, 0.80f, 0.78f, 0.85f, 0.18f, 0.85f, fill = true)
        }
        MethodGlyph.PRESS -> {
            dot(0.47f, 0.14f, 0.035f)
            line(0.47f, 0.17f, 0.47f, 0.27f)
            poly(0.29f, 0.27f, 0.65f, 0.27f, 0.65f, 0.32f, 0.29f, 0.32f)
            poly(0.31f, 0.32f, 0.63f, 0.32f, 0.63f, 0.76f, 0.31f, 0.76f)
            line(0.31f, 0.46f, 0.63f, 0.46f)
            poly(0.63f, 0.38f, 0.76f, 0.38f, 0.76f, 0.66f, 0.63f, 0.66f, close = false)
            line(0.28f, 0.81f, 0.66f, 0.81f)
            line(0.32f, 0.76f, 0.30f, 0.81f)
            line(0.62f, 0.76f, 0.64f, 0.81f)
        }
        MethodGlyph.AEROPRESS -> {
            line(0.36f, 0.16f, 0.64f, 0.16f)
            poly(0.42f, 0.16f, 0.58f, 0.16f, 0.58f, 0.42f, 0.42f, 0.42f)
            line(0.32f, 0.36f, 0.68f, 0.36f)
            poly(0.37f, 0.36f, 0.63f, 0.36f, 0.63f, 0.76f, 0.37f, 0.76f)
            poly(0.34f, 0.76f, 0.66f, 0.76f, 0.66f, 0.82f, 0.34f, 0.82f, fill = true)
            line(0.37f, 0.52f, 0.44f, 0.52f)
            line(0.37f, 0.60f, 0.44f, 0.60f)
            line(0.37f, 0.68f, 0.44f, 0.68f)
        }
        MethodGlyph.MOKA -> {
            dot(0.48f, 0.13f, 0.03f)
            poly(0.36f, 0.18f, 0.60f, 0.18f, 0.55f, 0.46f, 0.36f, 0.46f)
            poly(0.36f, 0.46f, 0.55f, 0.46f, 0.62f, 0.80f, 0.30f, 0.80f)
            line(0.32f, 0.46f, 0.60f, 0.46f)
            poly(0.60f, 0.20f, 0.74f, 0.24f, 0.70f, 0.40f, 0.57f, 0.40f, close = false)
            poly(0.36f, 0.20f, 0.26f, 0.16f, close = false)
        }
        MethodGlyph.CHEMEX -> {
            poly(0.28f, 0.14f, 0.70f, 0.14f, 0.54f, 0.44f, 0.44f, 0.44f)
            poly(0.44f, 0.54f, 0.54f, 0.54f, 0.72f, 0.84f, 0.26f, 0.84f)
            poly(0.42f, 0.42f, 0.56f, 0.42f, 0.58f, 0.56f, 0.40f, 0.56f, fill = true)
            line(0.30f, 0.14f, 0.24f, 0.10f)
        }
        MethodGlyph.COLD -> {
            poly(0.29f, 0.22f, 0.71f, 0.22f, 0.65f, 0.80f, 0.35f, 0.80f)
            line(0.31f, 0.38f, 0.69f, 0.38f)
            poly(0.39f, 0.45f, 0.50f, 0.45f, 0.50f, 0.56f, 0.39f, 0.56f)
            poly(0.50f, 0.59f, 0.61f, 0.59f, 0.61f, 0.70f, 0.50f, 0.70f)
            line(0.62f, 0.10f, 0.55f, 0.44f)
        }
        MethodGlyph.CUP -> {
            poly(0.26f, 0.38f, 0.66f, 0.38f, 0.62f, 0.68f, 0.30f, 0.68f)
            curve(0.65f, 0.44f, 0.82f, 0.42f, 0.82f, 0.62f, 0.63f, 0.60f)
            line(0.18f, 0.75f, 0.76f, 0.75f)
            curve(0.40f, 0.32f, 0.35f, 0.25f, 0.45f, 0.21f, 0.40f, 0.13f)
            curve(0.52f, 0.32f, 0.47f, 0.25f, 0.57f, 0.21f, 0.52f, 0.13f)
        }
    }
}

// ---------- Equipment icons ----------

fun EquipmentType.icon(): ImageVector = when (this) {
    EquipmentType.GRINDER -> Icons.Outlined.Blender
    EquipmentType.ESPRESSO_MACHINE -> Icons.Outlined.CoffeeMaker
    EquipmentType.BREWER -> Icons.Outlined.LocalCafe
    EquipmentType.PORTAFILTER -> Icons.Outlined.Coffee
    EquipmentType.FILTER -> Icons.Outlined.FilterAlt
    EquipmentType.SCALE -> Icons.Outlined.Scale
    EquipmentType.KETTLE -> Icons.Outlined.WaterDrop
    EquipmentType.WATER -> Icons.Outlined.Opacity
    EquipmentType.OTHER -> Icons.Outlined.Category
}

// ---------- Radar ----------

/**
 * Draws the pentagon grid and filled profile centred in the draw area, with radius [r]
 * and line widths given in px. Returns the axis tips, for placing labels.
 */
fun DrawScope.drawRadarShape(
    values: List<Int>,
    r: Float,
    thin: Float,
    outline: Float,
    colors: BrandColors,
    max: Int = 5,
): List<Offset> {
    val n = values.size
    val c = center
    fun pt(i: Int, frac: Float): Offset {
        val a = -PI / 2 + 2 * PI * i / n
        return Offset(c.x + r * frac * cos(a).toFloat(), c.y + r * frac * sin(a).toFloat())
    }
    fun polygon(frac: (Int) -> Float) = Path().apply {
        for (i in 0 until n) {
            val q = pt(i, frac(i))
            if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y)
        }
        close()
    }
    val grid = colors.line.copy(alpha = 0.55f)
    for (level in 1..max) drawPath(polygon { level / max.toFloat() }, grid, style = Stroke(thin))
    for (i in 0 until n) drawLine(grid, c, pt(i, 1f), thin)

    val shape = polygon { i -> values[i].coerceIn(0, max) / max.toFloat() }
    drawPath(shape, colors.terracotta.copy(alpha = 0.8f))
    drawPath(shape, colors.terracottaDark, style = Stroke(outline))
    return (0 until n).map { pt(it, 1f) }
}

/** Pentagon tasting profile; values on a 0..[max] scale, first axis at the top, clockwise. */
@Composable
fun RadarChart(values: List<Int>, modifier: Modifier, labels: List<String>? = null, max: Int = 5) {
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.bodySmall.copy(color = Brand.Text)
    val colors = LocalBrand.current
    val description = labels?.withIndex()?.joinToString { (i, label) -> "$label ${values[i]} sur $max" }
    Canvas(if (description != null) modifier.semantics { contentDescription = description } else modifier) {
        val pad = if (labels != null) 40.dp.toPx() else 2.dp.toPx()
        val r = min(size.width, size.height) / 2 - pad
        val tips = drawRadarShape(values, r, 1.dp.toPx(), 1.5.dp.toPx(), colors, max)
        labels?.forEachIndexed { i, label ->
            val layout = measurer.measure("$label (${values[i]})", labelStyle)
            val q = tips[i]
            val dir = (q - center) / r
            val gap = 6.dp.toPx()
            val topLeft = Offset(
                q.x + dir.x * (layout.size.width / 2f + gap) - layout.size.width / 2f,
                q.y + dir.y * (layout.size.height / 2f + gap) - layout.size.height / 2f,
            )
            drawText(layout, topLeft = topLeft)
        }
    }
}
