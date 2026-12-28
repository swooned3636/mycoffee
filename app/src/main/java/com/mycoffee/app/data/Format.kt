package com.mycoffee.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Ratio 1:x — uses water for filter brews, beverage weight when no water is logged (espresso). */
fun Brew.ratio(): Double? {
    val dose = doseG?.takeIf { it > 0 } ?: return null
    val out = waterG ?: yieldG ?: return null
    return out / dose
}

/** Extraction yield in %, from beverage weight and TDS. */
fun Brew.extractionYield(): Double? {
    val dose = doseG?.takeIf { it > 0 } ?: return null
    val out = yieldG ?: return null
    val tds = tds ?: return null
    return out * tds / dose
}

fun Brew.summary(): String = listOfNotNull(
    doseG?.let { "${it.fmt()} g" },
    (waterG ?: yieldG)?.let { "→ ${it.fmt()} g" },
    ratio()?.let { "1:${it.fmt()}" },
    timeSec?.fmtShot(),
    tempC?.let { "${it.fmt()} °C" },
    pressureBar?.let { "${it.fmt()} bar" },
).joinToString("   ")

/** Shot time: "28 s", or "1:05" past a minute. */
fun Int.fmtShot(): String = if (this < 60) "$this s" else fmtTime()

/** "18 g → 36 g (1:2) · 26–30 s · 93 °C", or null when no target is set. */
fun Bean.targetLabel(): String? {
    val parts = mutableListOf<String>()
    if (targetDoseG != null || targetYieldG != null) {
        val ratio = if (targetDoseG != null && targetYieldG != null && targetDoseG > 0) " (1:${(targetYieldG / targetDoseG).fmt()})" else ""
        parts += "${targetDoseG?.fmt() ?: "?"} g → ${targetYieldG?.fmt() ?: "?"} g$ratio"
    }
    when {
        targetTimeMinSec != null && targetTimeMaxSec != null -> parts += "$targetTimeMinSec–$targetTimeMaxSec s"
        targetTimeMinSec != null -> parts += "≥ $targetTimeMinSec s"
        targetTimeMaxSec != null -> parts += "≤ $targetTimeMaxSec s"
    }
    targetTempC?.let { parts += "${it.fmt()} °C" }
    return parts.joinToString(" · ").ifEmpty { null }
}

val PressureProfiles = listOf("Plat (9 bar)", "Déclinant", "Montée progressive", "Blooming", "Turbo (basse pression)", "Lever / manuel", "Autre")

/** "93 °C · 9 bar" for a machine's defaults, "GH 80 · KH 40 mg/L" for a water, or null when none are set. */
fun Equipment.defaultsLabel(): String? = listOfNotNull(
    defaultTempC?.let { "${it.fmt()} °C" },
    defaultPressureBar?.let { "${it.fmt()} bar" },
    waterGh?.let { "GH ${it.fmt()} mg/L" },
    waterKh?.let { "KH ${it.fmt()} mg/L" },
).joinToString(" · ").ifEmpty { null }

fun String.toDoubleLenient(): Double? = trim().replace(',', '.').toDoubleOrNull()

fun Double.fmt(decimals: Int = 1): String {
    val s = String.format(Locale.US, "%.${decimals}f", this)
    return if ('.' in s) s.trimEnd('0').trimEnd('.') else s
}

fun Double?.fmtOrEmpty(decimals: Int = 1): String = this?.fmt(decimals) ?: ""

fun Int.fmtTime(): String = "%d:%02d".format(this / 60, this % 60)

/** Accepts "m:ss" or plain seconds. */
fun String.parseTime(): Int? {
    val t = trim()
    if (t.isEmpty()) return null
    if (':' !in t) return t.toIntOrNull()
    val (m, s) = t.split(':', limit = 2)
    return (m.toIntOrNull() ?: return null) * 60 + (s.toIntOrNull() ?: return null)
}

private val dateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", Locale.FRENCH)
private val dateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRENCH)
private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.FRENCH)

fun Long.formatDateTime(): String =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).format(dateTimeFormatter)

/** Local date and time of an epoch in milliseconds, and back. */
fun Long.toLocalDateTime(): LocalDateTime = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDateTime()

fun LocalDateTime.toEpochMillis(): Long = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun LocalDate.format(): String = format(dateFormatter)

fun LocalTime.format(): String = format(timeFormatter)

fun LocalDate.daysAgo(): Long = ChronoUnit.DAYS.between(this, LocalDate.now())

/** "Aujourd'hui", "Hier", or a short date. */
fun Long.relativeDay(): String {
    val day = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()
    return when (day.daysAgo()) {
        0L -> "Aujourd'hui"
        1L -> "Hier"
        else -> day.format()
    }
}

fun Bean.matches(query: String): Boolean =
    listOf(name, roaster, country, region, producer, varietal, process, flavorNotes, notes)
        .any { it.contains(query, ignoreCase = true) }

fun Bean.origin(): String = listOf(country, region).filter { it.isNotBlank() }.joinToString(" - ")

fun Bean.pricePerGram(): String? {
    val p = price ?: return null
    val w = weightG?.takeIf { it > 0 } ?: return null
    return String.format(Locale.FRANCE, "%.2f €/g", p / w)
}
