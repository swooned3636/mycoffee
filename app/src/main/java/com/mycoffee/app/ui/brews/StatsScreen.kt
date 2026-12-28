package com.mycoffee.app.ui.brews

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.mycoffee.app.data.*
import com.mycoffee.app.ui.*
import com.mycoffee.app.ui.theme.Brand
import java.time.format.TextStyle
import java.util.Locale

/** Rating over time, grind setting against rating, and coffee used per month. */
@Composable
fun StatsScreen(onBack: () -> Unit) {
    val db = appDb()
    val beans by rememberFlowState(emptyList()) { db.beanDao().observeAll() }
    val equipment by rememberFlowState(emptyList()) { db.equipmentDao().observeAll() }
    val allBrews by rememberFlowState<List<BrewWithNames>?>(null) { db.brewDao().observeAll() }
    var beanId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pickedGrinder by rememberSaveable { mutableStateOf<Long?>(null) }

    FormScaffold(title = "Statistiques", onBack = onBack) {
        val all = allBrews?.map { it.brew } ?: return@FormScaffold
        if (all.isEmpty()) {
            EmptyState("Aucun shot pour l'instant.")
            return@FormScaffold
        }
        val usedBeans = all.mapNotNull { it.beanId }.toSet()
        TilePicker(
            label = "Café (tous par défaut)",
            options = beans.filter { it.id in usedBeans },
            selected = beans.find { it.id == beanId },
            optionLabel = { it.name },
            onSelect = { beanId = it?.id },
        )
        val shots = all.filter { beanId == null || it.beanId == beanId }
        val rated = shots.filter { it.rating > 0 }.sortedBy { it.dateTime }
        val usage = shots.monthlyUsage()

        WhiteCard {
            Row {
                LabeledValue("Shots", "${shots.size}", Modifier.weight(1f))
                LabeledValue("Note moyenne", rated.takeIf { it.isNotEmpty() }?.map { it.rating }?.average()?.let { "${it.fmt()}/10" }, Modifier.weight(1f))
                LabeledValue("Café utilisé", "${shots.sumOf { it.doseG ?: 0.0 }.fmt(0)} g", Modifier.weight(1f))
            }
        }

        SectionTitle("Note dans le temps")
        WhiteCard {
            if (rated.size < 2) {
                EmptyState("Il faut au moins deux shots notés.")
            } else {
                RatingChart(
                    points = rated.map { it.dateTime.toDouble() to it.rating },
                    connect = true,
                    xStart = rated.first().dateTime.relativeDay(),
                    xEnd = rated.last().dateTime.relativeDay(),
                    description = "Note de ${rated.size} shots, de ${rated.first().rating} à ${rated.last().rating} sur 10",
                )
            }
        }

        SectionTitle("Réglage du moulin et note")
        // Settings of two grinders are not comparable: one grinder at a time, the most used first.
        val byGrinder = shots.groupBy { it.grinderId }.mapValues { it.value.grindVsRating() }.filterValues { it.isNotEmpty() }
        val grinderIds = byGrinder.entries.sortedByDescending { it.value.size }.map { it.key }
        if (grinderIds.isEmpty()) {
            WhiteCard { EmptyState("Il faut des shots notés avec un réglage de moulin en chiffres.") }
        } else {
            val grinderId = pickedGrinder.takeIf { it in grinderIds } ?: grinderIds.first()
            if (grinderIds.size > 1) {
                TilePicker(
                    label = "Moulin",
                    options = grinderIds,
                    selected = grinderId,
                    optionLabel = { id -> equipment.find { it.id == id }?.displayName ?: "Non renseigné" },
                    onSelect = { pickedGrinder = it },
                    allowNone = false,
                )
            }
            val points = byGrinder.getValue(grinderId)
            val best = points.groupBy({ it.first }, { it.second }).maxBy { it.value.average() }
            WhiteCard {
                val from = points.minOf { it.first }.fmt(2)
                val to = points.maxOf { it.first }.fmt(2)
                val bestText = "Meilleure moyenne : réglage ${best.key.fmt(2)} (${best.value.average().fmt()}/10)"
                RatingChart(
                    points = points,
                    connect = false,
                    xStart = "Réglage $from",
                    xEnd = if (from == to) "" else "Réglage $to",
                    description = "Note selon le réglage, de $from à $to. $bestText",
                )
                Text(bestText, style = MaterialTheme.typography.bodyMedium, color = Brand.Text)
            }
        }

        SectionTitle("Café utilisé par mois (g)")
        WhiteCard {
            val max = usage.maxOf { it.second }.coerceAtLeast(1.0)
            Row(Modifier.fillMaxWidth()) {
                usage.forEach { (month, grams) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Column(Modifier.height(140.dp), Arrangement.Bottom, Alignment.CenterHorizontally) {
                            Text(grams.fmt(0), style = MaterialTheme.typography.bodySmall, color = Brand.Text)
                            Box(
                                Modifier
                                    .width(24.dp)
                                    .height((110 * grams / max).dp)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(Brand.Terracotta),
                            )
                        }
                        Text(month.month.getDisplayName(TextStyle.SHORT, Locale.FRENCH), style = MaterialTheme.typography.bodySmall, color = Brand.Label)
                    }
                }
            }
        }
    }
}

/** Ratings (0–10) against any x value: a line through ordered points, or separate dots. */
@Composable
private fun RatingChart(points: List<Pair<Double, Int>>, connect: Boolean, xStart: String, xEnd: String, description: String) {
    val measurer = rememberTextMeasurer()
    val axisStyle = MaterialTheme.typography.bodySmall.copy(color = Brand.Label)
    val valueStyle = MaterialTheme.typography.labelLarge.copy(color = Brand.Text)
    val mark = Brand.Terracotta
    val surface = Brand.Card
    val grid = Brand.Label.copy(alpha = 0.3f)
    val minX = points.minOf { it.first }
    val span = points.maxOf { it.first } - minX

    Column(Modifier.semantics(mergeDescendants = true) { contentDescription = description }) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(160.dp),
        ) {
            val left = 28.dp.toPx()
            val right = size.width - 28.dp.toPx()
            val top = 10.dp.toPx()
            val bottom = size.height - 10.dp.toPx()
            fun y(rating: Int) = bottom - (bottom - top) * rating / 10f
            fun at(p: Pair<Double, Int>) =
                Offset(if (span == 0.0) (left + right) / 2 else left + ((right - left) * (p.first - minX) / span).toFloat(), y(p.second))

            for (tick in listOf(0, 5, 10)) {
                drawLine(grid, Offset(left, y(tick)), Offset(right, y(tick)), 1f)
                val label = measurer.measure("$tick", axisStyle)
                drawText(label, topLeft = Offset(0f, y(tick) - label.size.height / 2f))
            }
            val dots = if (connect) listOf(points.last()) else points
            if (connect) {
                points.zipWithNext { a, b -> drawLine(mark, at(a), at(b), 2.dp.toPx(), StrokeCap.Round) }
                val label = measurer.measure("${points.last().second}", valueStyle)
                val end = at(points.last())
                drawText(label, topLeft = Offset(end.x + 9.dp.toPx(), end.y - label.size.height / 2f))
            }
            dots.forEach {
                drawCircle(surface, 6.dp.toPx(), at(it))
                drawCircle(mark, 4.dp.toPx(), at(it))
            }
        }
        Row(Modifier.padding(horizontal = 28.dp)) {
            Text(xStart, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = Brand.Label)
            Text(xEnd, style = MaterialTheme.typography.bodySmall, color = Brand.Label)
        }
    }
}
