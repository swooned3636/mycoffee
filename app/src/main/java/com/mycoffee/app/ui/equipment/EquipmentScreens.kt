package com.mycoffee.app.ui.equipment

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mycoffee.app.data.Equipment
import com.mycoffee.app.data.EquipmentType
import com.mycoffee.app.data.defaultsLabel
import com.mycoffee.app.data.displayName
import com.mycoffee.app.data.fmtOrEmpty
import com.mycoffee.app.data.toDoubleLenient
import com.mycoffee.app.data.EquipmentSlot
import com.mycoffee.app.data.slot
import com.mycoffee.app.data.saveEquipment
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import com.mycoffee.app.ui.*
import com.mycoffee.app.ui.theme.Brand
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Composable
fun EquipmentListScreen(onOpen: (Long) -> Unit, onNew: () -> Unit) {
    val db = appDb()
    val scope = rememberCoroutineScope()
    val equipment by rememberFlowState(emptyList()) { db.equipmentDao().observeAll() }
    val grouped = remember(equipment) { equipment.groupBy { it.type }.toSortedMap() }

    BrandScaffold(
        header = { BrandHeader("Matériel", large = true) },
        fab = { BrandFab(onClick = onNew, "Ajouter du matériel") },
    ) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (equipment.isEmpty()) item { EmptyState("Aucun matériel. Ajoute ton moulin, ta machine…") }
            if (equipment.isNotEmpty()) {
                item(key = "hint") {
                    Text(
                        "★ = sélectionné par défaut dans les nouveaux shots (un moulin, une machine, un panier, une eau).",
                        Modifier.padding(horizontal = 4.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = Brand.Label,
                    )
                }
            }
            grouped.forEach { (type, list) ->
                item(key = type.name, contentType = "header") { SectionTitle(type.label) }
                items(list, key = { it.id }, contentType = { "equipment" }) { item ->
                    WhiteCard(onClick = { onOpen(item.id) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(item.type.icon(), null, Modifier.size(34.dp), tint = Brand.Text)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(item.displayName, style = MaterialTheme.typography.titleSmall)
                                if (item.isDefault) {
                                    Text("Par défaut", style = MaterialTheme.typography.bodySmall, color = Brand.Terracotta)
                                }
                                item.defaultsLabel()?.let {
                                    Text(it, style = MaterialTheme.typography.bodyMedium)
                                }
                                if (item.notes.isNotBlank()) {
                                    Text(item.notes, style = MaterialTheme.typography.bodyMedium, color = Brand.Label)
                                }
                            }
                            IconButton(onClick = { scope.launch { db.saveEquipment(item.copy(isDefault = !item.isDefault)) } }) {
                                Icon(
                                    if (item.isDefault) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    if (item.isDefault) "Retirer le défaut" else "Définir par défaut",
                                    tint = if (item.isDefault) Brand.Terracotta else Brand.Label,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Equipment being edited, with its numeric defaults kept as typed text. */
@Serializable
data class EquipmentDraft(
    val equipment: Equipment,
    val temp: String = "",
    val pressure: String = "",
    val gh: String = "",
    val kh: String = "",
) {
    fun toEquipment() = equipment.copy(
        name = equipment.name.trim(),
        brand = equipment.brand.trim(),
        defaultTempC = if (equipment.slot == EquipmentSlot.MACHINE) temp.toDoubleLenient() else null,
        defaultPressureBar = if (equipment.slot == EquipmentSlot.MACHINE) pressure.toDoubleLenient() else null,
        waterGh = if (equipment.slot == EquipmentSlot.WATER) gh.toDoubleLenient() else null,
        waterKh = if (equipment.slot == EquipmentSlot.WATER) kh.toDoubleLenient() else null,
    )

    companion object {
        fun from(e: Equipment) = EquipmentDraft(
            e, e.defaultTempC.fmtOrEmpty(), e.defaultPressureBar.fmtOrEmpty(), e.waterGh.fmtOrEmpty(), e.waterKh.fmtOrEmpty(),
        )
    }
}

@Composable
fun EquipmentEditScreen(id: Long?, onDone: () -> Unit) {
    val db = appDb()
    val scope = rememberCoroutineScope()
    val vm = viewModel {
        EditViewModel(
            initial = EquipmentDraft(Equipment(type = EquipmentType.GRINDER, name = "")),
            savedStateHandle = createSavedStateHandle(),
            serializer = EquipmentDraft.serializer(),
            load = { id?.let { db.equipmentDao().get(it) }?.let(EquipmentDraft::from) },
            persist = { d -> db.saveEquipment(d.toEquipment()) },
        )
    }
    val d = vm.draft
    val e = d.equipment
    fun edit(change: (Equipment) -> Equipment) = vm.update { it.copy(equipment = change(it.equipment)) }
    val canSave = e.name.isNotBlank() || e.brand.isNotBlank()
    var confirmDelete by remember { mutableStateOf(false) }
    val onBack = rememberDiscardGuard(dirty = vm.isDirty, onLeave = onDone)

    FormScaffold(
        title = if (id == null) "Nouveau matériel" else "Matériel",
        onBack = onBack,
        actions = {
            if (id != null) {
                IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Outlined.Delete, "Supprimer") }
            }
            IconButton(onClick = { vm.save(onDone) }, enabled = canSave) { Icon(Icons.Filled.Check, "Enregistrer") }
        },
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Icon(e.type.icon(), null, Modifier.size(56.dp), tint = Brand.Text)
        }
        TilePicker(
            label = "Type",
            options = EquipmentType.entries,
            selected = e.type,
            optionLabel = { it.label },
            onSelect = { type -> if (type != null) edit { it.copy(type = type) } },
            allowNone = false,
        )
        TileField("Marque", e.brand, { v -> edit { it.copy(brand = v) } })
        TileField("Modèle", e.name, { v -> edit { it.copy(name = v) } })
        TileField("Notes", e.notes, { v -> edit { it.copy(notes = v) } }, singleLine = false)

        if (e.slot == EquipmentSlot.WATER) {
            SectionTitle("Minéralité (mg/L CaCO₃)")
            TileRow {
                NumberTile("Dureté (GH)", d.gh, { v -> vm.update { it.copy(gh = v) } }, Modifier.weight(1f))
                NumberTile("Alcalinité (KH)", d.kh, { v -> vm.update { it.copy(kh = v) } }, Modifier.weight(1f))
            }
        }

        SectionTitle("Par défaut")
        SwitchTile(
            when (e.slot) {
                EquipmentSlot.GRINDER -> "Moulin par défaut des nouveaux shots"
                EquipmentSlot.BASKET -> "Panier par défaut des nouveaux shots"
                EquipmentSlot.WATER -> "Eau par défaut des nouveaux shots"
                EquipmentSlot.MACHINE -> "Machine par défaut des nouveaux shots"
            },
            e.isDefault,
        ) { v -> edit { it.copy(isDefault = v) } }
        if (e.slot == EquipmentSlot.MACHINE) {
            TileRow {
                NumberTile("Température", d.temp, { v -> vm.update { it.copy(temp = v) } }, Modifier.weight(1f), "°C")
                NumberTile("Pression", d.pressure, { v -> vm.update { it.copy(pressure = v) } }, Modifier.weight(1f), "bar")
            }
            Text(
                "Remplies automatiquement dans un shot quand cette machine est choisie.",
                Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = Brand.Label,
            )
        }
        BrandButton("Enregistrer", onClick = { vm.save(onDone) }, enabled = canSave)
    }

    if (confirmDelete && id != null) {
        ConfirmDeleteDialog(
            what = "ce matériel",
            onConfirm = {
                confirmDelete = false
                scope.launch {
                    db.equipmentDao().delete(e)
                    onDone()
                }
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
