package com.mycoffee.app.ui.brews

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.mycoffee.app.data.*
import com.mycoffee.app.ui.*
import com.mycoffee.app.ui.theme.Brand

/** Averages of two pressure profiles side by side, over all shots or those of one coffee. */
@Composable
fun ProfileCompareScreen(onBack: () -> Unit) {
    val db = appDb()
    val beans by rememberFlowState(emptyList()) { db.beanDao().observeAll() }
    val brews by rememberFlowState<List<BrewWithNames>?>(null) { db.brewDao().observeAll() }
    var beanId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pickedA by rememberSaveable { mutableStateOf<String?>(null) }
    var pickedB by rememberSaveable { mutableStateOf<String?>(null) }

    FormScaffold(title = "Comparer", onBack = onBack) {
        val shots = brews?.map { it.brew }?.filter { it.pressureProfile.isNotBlank() } ?: return@FormScaffold
        // Most used first, so the default pair is the one with the most data.
        val byProfile = shots.filter { beanId == null || it.beanId == beanId }
            .groupBy { it.pressureProfile }
            .toList().sortedByDescending { it.second.size }.toMap()
        val profiles = byProfile.keys.toList()
        val usedBeans = shots.mapNotNull { it.beanId }.toSet()

        TilePicker(
            label = "Café (tous par défaut)",
            options = beans.filter { it.id in usedBeans },
            selected = beans.find { it.id == beanId },
            optionLabel = { it.name },
            onSelect = { beanId = it?.id },
        )
        if (profiles.size < 2) {
            EmptyState("Il faut des shots avec au moins deux profils de pression différents pour comparer.")
            return@FormScaffold
        }
        val a = pickedA?.takeIf { it in profiles } ?: profiles.first { it != pickedB }
        val b = pickedB?.takeIf { it in profiles && it != a } ?: profiles.first { it != a }
        TileRow {
            TilePicker("Profil A", profiles - b, a, { it }, { pickedA = it; pickedB = b }, Modifier.weight(1f), allowNone = false)
            TilePicker("Profil B", profiles - a, b, { it }, { pickedB = it; pickedA = a }, Modifier.weight(1f), allowNone = false)
        }

        val statsA = byProfile.getValue(a).profileStats(Brew::tasting)
        val statsB = byProfile.getValue(b).profileStats(Brew::tasting)

        SectionTitle("Moyennes")
        WhiteCard {
            CompareRow("", "A", "B")
            CompareRow("Shots", "${statsA.shots}", "${statsB.shots}")
            CompareRow("Note", statsA.rating?.let { "${it.fmt()}/10" }, statsB.rating?.let { "${it.fmt()}/10" })
            CompareRow("Dose", statsA.doseG?.let { "${it.fmt()} g" }, statsB.doseG?.let { "${it.fmt()} g" })
            CompareRow("Rendement", statsA.yieldG?.let { "${it.fmt()} g" }, statsB.yieldG?.let { "${it.fmt()} g" })
            CompareRow("Ratio", statsA.ratio?.let { "1:${it.fmt(2)}" }, statsB.ratio?.let { "1:${it.fmt(2)}" })
            CompareRow("Temps", statsA.timeSec?.let { "${it.fmt()} s" }, statsB.timeSec?.let { "${it.fmt()} s" })
            CompareRow("Extraction", statsA.extraction?.let { "${it.fmt()} %" }, statsB.extraction?.let { "${it.fmt()} %" })
        }

        SectionTitle("Dégustation (sur 5)")
        WhiteCard {
            CompareRow("", "A", "B")
            TastingLabels.forEachIndexed { i, label ->
                CompareRow(label, statsA.tasting?.get(i)?.fmt(), statsB.tasting?.get(i)?.fmt())
            }
        }
    }
}

@Composable
internal fun CompareRow(label: String, a: String?, b: String?) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, Modifier.weight(1.2f), style = MaterialTheme.typography.bodyLarge, color = Brand.Label)
        listOf(a, b).forEach {
            Text(it ?: "–", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = Brand.Text, textAlign = TextAlign.End)
        }
    }
}
