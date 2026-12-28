package com.mycoffee.app.ui.beans

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mycoffee.app.data.*
import com.mycoffee.app.ui.*
import com.mycoffee.app.ui.brews.ActionItem
import com.mycoffee.app.ui.brews.BrewCard
import com.mycoffee.app.ui.brews.CardAction
import com.mycoffee.app.ui.theme.Brand
import kotlinx.coroutines.launch

@Composable
fun BeanDetailScreen(
    id: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onOpenBrew: (Long) -> Unit,
    onNewBrew: () -> Unit,
    onCopyBrew: (Long) -> Unit,
) {
    val db = appDb()
    val scope = rememberCoroutineScope()
    val beans by rememberFlowState(emptyList()) { db.beanDao().observeAll() }
    val allBrews by rememberFlowState(emptyList()) { db.brewDao().observeAll() }
    val methods by rememberFlowState(emptyList()) { db.methodDao().observeAll() }
    val bean = beans.find { it.id == id }
    val brews = remember(allBrews, id) { allBrews.filter { it.brew.beanId == id } }
    val methodsById = remember(methods) { methods.associateBy { it.id } }

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    BrandScaffold(
        header = {
            BrandHeader(
                title = "Grain",
                onBack = onBack,
                actions = {
                    IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, "Modifier") }
                    IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "Plus") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = Brand.Card) {
                        listOfNotNull(
                            CardAction("Acheté", Icons.Outlined.ShoppingBag) {
                                bean?.let { scope.launch { db.beanDao().upsert(it.copy(wishlist = false)) } }
                            }.takeIf { bean?.wishlist == true },
                            CardAction("Nouveau shot", Icons.Filled.Add, run = onNewBrew),
                            CardAction(if (bean?.archived == true) "Désarchiver" else "Archiver", Icons.Outlined.Inventory2) {
                                bean?.let { scope.launch { db.beanDao().upsert(it.copy(archived = !it.archived)) } }
                            },
                            CardAction("Supprimer", Icons.Outlined.Delete, danger = true) { confirmDelete = true },
                        ).forEach { ActionItem(it) { menu = false } }
                    }
                },
                bottom = { SegmentedTabs(listOf("Produit", "Origine", "Shots"), tab) { tab = it } },
            )
        },
        fab = { if (tab == 2) BrandFab(onNewBrew, "Nouveau shot") },
    ) { padding ->
        if (bean == null) return@BrandScaffold
        val used = brews.sumOf { it.brew.doseG ?: 0.0 }
        val avg = brews.map { it.brew.rating }.filter { it > 0 }.takeIf { it.isNotEmpty() }?.average()

        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (tab) {
                0 -> item {
                    if (bean.photos.isNotEmpty()) {
                        PhotoGallery(bean.photos, 160.dp)
                        Spacer(Modifier.height(12.dp))
                    }
                    val alerts = bean.alerts(used)
                    if (alerts.isNotEmpty()) {
                        WhiteCard { alerts.forEach { Text(it, style = MaterialTheme.typography.titleSmall, color = Brand.Terracotta) } }
                        Spacer(Modifier.height(12.dp))
                    }
                    WhiteCard {
                        Text(bean.name, style = MaterialTheme.typography.headlineSmall)
                        if (bean.roaster.isNotBlank()) Text(bean.roaster, style = MaterialTheme.typography.bodyLarge, color = Brand.Label)
                        Row {
                            LabeledValue("Torréfaction", bean.roastLevel?.label, Modifier.weight(1f))
                            LabeledValue(
                                "Torréfié le",
                                bean.roastDate?.let { "${it.format()} (${it.daysAgo()} j)" },
                                Modifier.weight(1f),
                            )
                        }
                        Row {
                            LabeledValue("Poids", bean.weightG?.let { "${it.fmt(0)} g" }, Modifier.weight(1f))
                            LabeledValue("Restant", bean.weightG?.let { "${(it - used).coerceAtLeast(0.0).fmt(0)} g" }, Modifier.weight(1f))
                        }
                        Row {
                            LabeledValue("Prix", bean.price?.let { "${it.fmt(2)} €" }, Modifier.weight(1f))
                            LabeledValue("Prix / g", bean.pricePerGram(), Modifier.weight(1f))
                        }
                        Row {
                            LabeledValue("Shots", brews.size.toString(), Modifier.weight(1f))
                            LabeledValue("Note moyenne", avg?.let { "${it.fmt()}/10" }, Modifier.weight(1f))
                        }
                        bean.targetLabel()?.let { LabeledValue("Recette cible", it) }
                        if (bean.notes.isNotBlank()) LabeledValue("Notes", bean.notes)
                    }
                }
                1 -> item {
                    WhiteCard {
                        Row {
                            LabeledValue("Pays", bean.country, Modifier.weight(1f))
                            LabeledValue("Région", bean.region, Modifier.weight(1f))
                        }
                        LabeledValue("Producteur / ferme", bean.producer)
                        Row {
                            LabeledValue("Altitude", bean.altitudeM?.let { "$it m" }, Modifier.weight(1f))
                            LabeledValue("Décaféiné", if (bean.decaf) "Oui" else "Non", Modifier.weight(1f))
                        }
                        LabeledValue("Variétés", bean.varietal)
                        LabeledValue("Process", bean.process)
                        LabeledValue("Profil aromatique", bean.flavorNotes)
                    }
                }
                else -> {
                    if (brews.isEmpty()) item { EmptyState("Aucun shot avec ce café.") }
                    items(brews, key = { it.brew.id }, contentType = { "brew" }) { item ->
                        BrewCard(
                            item = item,
                            method = item.brew.methodId?.let(methodsById::get),
                            onClick = { onOpenBrew(item.brew.id) },
                            showBean = false,
                            actions = listOf(CardAction("Refaire ce shot", Icons.Outlined.Replay) { onCopyBrew(item.brew.id) }),
                        )
                    }
                }
            }
        }
    }

    if (confirmDelete && bean != null) {
        ConfirmDeleteDialog(
            what = "« ${bean.name} »",
            onConfirm = {
                confirmDelete = false
                scope.launch {
                    db.beanDao().delete(bean)
                    onBack()
                }
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
