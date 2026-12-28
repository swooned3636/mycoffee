package com.mycoffee.app.ui.brews

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.mycoffee.app.data.*
import com.mycoffee.app.ui.*

// shortcut: the picker lists 50 shots at most, move to a searchable list if older ones are needed
private const val MAX_CHOICES = 50

/** Shot [id] next to another one, by default the previous shot of the same coffee. */
@Composable
fun ShotCompareScreen(id: Long, onBack: () -> Unit) {
    val db = appDb()
    val shots by rememberFlowState(emptyList()) { db.brewDao().observeAll() }
    var otherId by rememberSaveable { mutableStateOf<Long?>(null) }

    FormScaffold(title = "Comparer", onBack = onBack) {
        val a = shots.find { it.brew.id == id } ?: return@FormScaffold
        // Same coffee first, then shots before this one, most recent first.
        val others = shots.filter { it.brew.id != id }
            .sortedWith(compareBy({ it.brew.beanId != a.brew.beanId }, { it.brew.dateTime > a.brew.dateTime }))
        val b = others.find { it.brew.id == otherId } ?: others.firstOrNull()
        if (b == null) {
            EmptyState("Il faut au moins deux shots pour comparer.")
            return@FormScaffold
        }
        TilePicker(
            label = "Comparer à",
            options = others.take(MAX_CHOICES),
            selected = b,
            optionLabel = { "${it.beanName ?: "Sans café"} · ${it.brew.dateTime.formatDateTime()}" },
            onSelect = { otherId = it?.brew?.id },
            allowNone = false,
        )

        @Composable
        fun Line(label: String, value: (BrewWithNames) -> String?) = CompareRow(label, value(a), value(b))

        SectionTitle("Shots")
        WhiteCard {
            CompareRow("", "Ce shot", "Autre")
            Line("Date") { it.brew.dateTime.relativeDay() }
            Line("Café") { it.beanName }
            Line("Note") { s -> s.brew.rating.takeIf { it > 0 }?.let { "$it/10" } }
            Line("Moulin") { it.grinderName }
            Line("Réglage") { s -> s.brew.grindSetting.ifBlank { null } }
            Line("Dose") { s -> s.brew.doseG?.let { "${it.fmt()} g" } }
            Line("Rendement") { s -> s.brew.yieldG?.let { "${it.fmt()} g" } }
            Line("Ratio") { s -> s.brew.ratio()?.let { "1:${it.fmt(2)}" } }
            Line("Temps") { it.brew.timeSec?.fmtShot() }
            Line("Préinfusion") { it.brew.preinfusionSec?.fmtShot() }
            Line("Température") { s -> s.brew.tempC?.let { "${it.fmt()} °C" } }
            Line("Pression") { s -> s.brew.pressureBar?.let { "${it.fmt()} bar" } }
            Line("Profil") { s -> s.brew.pressureProfile.ifBlank { null } }
            Line("Eau") { it.waterName }
            Line("Extraction") { s -> s.brew.extractionYield()?.let { "${it.fmt()} %" } }
        }

        SectionTitle("Dégustation (sur 5)")
        WhiteCard {
            CompareRow("", "Ce shot", "Autre")
            TastingLabels.forEachIndexed { i, label ->
                // All zeros means "not tasted".
                Line(label) { s -> s.brew.tasting().takeIf { t -> t.any { it > 0 } }?.get(i)?.toString() }
            }
        }
    }
}
