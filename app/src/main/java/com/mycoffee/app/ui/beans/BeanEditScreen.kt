package com.mycoffee.app.ui.beans

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mycoffee.app.data.*
import com.mycoffee.app.ui.*
import com.mycoffee.app.ui.theme.Brand
import androidx.compose.material3.MaterialTheme
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
data class BeanDraft(
    val name: String = "",
    val roaster: String = "",
    val country: String = "",
    val region: String = "",
    val producer: String = "",
    val altitude: String = "",
    val varietal: String = "",
    val process: String = "",
    val roastLevel: RoastLevel? = null,
    @Serializable(with = LocalDateSerializer::class) val roastDate: LocalDate? = null,
    val weight: String = "",
    val price: String = "",
    val decaf: Boolean = false,
    val flavorNotes: String = "",
    val notes: String = "",
    val archived: Boolean = false,
    val wishlist: Boolean = false,
    val photos: List<String> = emptyList(),
    val targetDose: String = "",
    val targetYield: String = "",
    val targetTimeMin: String = "",
    val targetTimeMax: String = "",
    val targetTemp: String = "",
) {
    fun toBean(id: Long) = Bean(
        id = id,
        name = name.trim(),
        roaster = roaster.trim(),
        country = country.trim(),
        region = region.trim(),
        producer = producer.trim(),
        altitudeM = altitude.trim().toIntOrNull(),
        varietal = varietal.trim(),
        process = process.trim(),
        roastLevel = roastLevel,
        roastDate = roastDate,
        weightG = weight.toDoubleLenient(),
        price = price.toDoubleLenient(),
        decaf = decaf,
        flavorNotes = flavorNotes.trim(),
        notes = notes.trim(),
        archived = archived,
        wishlist = wishlist,
        photos = photos,
        targetDoseG = targetDose.toDoubleLenient(),
        targetYieldG = targetYield.toDoubleLenient(),
        targetTimeMinSec = targetTimeMin.trim().toIntOrNull(),
        targetTimeMaxSec = targetTimeMax.trim().toIntOrNull(),
        targetTempC = targetTemp.toDoubleLenient(),
    )

    companion object {
        fun from(b: Bean) = BeanDraft(
            name = b.name,
            roaster = b.roaster,
            country = b.country,
            region = b.region,
            producer = b.producer,
            altitude = b.altitudeM?.toString() ?: "",
            varietal = b.varietal,
            process = b.process,
            roastLevel = b.roastLevel,
            roastDate = b.roastDate,
            weight = b.weightG.fmtOrEmpty(),
            price = b.price.fmtOrEmpty(2),
            decaf = b.decaf,
            flavorNotes = b.flavorNotes,
            notes = b.notes,
            archived = b.archived,
            wishlist = b.wishlist,
            photos = b.photos,
            targetDose = b.targetDoseG.fmtOrEmpty(),
            targetYield = b.targetYieldG.fmtOrEmpty(),
            targetTimeMin = b.targetTimeMinSec?.toString() ?: "",
            targetTimeMax = b.targetTimeMaxSec?.toString() ?: "",
            targetTemp = b.targetTempC.fmtOrEmpty(),
        )
    }
}

@Composable
fun BeanEditScreen(id: Long?, wishlist: Boolean, onDone: () -> Unit) {
    val db = appDb()
    val vm = viewModel {
        EditViewModel(
            initial = BeanDraft(wishlist = wishlist),
            savedStateHandle = createSavedStateHandle(),
            serializer = BeanDraft.serializer(),
            load = { id?.let { db.beanDao().get(it) }?.let(BeanDraft::from) },
            persist = { draft -> db.beanDao().upsert(draft.toBean(id ?: 0)) },
        )
    }
    val d = vm.draft
    val canSave = d.name.isNotBlank()
    var scanResult by remember { mutableStateOf<Pair<Int, String>?>(null) }
    val onBack = rememberDiscardGuard(dirty = vm.isDirty, onLeave = onDone)

    FormScaffold(
        title = if (id == null) "Nouveau grain" else "Modifier le grain",
        onBack = onBack,
        actions = {
            IconButton(onClick = { vm.save(onDone) }, enabled = canSave) { Icon(Icons.Filled.Check, "Enregistrer") }
        },
    ) {
        LabelScanCard { photo, info, raw ->
            var filled = 0
            vm.update { draft ->
                val (updated, n) = draft.copy(photos = draft.photos + photo).withLabel(info)
                filled = n
                updated
            }
            scanResult = filled to raw
        }
        scanResult?.let { (filled, raw) -> ScanResultCard(filled, raw) { scanResult = null } }

        SectionTitle("Photos")
        PhotoEditor(
            photos = d.photos,
            onAdd = { name -> vm.update { it.copy(photos = it.photos + name) } },
            onRemove = { name -> vm.update { it.copy(photos = it.photos - name) } },
        )

        SectionTitle("Torréfacteur & produit")
        TileField("Nom du café *", d.name, { v -> vm.update { it.copy(name = v) } })
        TileField("Torréfacteur", d.roaster, { v -> vm.update { it.copy(roaster = v) } })
        TileRow {
            TilePicker(
                label = "Torréfaction",
                options = RoastLevel.entries,
                selected = d.roastLevel,
                optionLabel = { it.label },
                onSelect = { level -> vm.update { it.copy(roastLevel = level) } },
                modifier = Modifier.weight(1f),
            )
            DateTile("Torréfié le", d.roastDate, { date -> vm.update { it.copy(roastDate = date) } }, Modifier.weight(1f))
        }
        TileRow {
            NumberTile("Poids", d.weight, { v -> vm.update { it.copy(weight = v) } }, Modifier.weight(1f), "g")
            NumberTile("Prix", d.price, { v -> vm.update { it.copy(price = v) } }, Modifier.weight(1f), "€")
        }

        SectionTitle("Recette cible (espresso)")
        TileRow {
            NumberTile("Dose", d.targetDose, { v -> vm.update { it.copy(targetDose = v) } }, Modifier.weight(1f), "g")
            NumberTile("Rendement", d.targetYield, { v -> vm.update { it.copy(targetYield = v) } }, Modifier.weight(1f), "g")
        }
        TileRow {
            NumberTile("Temps min", d.targetTimeMin, { v -> vm.update { it.copy(targetTimeMin = v) } }, Modifier.weight(1f), "s")
            NumberTile("Temps max", d.targetTimeMax, { v -> vm.update { it.copy(targetTimeMax = v) } }, Modifier.weight(1f), "s")
        }
        TileRow {
            NumberTile("Température", d.targetTemp, { v -> vm.update { it.copy(targetTemp = v) } }, Modifier.weight(1f), "°C")
            val dose = d.targetDose.toDoubleLenient()
            val out = d.targetYield.toDoubleLenient()
            ValueTile("Ratio", if (dose != null && out != null && dose > 0) "1:${(out / dose).fmt(2)}" else null, Modifier.weight(1f))
        }
        Text(
            "Pré-remplit dose, rendement et température des nouveaux shots avec ce café.",
            Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = Brand.Label,
        )

        SectionTitle("Café & origine")
        TileRow {
            TileField("Pays", d.country, { v -> vm.update { it.copy(country = v) } }, Modifier.weight(1f))
            TileField("Région", d.region, { v -> vm.update { it.copy(region = v) } }, Modifier.weight(1f))
        }
        TileField("Producteur / ferme", d.producer, { v -> vm.update { it.copy(producer = v) } })
        TileRow {
            NumberTile("Altitude", d.altitude, { v -> vm.update { it.copy(altitude = v) } }, Modifier.weight(1f), "m")
            TileField("Process", d.process, { v -> vm.update { it.copy(process = v) } }, Modifier.weight(1f))
        }
        TileField("Variétés", d.varietal, { v -> vm.update { it.copy(varietal = v) } })
        TileField("Profil aromatique", d.flavorNotes, { v -> vm.update { it.copy(flavorNotes = v) } })
        SwitchTile("Décaféiné", d.decaf) { v -> vm.update { it.copy(decaf = v) } }

        SectionTitle("Notes")
        TileField("Notes perso", d.notes, { v -> vm.update { it.copy(notes = v) } }, singleLine = false)
        SwitchTile("À essayer (pas encore acheté)", d.wishlist) { v -> vm.update { it.copy(wishlist = v) } }
        SwitchTile("Archivé (sac terminé)", d.archived) { v -> vm.update { it.copy(archived = v) } }

        BrandButton("Enregistrer", onClick = { vm.save(onDone) }, enabled = canSave)
    }
}
